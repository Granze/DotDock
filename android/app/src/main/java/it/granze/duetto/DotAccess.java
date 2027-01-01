package it.granze.duetto;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.Intent;
import android.graphics.Bitmap;
import android.content.pm.ActivityInfo;
import android.view.View;
import android.view.WindowManager;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import android.widget.Toast;
import android.widget.FrameLayout;
import java.util.ArrayDeque;

/** Short, user-initiated transactions only. No gestures, message text, screenshots or event history. */
public final class DotAccess extends AccessibilityService {
    private static DotAccess live;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final Runnable tick=this::check;
    private long deadline, serial, lastMatch;
    private boolean pressed,returning,launched,identifying;
    private String candidate;
    private CallAvatar<Bitmap> prepared;

    static CallAvatar<Bitmap> takeAvatar(long user){
        DotAccess a=live;
        if(a==null || !a.pressed || a.serial!=user)return null;
        CallAvatar<Bitmap> result=a.prepared;
        a.prepared=null;
        return result;
    }
    static boolean identifying(){return live!=null && live.identifying;}
    static boolean running(){return live!=null && live.deadline!=0;}
    private FrameLayout clock;
    private long missingSince;
    private boolean trackingWindows;
    private final Runnable expire=()->{
        if(returning)stage="return-timeout";
        clear();
    };
    private View returnDecor;
    private boolean animationDone;
    private int window;
    private Profiles profiles;
    // One volatile diagnostic, replaced on each request. No text from other apps.
    private volatile String stage="idle";
    private static volatile String probe;
    private static final Handler expiry=new Handler(Looper.getMainLooper());
    private static final Runnable forgetProbe=()->probe=null;
    static void reportProbe(String summary){
        expiry.removeCallbacks(forgetProbe);
        probe=summary;
        if(summary!=null)expiry.postDelayed(forgetProbe,90000);
    }
    @Override protected void dump(java.io.FileDescriptor fd, java.io.PrintWriter out, String[] args){
        out.println("DotDock stage="+stage);
        String report=probe;
        if(report!=null)out.println("DotDock probe="+report);
    }

