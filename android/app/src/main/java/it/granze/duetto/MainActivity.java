package it.granze.duetto;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.admin.DevicePolicyManager;
import android.content.Context;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Color;
import android.content.pm.PackageManager;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Icon;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Bundle;

import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;
import java.util.ArrayList;
import java.util.List;
import static it.granze.duetto.Choice.Status;

public final class MainActivity extends Activity {
    static final int PAPER=0xfff6f5f1, MUTED=0xffb0b6ca, INK=0xff161821,
        SAGE=0xff86bba7, LILAC=0xffc2b7ff, LAYER=0xff222633;
    private Profiles profiles;

    private boolean previewClock;
    private DisplayLight light;
    private BatteryMonitor battery;
    private TextView temperature;
    private FrameLayout display;
    private ClockFace clock;
    private GradientDrawable callDot;

    boolean warmDisplay(){return light.night();}
    float displayBrightness(){return light.brightness();}
    HeatState batteryState(){return battery.state;}

    // Keep the current menu, voice listener and clock animation intact on sensor updates.
    private void updateBattery(){
        HeatState state=battery.state;
        applyScreen();
        if(clock!=null)clock.setBattery(state);
        if(temperature!=null){
            String value=state.reading(UiLanguage.locale(this),getString(R.string.temperature_unavailable));
            if(!value.contentEquals(temperature.getText())){
                temperature.setText(value);
                temperature.setContentDescription(getString(R.string.battery_temperature)+", "+value);
            }
        }
    }

    // Updating light must not restart listening, the flip animation, or a call timer.
    private void updateLight(){
        WindowManager.LayoutParams w=getWindow().getAttributes();
        if(w.screenBrightness!=light.brightness()){
            w.screenBrightness=light.brightness();
            getWindow().setAttributes(w);
        }
        if(display!=null)display.setBackgroundColor(light.night()?Color.BLACK:0xff090b11);
        if(clock!=null)clock.setNight(light.night());
        if(callDot!=null)callDot.setColor(light.night()?0xff55786c:SAGE);
    }

