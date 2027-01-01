package it.granze.duetto;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.view.View;
import android.view.WindowManager;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Toast;
import java.util.ArrayDeque;

/** Short, user-initiated transactions only. No gestures, message text, screenshots or event history. */
public final class DotAccess extends AccessibilityService {
    private static DotAccess live;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final Runnable tick=this::check;
    private long deadline, serial, lastMatch;
    private boolean pressed,returning,launched,identifying;
    private String candidate;
    static boolean identifying(){return live!=null && live.identifying;}
    static boolean running(){return live!=null && live.deadline!=0;}
    private ClockFace clock;
    private long missingSince;
    private final Runnable expire=this::clear;
    private int window;
    private Profiles profiles;

    static boolean available(){return live!=null;}
    // Retire the temporary surface only after the actual activity can draw.
    static void resumed(View decor){
        DotAccess a=live;
        if(a==null || a.clock==null)return;
        if(!a.returning){a.clear();return;}
        ClockFace expected=a.clock;
        decor.postOnAnimation(()->decor.postOnAnimation(()->{
            if(a.clock==expected)a.clear();
        }));
    }
    static boolean dial(Profiles p,int slot) {return begin(p,slot,false);}
    static boolean identify(Profiles p,int slot) {return begin(p,slot,true);}
    private static boolean begin(Profiles p,int slot,boolean readOnly) {
        DotAccess a=live;
        if(!(p.ctx instanceof MainActivity) || a==null || a.deadline!=0 || (!readOnly && !CallMonitor.ready(p.ctx)) || CallMonitor.busy())return false;
        Profiles.Target t=p.resolve(slot);
        if(t.status!=Choice.Status.READY || t.serial<0)return false;
        a.identifying=readOnly;
        a.serial=t.serial;
        a.deadline=SystemClock.elapsedRealtime()+(readOnly?5400:9500);
        try {
            a.showClock((MainActivity)p.ctx);
            ClockFace expected=a.clock;
            // Do not open ChatGPT until the clock has reached the display.
            expected.postOnAnimation(()->expected.postOnAnimation(()->{
                if(a.clock!=expected || !expected.isAttachedToWindow())return;
                if(p.locked() || CallMonitor.busy() || (!readOnly && !CallMonitor.ready(p.ctx))
                        || !((MainActivity)p.ctx).hasWindowFocus()
                        || !p.openDot(t,slot)){
                    a.fail(a.getString(R.string.open_dot_failed));return;
                }
                a.launched=true;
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
        clock=new ClockFace(this,night,style,false,profiles.prefs.getBoolean("onlyTime",false));
        clock.setBattery(activity.batteryState());
        clock.setBackgroundColor(night?0xff000000:0xff090b11);
        // Consume touches locally. Do not let them fall through to ChatGPT.
        clock.setOnClickListener(v->{
            boolean launchedAlready=launched;
            clear();
            if(!launchedAlready)CallMonitor.changed();
        });
        WindowManager.LayoutParams w=new WindowManager.LayoutParams(-1,-1,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                |WindowManager.LayoutParams.FLAG_FULLSCREEN | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.OPAQUE);
        w.setTitle("DotDockClock");
        w.setFitInsetsTypes(0);
        w.windowAnimations=0;
        w.screenBrightness=activity.displayBrightness();
        getSystemService(WindowManager.class).addView(clock,w);
    }
    // Never leave the transition over another app, a lock screen or a system prompt.
    private final Runnable guard=new Runnable(){
        public void run(){
            if(clock==null)return;
            try {
                if(profiles.locked()){clear();return;}
                AccessibilityNodeInfo root=getRootInActiveWindow();
                if(root==null){
                    long now=SystemClock.elapsedRealtime();
                    if(missingSince==0)missingSince=now;
                    if(now-missingSince>750){clear();return;}
                }else{
                    missingSince=0;
                    CharSequence pkg=root.getPackageName();
                    boolean expected=chat(root) || (pkg!=null && getPackageName().contentEquals(pkg));
                    root.recycle();
                    if(!expected){clear();return;}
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
        deadline=lastMatch=missingSince=0;pressed=returning=launched=identifying=false;candidate=null;serial=-1;window=-1;
        ClockFace old=clock;clock=null;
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
            fail(pressed?getString(R.string.not_confirmed):getString(R.string.not_unique));
            return;
        }
        CallMonitor.Call c=CallMonitor.active(profiles);
        if(CallMonitor.busy()) {
            if(!pressed || c==null || c.serial!=serial){clear();return;}
            AccessibilityNodeInfo root=getRootInActiveWindow();
            if(root==null){ui.postDelayed(tick,200);return;}
            boolean inChat=chat(root);
            root.recycle();
            if(!inChat){clear();return;}
            returnToDock();
            return;
        }
        if(!pressed){
            AccessibilityNodeInfo button=phone();
            if(button==null)lastMatch=0;
            else try {
                if(lastMatch==0 || button.getWindowId()!=window) {
                    lastMatch=now;window=button.getWindowId();
                } else if(now-lastMatch>=300) {
                    // One attempt. Never retry even if ChatGPT changes screen mid-action.
                    pressed=true; deadline=now+8000;
                    ui.removeCallbacks(expire);ui.postDelayed(expire,9000);
                    if(!button.refresh() || !usable(button) ||
                            !button.performAction(AccessibilityNodeInfo.ACTION_CLICK)){
                        fail(getString(R.string.unresponsive));return;
                    }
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
        AccessibilityNodeInfo root=getRootInActiveWindow();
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
            if(!q.isEmpty() || !dot || matches!=1)return null;
            AccessibilityNodeInfo result=button;button=null;return result;
        } finally {
            if(button!=null)button.recycle();
            for(AccessibilityNodeInfo n:q)n.recycle();
        }
    }
}