    static boolean available(){return live!=null;}
    // A scheduled frame isn't necessarily on screen yet. Wait for submission
    // to the compositor and one more vsync on either side of the handoff.
    private static void afterFrame(View view,Runnable next){
        Runnable committed=()->view.postOnAnimation(next);
        if(view.isHardwareAccelerated()){
            view.getViewTreeObserver().registerFrameCommitCallback(committed);
            view.invalidate();
        }else view.postOnAnimation(committed);
    }
    static void entered(View decor){
        DotAccess a=live;
        if(a!=null && a.returning && a.returnDecor==decor)a.animationDone=true;
    }
    static void resumed(View decor){
        DotAccess a=live;
        if(a==null || a.clock==null)return;
        if(!a.returning){a.clear();return;}
        View expected=a.clock;
        a.returnDecor=decor;
        a.animationDone=false;
        // The avatar is already visible on the same surface as the clock.
        // Keep it there while the outgoing task settles, even if Android
        // signals entry early. The hard return timeout remains independent.
        long resumedAt=SystemClock.uptimeMillis();
        decor.postOnAnimation(new Runnable(){
            public void run(){
                if(a.clock!=expected || a.returnDecor!=decor || !decor.isAttachedToWindow())return;
                if(!decor.hasWindowFocus() || !decor.isShown() ||
                        !ClockLayout.canReveal(SystemClock.uptimeMillis()-resumedAt,a.animationDone,a.identifying)){
                    decor.postOnAnimation(this);return;
                }
                afterFrame(decor,()->{
                    if(a.clock!=expected || a.returnDecor!=decor || !decor.isAttachedToWindow())return;
                    if(!decor.hasWindowFocus() || !decor.isShown()){
                        decor.postOnAnimation(this);return;
                    }
                    if(!a.identifying)a.stage=a.animationDone?"confirmed-entered":"confirmed-frame";
                    a.clear();
                });
            }
        });
    }
    static boolean dial(Profiles p,int slot) {return begin(p,slot,false);}
    static boolean identify(Profiles p,int slot) {return begin(p,slot,true);}
    private static boolean begin(Profiles p,int slot,boolean readOnly) {
        DotAccess a=live;
        if(!(p.ctx instanceof MainActivity) || a==null || a.deadline!=0 || (!readOnly && !CallMonitor.ready(p.ctx)) || CallMonitor.busy())return false;
        Profiles.Target t=p.resolve(slot);
        if(t.status!=Choice.Status.READY || t.serial<0)return false;
        a.identifying=readOnly;
        a.stage=readOnly?"identifying":"opening";
        a.serial=t.serial;
        a.deadline=SystemClock.elapsedRealtime()+(readOnly?5400:9500);
        try {
            if(!readOnly)a.prepared=DotAvatar.prepare(p,slot,t.serial);
            a.trackWindows(true);
            a.showClock((MainActivity)p.ctx);
            View expected=a.clock;
            // Do not open ChatGPT until the clock has reached the display.
            expected.postOnAnimation(()->afterFrame(expected,()->{
                if(a.clock!=expected || !expected.isAttachedToWindow())return;
                if(p.locked() || CallMonitor.busy() || (!readOnly && !CallMonitor.ready(p.ctx))
                        || !((MainActivity)p.ctx).hasWindowFocus()
                        || !p.openDot(t,slot)){
                    a.fail(a.getString(R.string.open_dot_failed));return;
                }
                a.launched=true;
                a.stage="waiting-window";
                a.ui.postDelayed(a.tick,950);
                a.ui.postDelayed(a.guard,125);
            }));
            a.ui.postDelayed(a.expire,11000);
            return true;
        }catch(RuntimeException e){a.clear();return false;}
    }
    private void showClock(MainActivity activity){
        boolean night=activity.warmDisplay();
        int style=profiles.prefs.getInt("clockStyle",ClockLayout.LIGHT);
        ClockFace face=new ClockFace(this,night,style,false,profiles.prefs.getBoolean("onlyTime",false));
        face.setBattery(activity.batteryState());
        View decor=activity.getWindow().getDecorView();
        boolean landscape=decor.getWidth()>decor.getHeight() && profiles.prefs.getBoolean("dock",false);
        final int start=landscape?decor.getDisplay().getRotation():-1;
        FrameLayout surface=new FrameLayout(this){
            private int angle;
            @Override protected void onMeasure(int widthSpec,int heightSpec){
                int width=MeasureSpec.getSize(widthSpec),height=MeasureSpec.getSize(heightSpec);
                setMeasuredDimension(width,height);
                angle=ClockLayout.transitionDegrees(start,getDisplay().getRotation(),width,height);
                getChildAt(0).measure(MeasureSpec.makeMeasureSpec(angle==0?width:height,MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(angle==0?height:width,MeasureSpec.EXACTLY));
            }
            @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom){
                View content=getChildAt(0);
                int w=content.getMeasuredWidth(),h=content.getMeasuredHeight();
                int x=(right-left-w)/2,y=(bottom-top-h)/2;
                content.layout(x,y,x+w,y+h);
                content.setRotation(angle);
            }
        };
        surface.addView(face);
        clock=surface;
        clock.setBackgroundColor(night?0xff000000:0xff090b11);
        // Consume touches locally. Do not let them fall through to ChatGPT.
        clock.setOnClickListener(v->{
            boolean launchedAlready=launched;
            stage="dismissed";
            clear();
            if(!launchedAlready)CallMonitor.changed();
        });
        WindowManager.LayoutParams w=new WindowManager.LayoutParams(-1,-1,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                |WindowManager.LayoutParams.FLAG_FULLSCREEN | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.OPAQUE);
        w.setTitle("DotDockClock");
        if(landscape)w.screenOrientation=ActivityInfo.SCREEN_ORIENTATION_LOCKED;
        w.setFitInsetsTypes(0);
        w.windowAnimations=0;
        w.screenBrightness=activity.displayBrightness();
        getSystemService(WindowManager.class).addView(clock,w);
    }
    // Let Android track focus across the profile handoff only while a request
    // is active. Preserve the package filter and every other service flag.
    private void trackWindows(boolean enable){
        if(enable==trackingWindows)return;
        AccessibilityServiceInfo info=getServiceInfo();
        if(info==null)return;
        int flag=AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;
        if(enable)info.flags|=flag;
        else info.flags&=~flag;
        setServiceInfo(info);
        trackingWindows=enable;
    }
    // During a profile switch Android can momentarily lose the active root.
    // Only the focused application on the default display is eligible.
    private AccessibilityNodeInfo foreground(){
        AccessibilityNodeInfo root=getRootInActiveWindow();
        if(root!=null || !trackingWindows)return root;
        java.util.List<AccessibilityWindowInfo> windows=getWindows();
        try {
            for(AccessibilityWindowInfo w:windows){
                if(!w.isFocused())continue;
                if(w.getType()!=AccessibilityWindowInfo.TYPE_APPLICATION){
                    stage="system-window";clear();return null;
                }
                return w.getRoot();
            }
            return null;
        } finally {
            for(AccessibilityWindowInfo w:windows)w.recycle();
        }
    }
    // Never leave the transition over another app, a lock screen or a system prompt.
    private final Runnable guard=new Runnable(){
        public void run(){
            if(clock==null)return;
            try {
                if(profiles.locked()){clear();return;}
                if(returning && !identifying){
                    CallMonitor.Call current=CallMonitor.active(profiles);
                    if(current==null || current.serial!=serial){clear();return;}
                }
                AccessibilityNodeInfo root=foreground();
                if(clock==null)return;
                if(root==null){
                    long now=SystemClock.elapsedRealtime();
                    if(missingSince==0)missingSince=now;
                    if(now-missingSince>(pressed?750:2000)){stage="no-window";clear();return;}
                }else{
                    missingSince=0;
                    CharSequence pkg=root.getPackageName();
                    boolean expected=chat(root) || (pkg!=null && getPackageName().contentEquals(pkg));
                    root.recycle();
                    if(!expected){stage="other-window";clear();return;}
                }
                ui.postDelayed(this,150);
            } catch(RuntimeException e){clear();}
        }
    };
    @Override public void onServiceConnected(){
        super.onServiceConnected();
        profiles=new Profiles(this);
        if(!profiles.isWork()){live=this;CallMonitor.changed();}
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) { /* Poll only while armed. */ }
    @Override public void onInterrupt(){clear();}
    private void disconnect(){clear();if(live==this){live=null;CallMonitor.changed();}}
    @Override public boolean onUnbind(Intent i){disconnect();return super.onUnbind(i);}
    @Override public void onDestroy(){disconnect();super.onDestroy();}
    private void clear(){
        ui.removeCallbacks(tick);ui.removeCallbacks(guard);ui.removeCallbacks(expire);
        returnDecor=null;animationDone=false;prepared=null;
        deadline=lastMatch=missingSince=0;pressed=returning=launched=identifying=false;candidate=null;serial=-1;window=-1;
        View old=clock;clock=null;
        try{trackWindows(false);}catch(RuntimeException ignored){trackingWindows=false;}
        if(old!=null)try{getSystemService(WindowManager.class).removeViewImmediate(old);}
            catch(IllegalArgumentException ignored){}
    }
    private void fail(String message){
        clear(); Toast.makeText(this,message,Toast.LENGTH_LONG).show();
    }
    private void check(){
        try { poll(); }
        catch(RuntimeException e) { fail(getString(R.string.interrupted)); }
    }
    private void poll(){
        long now=SystemClock.elapsedRealtime();
        if(deadline==0)return;
        if(profiles.locked() || (!identifying && !CallMonitor.ready(this))){clear();return;}
        if(identifying){
            if(CallMonitor.busy()){clear();return;}
            if(now>deadline){returnToDock();return;}
            AccessibilityNodeInfo button=phone();
            if(clock==null)return;
            String label=null;
            if(button!=null)try{label=DotHeader.name(button);}finally{button.recycle();}
            if(label!=null && label.equals(candidate)){
                profiles.remember(serial,label);
                returnToDock();
            }else{
                candidate=label;
                ui.postDelayed(tick,360);
            }
            return;
        }
        if(now>deadline){
            if(pressed)stage="no-call-notification";
            fail(pressed?getString(R.string.not_confirmed):getString(R.string.not_unique));
            return;
        }
        CallMonitor.Call c=CallMonitor.active(profiles);
        if(CallMonitor.busy()) {
            if(!pressed || c==null || c.serial!=serial){clear();return;}
            AccessibilityNodeInfo root=foreground();
            if(root==null){if(clock!=null)ui.postDelayed(tick,200);return;}
            boolean inChat=chat(root);
            root.recycle();
            if(!inChat){clear();return;}
            stage="confirmed";
            // Same opaque window, same validated notification and timer base
            // as MainActivity. No second call action, screenshot or cached guess.
            View avatar=CallScreen.make(this,profiles,c);
            clock.addView(avatar,0);
            clock.removeViewAt(1);
            returnToDock();
            return;
        }
        if(!pressed){
            AccessibilityNodeInfo button=phone();
            if(clock==null)return;
            if(button==null)lastMatch=0;
            else try {
                if(lastMatch==0 || button.getWindowId()!=window) {
                    lastMatch=now;window=button.getWindowId();
                } else if(now-lastMatch>=300) {
                    // ChatGPT may replace its toolbar during startup. Wait for a
                    // fresh stable control if this one expired before the click.
                    if(!button.refresh() || !usable(button)){
                        stage="stale-control"; lastMatch=0;
                        ui.postDelayed(tick,320);return;
                    }
                    // One attempt. Never retry even if ChatGPT changes screen mid-action.
                    pressed=true; deadline=now+8000;
                    ui.removeCallbacks(expire);ui.postDelayed(expire,9000);
                    if(!button.performAction(AccessibilityNodeInfo.ACTION_CLICK)){
                        stage="click-rejected";
                        fail(getString(R.string.unresponsive));return;
                    }
                    stage="waiting-notification";
                }
            } finally {button.recycle();}
        }
        ui.postDelayed(tick,pressed?350:320);
    }
    private void returnToDock(){
        returning=true;
        ui.removeCallbacks(expire);ui.postDelayed(expire,1800);
        startActivity(new Intent(this,MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_NO_ANIMATION));
    }
    private static boolean chat(AccessibilityNodeInfo n){
        return n.getPackageName()!=null && Profiles.CHAT.contentEquals(n.getPackageName());
    }
    private static boolean usable(AccessibilityNodeInfo n){
        return chat(n) && n.isVisibleToUser() && n.isEnabled() && n.isClickable() && !n.isEditable();
    }
    private static AccessibilityNodeInfo action(AccessibilityNodeInfo label){
        AccessibilityNodeInfo n=AccessibilityNodeInfo.obtain(label);
        for(int i=0;n!=null && i<=6;i++){
            if(usable(n))return n;
            AccessibilityNodeInfo parent=n.getParent();n.recycle();n=parent;
        }
        if(n!=null)n.recycle();
        return null;
    }
    private AccessibilityNodeInfo phone(){
        AccessibilityNodeInfo root=foreground();
        if(root==null)return null;
        ArrayDeque<AccessibilityNodeInfo> q=new ArrayDeque<>();q.add(root);
        AccessibilityNodeInfo button=null;
        int seen=0,matches=0;
        boolean dot=false;
        try {
            while(!q.isEmpty() && seen++<720) {
                AccessibilityNodeInfo n=q.removeFirst();
                try {
                    if(!chat(n))continue;
                    CharSequence d=n.getContentDescription();
                    if(d!=null && n.isVisibleToUser()) {
                        if("Dot".contentEquals(d) || "Dots".contentEquals(d))dot=true;
                        if("Chiama".contentEquals(d) || "Call".contentEquals(d)){
                            matches++; if(matches==1)button=action(n);
                        }
                    }
                    for(int i=0;i<n.getChildCount() && q.size()<=720;i++){
                        AccessibilityNodeInfo child=n.getChild(i);if(child!=null)q.add(child);
                    }
                } finally {n.recycle();}
            }
            stage=!q.isEmpty()?"incomplete-tree":!dot?"no-dot-marker":
                    matches==0?"no-call-control":matches>1?"multiple-controls":
                    button==null?"disabled-control":"checking-control";
            if(!q.isEmpty() || !dot || matches!=1)return null;
            AccessibilityNodeInfo result=button;button=null;return result;
        } finally {
            if(button!=null)button.recycle();
            for(AccessibilityNodeInfo n:q)n.recycle();
        }
    }
}