    private boolean active;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final Runnable sync=()->{ if(active) render(); };
    private final BroadcastReceiver changes=new BroadcastReceiver() {
        public void onReceive(Context c,Intent i) {
            ui.removeCallbacks(sync);
            ui.postDelayed(sync,250);
        }
    };
    @Override protected void onStart(){
        super.onStart();
        IntentFilter f=new IntentFilter();
        if(!profiles.isWork())battery.start();
        f.addAction(Intent.ACTION_MANAGED_PROFILE_AVAILABLE);
        f.addAction(Intent.ACTION_MANAGED_PROFILE_ADDED);
        f.addAction(Intent.ACTION_MANAGED_PROFILE_REMOVED);
        f.addAction(Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE);
        f.addAction(Intent.ACTION_MANAGED_PROFILE_UNLOCKED);
        if(Build.VERSION.SDK_INT>=33) registerReceiver(changes,f,Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(changes,f);
    }
    @Override protected void onStop(){
        battery.stop();
        unregisterReceiver(changes); ui.removeCallbacks(sync); super.onStop();
    }
    @Override protected void onActivityResult(int request,int result, Intent data) {
        super.onActivityResult(request,result,data);
        if(request==20) {ui.postDelayed(sync,800);ui.postDelayed(sync,3200);}
    }
    private void setMultiple(boolean value) {
        stopWake();
        profiles.useMultiple(value);
        render();
    }
    private int dp(int d) {return Math.round(d*getResources().getDisplayMetrics().density);}
    private LinearLayout box(int orient) {
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(orient);
        if(orient==LinearLayout.HORIZONTAL) l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    private TextView text(String s,int size,int color,boolean bold) {
        TextView t=new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(color);
        t.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",Typeface.NORMAL));
        t.setIncludeFontPadding(false); t.setLineSpacing(dp(2),1);
        return t;
    }
    private void put(LinearLayout l,View v,int margin) {
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin=dp(margin);l.addView(v,lp);
    }
    private void surface(View v,int color,int r) {
        GradientDrawable bg = new GradientDrawable(); bg.setColor(color); bg.setCornerRadius(dp(r));
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x337d879f),bg,null));
        v.setFocusable(true);
    }
    private TextView button(String s,int bg,int color,Runnable onClick) {
        TextView t=text(s,16,color,true);t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(54)); t.setPadding(dp(13),dp(10),dp(13),dp(10));
        surface(t,bg,18); t.setOnClickListener(v->onClick.run()); return t;
    }
    private void note(String s) {Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    private AlertDialog.Builder dialog(String title,String message) {
        return new AlertDialog.Builder(this).setTitle(title).setMessage(message);
    }
    private void info(String title,String message) {dialog(title,message).setPositiveButton(getString(R.string.close),null).show();}
    private void safe(Intent i) {
        try {startActivity(i);}catch(RuntimeException e){note(getString(R.string.profile_action_unavailable));}
    }
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        profiles=new Profiles(this);
        if(profiles.isWork())WorkDots.enable(this);
        light=new DisplayLight(profiles,this::updateLight);
        battery=new BatteryMonitor(this,this::updateBattery);
        if (!profiles.isWork() && profiles.prefs.getBoolean("dock",false))
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        if(b!=null){menu=b.getBoolean("menu");restoreY=b.getInt("scroll");}
    }
    @Override protected void onSaveInstanceState(Bundle out) {out.putBoolean("menu",menu);out.putInt("scroll",scroll==null?0:scroll.getScrollY());super.onSaveInstanceState(out);}
    @Override protected void onResume() {
        super.onResume();active=true; CallMonitor.watch(sync);
        if(!profiles.isWork())light.start();
        render();
        DotAccess.resumed(getWindow().getDecorView());
        afterGrant();
    }
    @Override public void onEnterAnimationComplete(){
        super.onEnterAnimationComplete();
        if(active)DotAccess.entered(getWindow().getDecorView());
    }
    @Override protected void onPause() {light.stop();active=false;ui.removeCallbacks(lookup); CallMonitor.unwatch(sync); stopWake();super.onPause();}
    @Override protected void onNewIntent(Intent i) {super.onNewIntent(i);stopWake();if(!DotAccess.identifying())menu=false;render();}
    private boolean menu;
    private ScrollView scroll;
    private int restoreY;

    @Override public void onBackPressed() {
        if(menu) openMenu(false); else super.onBackPressed();
    }
    private void openMenu(boolean open) {
        stopWake();
        menu=open; scroll=null; restoreY=0;
        render();
    }
    private void render() {
        if(training==null || CallMonitor.busy())stopWake();
        queueLookup();
        if(profiles.isWork()) {workScreen();return;}
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN
            |View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            |View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        display=null;clock=null;callDot=null;temperature=null;
        updateLight();
        boolean night=light.night();
        applyScreen();updateShortcuts();
        if(menu) {settingsScreen();return;}
        FrameLayout root=display=new FrameLayout(this);
        root.setBackgroundColor(night?Color.BLACK:0xff090b11);
        CallMonitor.Call call=CallMonitor.active(profiles);
        if(call==null) {
            ClockFace face=clock=new ClockFace(this,night,currentStyle(),previewClock,profiles.prefs.getBoolean("onlyTime",false));
            face.setBattery(battery.state);
            face.setFocusable(true);
            face.setOnClickListener(v->openMenu(true));
            face.setAccessibilityDelegate(new View.AccessibilityDelegate(){
                @Override public void onInitializeAccessibilityNodeInfo(View host,android.view.accessibility.AccessibilityNodeInfo info){
                    super.onInitializeAccessibilityNodeInfo(host,info);
                    info.addAction(new android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(
                            android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK,getString(R.string.open_settings)));
                }
            });
            root.addView(face,new FrameLayout.LayoutParams(-1,-1));
            previewClock=false;
            setContentView(root);queueClock();return;
        }
        root.addView(CallScreen.make(this,profiles,call),new FrameLayout.LayoutParams(-1,-1));
        FrameLayout tap=new FrameLayout(this);
        tap.setContentDescription(getString(R.string.open_menu));tap.setFocusable(true);
        tap.setOnClickListener(v->openMenu(true));
        View dot=new View(this);
        GradientDrawable circle=callDot=new GradientDrawable();circle.setShape(GradientDrawable.OVAL);
        circle.setColor(night?0xff55786c:SAGE);
        dot.setBackground(circle);
        tap.addView(dot,new FrameLayout.LayoutParams(dp(15),dp(15),Gravity.CENTER));
        FrameLayout.LayoutParams pos=new FrameLayout.LayoutParams(dp(56),dp(56),Gravity.TOP|Gravity.RIGHT);
        pos.setMargins(0,dp(12),dp(12),0);
        root.addView(tap,pos);setContentView(root);
    }
    private void workScreen() {
        ScrollView root=new ScrollView(this);
        root.setFitsSystemWindows(true);
        LinearLayout l=box(LinearLayout.VERTICAL);
        l.setPadding(dp(24),dp(24),dp(24),dp(24));root.addView(l);
        put(l,text(getString(R.string.work_app),28,PAPER,true),10);
        put(l,text(getString(R.string.work_explain),17,MUTED,false),18);
        put(l,button(getString(R.string.chatgpt_play),LILAC,INK,this::play),26);
        put(l,button(getString(R.string.chatgpt_here),LAYER,PAPER,()->{
            Intent i=getPackageManager().getLaunchIntentForPackage(Profiles.CHAT);
            if(i!=null)safe(i);else note(getString(R.string.no_chatgpt));
        }),12);
        setContentView(root);
    }
    private void section(LinearLayout parent,String name,int margin) {
        TextView t=text(name,12,SAGE,true);t.setLetterSpacing(.12f);
        t.setPadding(dp(4),0,0,dp(5));put(parent,t,margin);
    }
    private void item(LinearLayout parent,String name,Runnable action) {row(parent,name,null,action);}
    private void row(LinearLayout parent,String name,Boolean on,Runnable action) {
        LinearLayout l=box(LinearLayout.HORIZONTAL);l.setMinimumHeight(dp(53));
        l.setPadding(dp(15),dp(8),dp(14),dp(8));surface(l,0xff1a1e29,13);
        l.addView(text(name,16,PAPER,false),new LinearLayout.LayoutParams(0,-2,1));
        if(on==null) l.addView(text("›",24,MUTED,false));
        else {
            Switch sw=new Switch(this);sw.setChecked(on);sw.setClickable(false);sw.setFocusable(false);
            sw.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            l.addView(sw);l.setContentDescription(name+(on?getString(R.string.enabled):getString(R.string.disabled)));
        }
        l.setOnClickListener(v->{stopWake();action.run();});put(parent,l,4);
    }
    private void toggle(String key,boolean next){
        profiles.prefs.edit().putBoolean(key,next).apply();
        render();
    }
    private String[] clockStyles(){return getResources().getStringArray(R.array.clock_styles);}
    private int currentStyle(){
        int style=profiles.prefs.getInt("clockStyle",ClockLayout.LIGHT);
        return style>=0 && style<clockStyles().length?style:ClockLayout.LIGHT;
    }
    private void chooseStyle(){
        new AlertDialog.Builder(this).setTitle(getString(R.string.style))
            .setSingleChoiceItems(clockStyles(),currentStyle(),(d,i)->{
                profiles.prefs.edit().putInt("clockStyle",i).apply();
                previewClock=i==ClockLayout.FLIP;
                d.dismiss();openMenu(false);
            }).setNegativeButton(getString(R.string.cancel),null).show();
    }
    private void lightSettings(LinearLayout parent){
        if(light.available()){
            row(parent,getString(R.string.auto_brightness),light.automatic(),()->{
                light.setAutomatic(!light.automatic());
                render();
            });
        }
        if(light.automatic())return;
        LinearLayout group=box(LinearLayout.VERTICAL);
        group.setPadding(dp(15),dp(12),dp(14),dp(3));
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(0xff1a1e29);bg.setCornerRadius(dp(13));
        group.setBackground(bg);
        TextView value=text(getString(R.string.brightness_value,light.percent()),16,PAPER,false);
        group.addView(value);
        SeekBar slider=new SeekBar(this);
        slider.setMin(LightCurve.MIN);
        slider.setMax(100);
        slider.setProgress(light.percent());
        slider.setContentDescription(getString(R.string.fixed_brightness));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar bar,int progress,boolean user){
                if(!user)return;
                light.setFixed(progress);
                value.setText(getString(R.string.brightness_value,light.percent()));
            }
            public void onStartTrackingTouch(SeekBar bar){}
            public void onStopTrackingTouch(SeekBar bar){}
        });
        group.addView(slider,-1,dp(48));
        if(!light.available()){
            TextView note=text(getString(R.string.no_light_sensor),14,MUTED,false);
            note.setPadding(0,0,0,dp(10));group.addView(note);
        }
        put(parent,group,4);
    }
    private void settingsScreen() {
        int y=scroll==null?restoreY:scroll.getScrollY();
        boolean wide=getResources().getConfiguration().screenWidthDp>=650;
        boolean multi=profiles.multiple();
        LinearLayout page=box(LinearLayout.VERTICAL);
        page.setBackgroundColor(0xff0e1018);
        page.setPadding(dp(23),dp(9),dp(23),0);
        LinearLayout top=box(LinearLayout.HORIZONTAL);
        ImageView logo=new ImageView(this);logo.setImageResource(R.drawable.logo);
        top.addView(logo,dp(35),dp(35));
        ImageView brand=new ImageView(this);
        brand.setImageResource(R.drawable.wordmark);
        brand.setContentDescription(getTitle());
        brand.setScaleType(ImageView.ScaleType.FIT_START);
        brand.setPadding(dp(9),0,0,0);
        top.addView(brand,new LinearLayout.LayoutParams(0,dp(20),1));
        if(wide){
            TextView label=text(getString(R.string.battery_temperature),14,MUTED,false);
            label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            top.addView(label);
        }
        temperature=text("",16,SAGE,true);
        temperature.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.thermometer,0,0,0);
        temperature.setCompoundDrawablePadding(dp(4));
        temperature.setPadding(dp(9),0,dp(16),0);
        top.addView(temperature);
        updateBattery();
        TextView close=button("×",LAYER,PAPER,()->openMenu(false));
        close.setTextSize(26);close.setPadding(0,0,0,0);close.setContentDescription(getString(R.string.close_menu));
        top.addView(close,dp(48),dp(48));put(page,top,0);
        ScrollView pane=scroll=new ScrollView(this);
        page.addView(pane,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout content=box(wide?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        content.setGravity(Gravity.TOP);content.setPadding(0,dp(13),0,dp(30));pane.addView(content);
        LinearLayout left=box(LinearLayout.VERTICAL),right=box(LinearLayout.VERTICAL);
        content.addView(left,wide?new LinearLayout.LayoutParams(0,-2,1):new LinearLayout.LayoutParams(-1,-2));
        if(wide)content.addView(new View(this),dp(24),1);
        content.addView(right,wide?new LinearLayout.LayoutParams(0,-2,1.22f):new LinearLayout.LayoutParams(-1,-2));
        section(left,"CHATGPT",0);
        for(int i=0;i<profiles.count();i++) put(left,card(i),i==0?4:9);
        section(right,getString(R.string.preferences),wide?0:22);
        for(int i=0;i<profiles.count();i++){
            final int slot=i;
            String name=getString(R.string.voice_command)+(multi?" · "+profiles.alias(slot):"");
            row(right,name,WakeListener.enabled(profiles,slot),()->toggleVoiceCommand(slot));
        }
        item(right,getString(R.string.style_summary,clockStyles()[currentStyle()]),this::chooseStyle);
        boolean only=profiles.prefs.getBoolean("onlyTime",false);
        row(right,getString(R.string.only_time),only,()->toggle("onlyTime",!only));
        lightSettings(right);
        boolean dock=profiles.prefs.getBoolean("dock",false);
        row(right,getString(R.string.landscape),dock,()->{
            toggle("dock",!dock);
            setRequestedOrientation(!dock?ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE:ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
        });
        boolean powered=profiles.prefs.getBoolean("onPower",true);
        row(right,getString(R.string.stay_awake),powered,()->toggle("onPower",!powered));
        boolean unplugged=profiles.prefs.getBoolean("onBattery",false);
        row(right,getString(R.string.stay_awake_battery),unplugged,()->toggle("onBattery",!unplugged));
        section(right,getString(R.string.account),19);
        if(multi) {
            item(right,getString(R.string.single_account),()->dialog(getString(R.string.single_account),
                getString(R.string.single_explain))
                .setPositiveButton(getString(R.string.hide), (d,i)->setMultiple(false)).setNegativeButton(getString(R.string.cancel),null).show());
        } else {
            boolean known=profiles.prefs.contains(Profiles.BINDING);
            item(right,known?getString(R.string.show_second):getString(R.string.add_second),()->{
                setMultiple(true);
                if(!known) choose(1);
            });
        }
        if(multi && profiles.prefs.contains(Profiles.BINDING))
            item(right,getString(R.string.unlink_second),()->dialog(getString(R.string.unlink_title),getString(R.string.unlink_explain))
                .setPositiveButton(getString(R.string.unlink),(a,b)->unbind()).setNegativeButton(getString(R.string.cancel),null).show());
        section(right,getString(R.string.calls_heading),19);
        row(right,getString(R.string.call_screen),CallMonitor.ready(this),this::callSettings);
        row(right,getString(R.string.phone_action),DotAccess.available(),this::accessSettings);
        for(int i=0;i<profiles.count();i++){
            final int slot=i;
            if(WakeListener.has(profiles,i) || WakeListener.legacy(profiles,i))
                item(right,getString(R.string.voice_setup)+(multi?" · "+profiles.alias(slot):""),()->voiceOptions(slot));
        }
        section(right,getString(R.string.shortcuts),19);
        for(int slot=0;slot<profiles.count();slot++) {
            final int n=slot;
            item(right,getString(R.string.open_chatgpt)+(multi?" · "+profiles.alias(n):""),()->choose(n));
            item(right,getString(R.string.add_home,profiles.alias(n)),()->pin(n));
        }
        item(right,getString(R.string.guide),this::guide);
        setContentView(page);pane.post(()->pane.scrollTo(0,y));
    }
    private String label(Status s) {
        switch(s) {
            case READY: return getString(R.string.open_chatgpt);
            case MISSING: return getString(R.string.install);
            case NEED_PROFILE: return getString(R.string.create_profile);
            case NEED_BIND: return getString(R.string.link_profile);
            case REPLACED: return getString(R.string.check_profile);
            case PAUSED: return getString(R.string.profile_paused);
            case LOCKED: return getString(R.string.profile_locked);
            case AMBIGUOUS: return getString(R.string.profiles_found);
            default: return getString(R.string.check_access);
        }
    }
    private LinearLayout card(int slot) {
        boolean personal=slot==0;
        Profiles.Target target=profiles.resolve(slot);
        boolean callable=target.status==Status.READY && Build.VERSION.SDK_INT>=31;
        String alias=profiles.alias(slot);
        boolean first=callable && !profiles.setupComplete(slot);
        String action=callable?getString(first?R.string.setup_calls:R.string.tap_call):label(target.status);
        LinearLayout tile=box(LinearLayout.HORIZONTAL);
        surface(tile,personal?SAGE:LILAC,24);
        tile.setPadding(dp(18),dp(17),dp(16),dp(17));
        tile.setMinimumHeight(dp(108));

        FrameLayout badge=new FrameLayout(this);
        GradientDrawable circle=new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(personal?0xff28564b:0xff514378);
        badge.setBackground(circle);
        badge.setClipToOutline(true);
        badge.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        String letter=alias.substring(0,alias.offsetByCodePoints(0,1)).toUpperCase(UiLanguage.locale(this));
        TextView initial=text(letter,29,PAPER,true);
        initial.setGravity(Gravity.CENTER);
        badge.addView(initial,-1,-1);
        tile.addView(badge,dp(70),dp(70));
        DotAvatar.load(badge,profiles,slot,target);

        LinearLayout details=box(LinearLayout.VERTICAL);
        details.setPadding(dp(16),0,0,0);
        if(profiles.multiple()){
            TextView cap=text(personal?getString(R.string.personal_heading):getString(R.string.work_heading),11,INK,true);
            cap.setLetterSpacing(.10f);put(details,cap,0);
        }
        TextView name=text(alias,29,INK,true);
        name.setLetterSpacing(-.035f);
        name.setSingleLine(true);name.setEllipsize(TextUtils.TruncateAt.END);
        name.setAutoSizeTextTypeUniformWithConfiguration(15,29,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        name.setGravity(Gravity.CENTER_VERTICAL);
        details.addView(name,new LinearLayout.LayoutParams(-1,Math.max(dp(38),
                Math.round(getResources().getDisplayMetrics().scaledDensity*34))));
        int color=personal?0xff143d34:0xff37295c;
        TextView hint=text(action,15,color,true);
        if(callable){
            android.graphics.drawable.Drawable phone=getDrawable(R.drawable.phone).mutate();
            phone.setTint(color);phone.setBounds(0,0,dp(16),dp(16));
            hint.setCompoundDrawablesRelative(phone,null,null,null);
            hint.setCompoundDrawablePadding(dp(7));
        }
        put(details,hint,3);
        tile.addView(details,new LinearLayout.LayoutParams(0,-2,1));
        tile.setContentDescription((callable && !first?getString(R.string.call_name,alias):alias+", "+action)+
                (profiles.multiple()?(personal?getString(R.string.personal_suffix):getString(R.string.work_suffix)):""));
        tile.setOnClickListener(v->{
            stopWake();
            if(callable)dial(slot);else choose(slot);
        });
        return tile;
    }
    private void choose(int slot) {
        Profiles.Target t=profiles.resolve(slot);
        if(t.status==Status.READY) {
            if(profiles.launch(slot)) {probed.remove(t.serial);menu=false;restoreY=0;scroll=null;}
            else {render();note(getString(R.string.launch_failed));}
            return;
        }
        switch(t.status) {
            case MISSING:
                dialog(getString(R.string.install),slot==0?getString(R.string.install_personal)
                    :getString(R.string.install_work))
                    .setPositiveButton(slot==0?getString(R.string.play_store):getString(R.string.open_second),(d,i)->{if(slot==0) play();else if(!profiles.setupInWork())
                            info(getString(R.string.work_profile),getString(R.string.work_help));})
                    .setNegativeButton(getString(R.string.cancel),null).show();
                break;
            case NEED_PROFILE: createWork();break;
            case NEED_BIND:
            case REPLACED:
                if(t.user!=null && t.serial>=0) {
                    dialog(getString(R.string.link_second),getString(R.string.link_confirmation,t.serial,profiles.alias(1)))
                        .setNegativeButton(getString(R.string.cancel),null).setPositiveButton(getString(R.string.link),(d,i)->{
                            Profiles.Target now=profiles.resolve(1);
                            boolean same=now.serial==t.serial && t.user.equals(now.user);
                            if(same)profiles.prefs.edit().putLong(Profiles.BINDING,t.serial).apply();
                            else note(getString(R.string.profile_changed));
                            render();
                            if(same && Build.VERSION.SDK_INT>=31 && profiles.resolve(1).status==Status.READY)
                                showFirstCall(1);
                        }).show();
                } else {
                    dialog(getString(R.string.profile_hidden),getString(R.string.work_hidden))
                       .setPositiveButton(getString(R.string.forget),(d,i)->unbind()).setNegativeButton(getString(R.string.cancel),null).show();
                }
                break;
            case LOCKED: info(getString(R.string.unlock_title),getString(R.string.unlock_help));break;
            case PAUSED: info(getString(R.string.work_paused),getString(R.string.resume_work));break;
            case AMBIGUOUS: info(getString(R.string.profiles_visible),getString(R.string.multiple_help));break;
            default: info(getString(R.string.access_unavailable),getString(R.string.access_help));break;
        }
    }
    private void play() {
        // Only the local Play Store is used. No fallback to a different profile.
        if (ProfileAdmin.ownsWork(this)) {
            DevicePolicyManager d=getSystemService(DevicePolicyManager.class);
            for(String pkg:new String[]{"com.android.vending","com.android.chrome"}) {
                try {d.enableSystemApp(ProfileAdmin.component(this),pkg);}catch(RuntimeException ignored){}
            }
        }
        safe(new Intent(Intent.ACTION_VIEW,Uri.parse("market://details?id="+Profiles.CHAT)).setPackage("com.android.vending"));
    }
    private void createWork() {
        if(!ProfileAdmin.supported(this)) {
            info(getString(R.string.setup_unavailable),getString(R.string.setup_unsupported));return;
        }
        dialog(getString(R.string.create_separate),getString(R.string.setup_notice))
            .setPositiveButton(getString(R.string.continue_android),(d,i)->{
                if(profiles.resolve(1).status!=Status.NEED_PROFILE || !ProfileAdmin.supported(this)) {render();return;}
                try {startActivityForResult(ProfileAdmin.createIntent(this),20);}
                catch(RuntimeException e){note(getString(R.string.setup_failed));}
            }).setNegativeButton(getString(R.string.cancel),null).show();
    }
    private void unbind() {
        probed.remove(profiles.prefs.getLong(Profiles.BINDING,-1));
        profiles.prefs.edit().remove("dotName1").remove("identitySerial1").apply();
        profiles.clearSetup(1);
        WakeListener.forget(profiles,1);
        DotAvatar.forget(this,1);
        profiles.prefs.edit().remove(Profiles.BINDING).apply();
        setMultiple(false);
    }
    private void accessSettings(){
        dialog(getString(R.string.phone_action),getString(R.string.accessibility_notice))
            .setPositiveButton(getString(R.string.accessibility),(d,i)->safe(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)))
            .setNegativeButton(getString(R.string.close),null).show();
    }
    private boolean readyToCall(){
        if(!CallMonitor.ready(this)){callSettings();return false;}
        if(!DotAccess.available()){accessSettings();return false;}
        if(CallMonitor.busy()){note(getString(R.string.busy));return false;}
        return true;
    }
    private String firstCallSteps(int account){
        return getString(account)+getString(R.string.first_call_steps);
    }
    // Explicit, manual first call. Never hide the system microphone prompt under the clock.
    private boolean showFirstCall(int slot){
        if(Build.VERSION.SDK_INT<31 || profiles.setupComplete(slot))return false;
        Profiles.Target target=profiles.resolve(slot);
        if(target.status!=Status.READY){choose(slot);return true;}
        if(CallMonitor.busy()){note(getString(R.string.busy));return true;}
        stopWake();
        boolean listener=CallMonitor.ready(this);
        String steps=firstCallSteps(slot==1?R.string.first_work:R.string.first_personal);
        if(!listener)steps=getString(R.string.first_notifications)+steps;
        AlertDialog.Builder guide=dialog(getString(R.string.first_call_title,profiles.alias(slot)),steps)
            .setNegativeButton(R.string.later,null);
        if(listener){
            guide.setPositiveButton(R.string.open_chatgpt,(d,i)->{
                Profiles.Target now=profiles.resolve(slot);
                if(CallMonitor.busy() || now.status!=Status.READY || now.serial!=target.serial){
                    note(getString(R.string.check_profile_chat));return;
                }
                probed.add(now.serial);
                if(!profiles.openDot(now,slot) && !profiles.launch(slot))
                    note(getString(R.string.launch_failed));
            });
            guide.setNeutralButton(R.string.already_done,(d,i)->{
                profiles.confirmSetup(slot,target.serial);
                render();
            });
        }else guide.setPositiveButton(R.string.call_screen,(d,i)->callSettings());
        guide.show();
        return true;
    }
    private void dial(int slot){
        stopWake();
        if(!active || showFirstCall(slot) || !readyToCall())return;
        if(!DotAccess.dial(profiles,slot)){
            note(slot==1?getString(R.string.open_work_first):getString(R.string.check_chatgpt));return;
        }
        menu=false;restoreY=0;scroll=null;
    }
    private void callSettings() {
        if(Build.VERSION.SDK_INT<31){info(getString(R.string.calls_title),getString(R.string.calls_os));return;}
        boolean hasAccess=getSystemService(android.app.NotificationManager.class)
                .isNotificationListenerAccessGranted(new ComponentName(this,CallMonitor.class));
        dialog(getString(R.string.call_screen), (hasAccess?getString(R.string.notifications_yes):getString(R.string.notifications_no))
             +getString(R.string.notification_scope)
             +getString(R.string.notification_data))
            .setPositiveButton(getString(R.string.android_settings),(d,i)->safe(new Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)))
            .setNegativeButton(getString(R.string.close),null).show();
    }
    private void guide() {
        stopWake();
        String extra=profiles.multiple()
            ? getString(R.string.help_dual)
            : getString(R.string.help_single);
        dialog(getString(R.string.help_title),getString(R.string.help_text)+extra)
            .setNegativeButton(R.string.first_call,(d,i)->info(getString(R.string.mic_chatgpt),
                    firstCallSteps(R.string.first_generic)))
            .setNeutralButton(getString(R.string.licenses),(d,i)->licenses())
            .setPositiveButton(getString(R.string.close),null).show();
    }
    private void licenses(){
        StringBuilder text=new StringBuilder();
        try {
            for(String file:new String[]{"LICENSE.txt","NOTICE.txt"}){
                try(java.io.BufferedReader reader=new java.io.BufferedReader(
                        new java.io.InputStreamReader(getAssets().open(file),"UTF-8"))){
                    String line;
                    while((line=reader.readLine())!=null)text.append(line).append('\n');
                    text.append('\n');
                }
            }
            info(getString(R.string.licenses),text.toString().trim());
        }catch(java.io.IOException e){note(getString(R.string.notices_missing));}
    }
    private void applyScreen() {
        int flag=WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
        boolean keep=battery.state.keepScreenOn(profiles.prefs.getBoolean("onPower",true),
                profiles.prefs.getBoolean("onBattery",false));
        if(keep!=((getWindow().getAttributes().flags&flag)!=0)){
            if(keep)getWindow().addFlags(flag);
            else getWindow().clearFlags(flag);
        }
    }
    private ShortcutInfo shortcut(int n) {
        Intent i=new Intent(this,n==0?OpenPersonal.class:OpenWork.class).setAction(Intent.ACTION_VIEW);
        return new ShortcutInfo.Builder(this,"duetto"+n).setShortLabel(profiles.alias(n))
            .setLongLabel(getString(R.string.open_name,profiles.alias(n)))
            .setIcon(Icon.createWithResource(this,n==0?R.drawable.sage:R.drawable.lilac))
            .setRank(n).setIntent(i).build();
    }
    private void updateShortcuts() {
        try {
            ShortcutManager m=getSystemService(ShortcutManager.class);
            List<ShortcutInfo> existing=m.getDynamicShortcuts();
            if(existing.size()==profiles.count()) {
                boolean match=true;
                for(ShortcutInfo s:existing) {
                    int slot=s.getId().equals("duetto0")?0:1;
                    if(!Choice.enabled(slot,profiles.count()) || !profiles.alias(slot).contentEquals(s.getShortLabel())
                            || !getString(R.string.open_name,profiles.alias(slot)).equals(s.getLongLabel())) match=false;
                }
                if(match) return;
            }
            List<ShortcutInfo> list=new ArrayList<>(); for(int i=0;i<profiles.count();i++) list.add(shortcut(i));
            m.setDynamicShortcuts(list);
            m.updateShortcuts(list);
        } catch(RuntimeException ignored) {}
    }
    private void pin(int n) {
        try {
            ShortcutManager m=getSystemService(ShortcutManager.class);
            if(m.isRequestPinShortcutSupported() && m.requestPinShortcut(shortcut(n),null)) return;
        }catch(RuntimeException ignored){}
        note(getString(R.string.pin_hint));
    }
    private WakeListener wake;
    private AlertDialog training;
    private int requested=-1;
    private final Runnable armClock=this::listenAtClock;
    private Runnable pending;
    private TextView undo;
    private void stopWake(){
        ui.removeCallbacks(armClock);
        if(pending!=null){ui.removeCallbacks(pending);pending=null;}
        if(undo!=null){if(undo.getParent() instanceof FrameLayout)((FrameLayout)undo.getParent()).removeView(undo);undo=null;}
        if(wake!=null){wake.close();wake=null;}
        if(training!=null){training.dismiss();training=null;}
    }
    private boolean mayListen(){
        return active && !menu && hasWindowFocus() && !profiles.isWork() && !profiles.locked()
            && !CallMonitor.busy() && CallMonitor.ready(this) && DotAccess.available()
            && checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED;
    }
    @Override public void onWindowFocusChanged(boolean focused){
        super.onWindowFocusChanged(focused);
        if(!focused && !menu)stopWake();
        if(focused && active && !offerVoiceUpdate()){queueLookup();if(!menu)queueClock();}
    }
    private final Runnable lookup=this::discover;
    private static final java.util.Set<Long> probed=new java.util.HashSet<>();
    private void queueLookup(){
        ui.removeCallbacks(lookup);
        if(active && Build.VERSION.SDK_INT>=31 && !profiles.isWork())ui.postDelayed(lookup,440);
    }
    private void discover(){
        if(!active || !hasWindowFocus() || isFinishing() || profiles.locked() || profiles.isWork()
                || CallMonitor.busy() || DotAccess.running() || training!=null || pending!=null)return;
        for(int slot=0;slot<profiles.count();slot++){
            if(profiles.identified(slot))continue;
            // Keep a newly linked work profile on its instructions until the user chooses to open it.
            if(slot==1 && !profiles.setupComplete(slot))continue;
            Profiles.Target t=profiles.resolve(slot);
            if(t.status!=Status.READY || t.serial<0 || probed.contains(t.serial))continue;
            if(!DotAccess.available()){
                if(!profiles.prefs.getBoolean("identityNotice",false) &&
                        !getSystemService(android.view.accessibility.AccessibilityManager.class).isEnabled()){
                    profiles.prefs.edit().putBoolean("identityNotice",true).apply();
                    dialog(getString(R.string.find_dot),getString(R.string.find_explain))
                        .setPositiveButton(getString(R.string.accessibility),(d,i)->safe(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)))
                        .setNegativeButton(getString(R.string.later),null).show();
                }
                return;
            }
            probed.add(t.serial);
            stopWake();
            if(!DotAccess.identify(profiles,slot))queueClock();
            return;
        }
    }
    private void queueClock(){
        ui.removeCallbacks(armClock);
        if(active && !menu && !profiles.isWork() && !CallMonitor.busy())ui.postDelayed(armClock,850);
    }
    private void listenAtClock(){
        if(!mayListen() || wake!=null || pending!=null || DotAccess.running())return;
        boolean any=false;
        for(int i=0;i<profiles.count();i++)if(WakeListener.enabled(profiles,i))any=true;
        if(!any)return;
        wake=new WakeListener();
        wake.start(profiles,-1,new WakeListener.Events(){
            public void trained(WakeWord.Model m){}
            public void progress(String s){}
            public void failed(String problem){stopWake();note(problem);}
            public void detected(int slot){
                stopWake();
                if(!mayListen() || !WakeListener.enabled(profiles,slot))return;
                String name=profiles.alias(slot);
                undo=button(getString(R.string.call_undo,name),SAGE,INK,()->{stopWake();queueClock();});
                FrameLayout.LayoutParams pos=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
                pos.bottomMargin=dp(12);
                ((FrameLayout)findViewById(android.R.id.content)).addView(undo,pos);
                pending=()->{
                    if(!mayListen() || !WakeListener.enabled(profiles,slot)){stopWake();return;}
                    dial(slot);
                };
                ui.postDelayed(pending,1000);
            }
        });
    }
    private void toggleVoiceCommand(int slot){
        if(!WakeListener.enabled(profiles,slot) && showFirstCall(slot))return;
        if(!WakeListener.has(profiles,slot)){voiceOptions(slot);return;}
        boolean on=WakeListener.enabled(profiles,slot);
        if(!on){
            if(!readyToCall())return;
            if(profiles.resolve(slot).status!=Status.READY){note(getString(R.string.check_profile_chat));return;}
            if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
                requested=slot;
                resumeTrained=true;
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},41);
                return;
            }
        }
        WakeListener.enable(profiles,slot,!on);
        render();
    }
    private boolean resumeTrained,offeredUpdate;
    // A previous name-only model can neither arm the clock nor be enabled.
    // Invite the user once, without starting the mic or deleting their model.
    private boolean offerVoiceUpdate(){
        if(offeredUpdate || menu || training!=null || pending!=null || requested>=0 ||
                profiles.isWork() || profiles.locked() || isFinishing() ||
                CallMonitor.busy() || DotAccess.running())return false;
        for(int i=0;i<profiles.count();i++){
            if(!WakeListener.needsReminder(profiles,i))continue;
            offeredUpdate=true;
            WakeListener.enable(profiles,i,false);
            explainCommand(i,true);
            return true;
        }
        return false;
    }
    private void explainCommand(int slot,boolean upgrade){
        boolean legacy=WakeListener.legacy(profiles,slot);
        String message=(legacy?getString(R.string.replace_name)+"\n\n":"")+
                getString(R.string.teach_phrase,WakeListener.phrase(profiles,slot));
        AlertDialog.Builder guide=dialog(getString(R.string.voice_setup),message)
            .setPositiveButton(R.string.record_phrase,(d,i)->{
                if(upgrade){
                    openMenu(true);
                    if(showFirstCall(slot))return;
                }
                prepareLearning(slot);
            })
            .setNegativeButton(upgrade?R.string.later:R.string.cancel,null);
        if(legacy && !upgrade)guide.setNeutralButton(R.string.forget_voice,(d,i)->{
            WakeListener.forget(profiles,slot);render();
        });
        guide.show();
    }
    private void voiceOptions(int slot){
        if(!WakeListener.has(profiles,slot)){explainCommand(slot,false);return;}
        String label=profiles.identified(slot)||profiles.multiple()?" · "+profiles.alias(slot):"";
        new AlertDialog.Builder(this).setTitle(getString(R.string.voice_setup)+label)
            .setItems(new String[]{getString(R.string.probe),getString(R.string.train_again),getString(R.string.forget_voice)},(d,i)->{
            if(i==0)testVoice(slot);
            else if(i==1)explainCommand(slot,false);
            else {WakeListener.forget(profiles,slot);render();}
        }).setNegativeButton(getString(R.string.close),null).show();
    }
    private int probeMessage(WakeWord.Verdict result){
        switch(result){
            case MATCH:return R.string.probe_match;
            case OTHER:return R.string.probe_other;
            case AMBIGUOUS:return R.string.probe_ambiguous;
            case DURATION:return R.string.probe_duration;
            case SHORT:return R.string.probe_short;
            case LONG:return R.string.probe_long;
            case NO_SIGNAL:return R.string.probe_no_signal;
            default:return R.string.probe_different;
        }
    }
    private void testVoice(int slot){
        if(!active || !menu || !WakeListener.has(profiles,slot))return;
        if(CallMonitor.busy()){note(getString(R.string.busy));return;}
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
            note(getString(R.string.mic_missing));return;
        }
        stopWake();
        AlertDialog test=dialog(getString(R.string.probe)+" · "+profiles.alias(slot),getString(R.string.quiet))
            .setNegativeButton(R.string.close,null)
            .setPositiveButton(R.string.retry,(d,i)->testVoice(slot)).create();
        training=test;
        DotAccess.reportProbe(null);
        test.setOnDismissListener(d->{if(training==d){DotAccess.reportProbe(null);training=null;stopWake();}});
        test.setCanceledOnTouchOutside(false);
        test.show();
        test.getButton(AlertDialog.BUTTON_POSITIVE).setVisibility(View.GONE);
        wake=new WakeListener();
        wake.test(profiles,slot,new WakeListener.ProbeEvents(){
            public void progress(String prompt){if(training==test)test.setMessage(prompt);}
            public void failed(String problem){finishTest(problem);}
            public void tested(int hits,int count,WakeWord.Verdict problem,String report){
                if(training!=test)return;
                DotAccess.reportProbe(report);
                String message=getString(R.string.probe_count,hits,count);
                if(problem!=null)message+="\n\n"+getString(probeMessage(problem));
                finishTest(message);
            }
            private void finishTest(String message){
                if(training!=test)return;
                wake.close();wake=null;
                test.setMessage(message);
                test.getButton(AlertDialog.BUTTON_POSITIVE).setVisibility(View.VISIBLE);
            }
        });
    }
    private void prepareLearning(int slot){
        resumeTrained=false;
        if(!readyToCall())return;
        if(profiles.resolve(slot).status!=Status.READY){note(getString(R.string.profile_first));return;}
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
            requested=slot;
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},41);
        } else beginLearning(slot);
    }
    private void afterGrant(){
        if(requested<0 || !active || !menu)return;
        int slot=requested;requested=-1;
        boolean resume=resumeTrained;resumeTrained=false;
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
            note(getString(R.string.mic_missing));return;
        }
        if(resume && WakeListener.has(profiles,slot)){
            WakeListener.enable(profiles,slot,true);render();
        }else beginLearning(slot);
    }
    private void beginLearning(int slot){
        if(!active || !menu || !readyToCall())return;
        stopWake();
        training=dialog(getString(R.string.voice_setup),getString(R.string.quiet))
            .setNegativeButton(getString(R.string.cancel),null).create();
        training.setOnDismissListener(d->{if(training==d){training=null;stopWake();}});
        training.setCanceledOnTouchOutside(false);
        training.show();
        wake=new WakeListener();
        wake.start(profiles,slot,new WakeListener.Events(){
            public void detected(int n){}
            public void progress(String prompt){if(training!=null)training.setMessage(prompt);}
            public void failed(String problem){stopWake();info(getString(R.string.voice_setup),problem);}
            public void trained(WakeWord.Model m){
                stopWake();
                try{WakeListener.save(profiles,slot,m);}
                catch(java.io.IOException e){info(getString(R.string.retry),getString(R.string.save_failed));return;}
                openMenu(false);
                note(getString(R.string.wake_ready,WakeListener.phrase(profiles,slot)));
            }
        });
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(code,permissions,results);
        if(code==41)afterGrant();
    }
}
