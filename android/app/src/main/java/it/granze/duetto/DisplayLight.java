package it.granze.duetto;

import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;

/** Activity-scoped light sensor. All callbacks and window changes run on the UI thread. */
final class DisplayLight implements SensorEventListener {
    private static final String AUTO="ambientLight", FIXED="fixedBrightness";
    private final SensorManager sensors;
    private final SharedPreferences prefs;
    private final Runnable changed;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private Sensor light;
    private boolean listening,night,first=true;
    private int level,target,pending=-1;

    DisplayLight(Profiles profiles,Runnable changed) {
        prefs=profiles.prefs;
        this.changed=changed;
        sensors=profiles.ctx.getSystemService(SensorManager.class);
        if(sensors!=null)light=sensors.getDefaultSensor(Sensor.TYPE_LIGHT);
        // Keep a previously selected night setting dim until the user opts into automatic light.
        boolean oldNight=prefs.getBoolean("night",false);
        if(!prefs.contains(AUTO) && oldNight)
            prefs.edit().putBoolean(AUTO,false).putInt(FIXED,4).remove("night").apply();
        level=target=Math.max(LightCurve.MIN,Math.min(100,prefs.getInt(FIXED,35)));
        night=LightCurve.warm(level,false);
    }

    boolean available(){return light!=null;}
    boolean automatic(){return available() && prefs.getBoolean(AUTO,true);}
    boolean night(){return night;}
    int percent(){return level;}
    float brightness(){return level/100f;}

    void start(){
        if(!automatic() || listening)return;
        try{listening=sensors.registerListener(this,light,SensorManager.SENSOR_DELAY_NORMAL);}
        catch(RuntimeException ignored){listening=false;}
        if(!listening)light=null;
    }
    void stop(){
        if(listening)sensors.unregisterListener(this);
        listening=false;
        ui.removeCallbacksAndMessages(null);
        pending=-1;
        target=level;
    }
    void setAutomatic(boolean enabled){
        stop();
        SharedPreferences.Editor edit=prefs.edit().putBoolean(AUTO,enabled);
        if(enabled){
            first=true;
            edit.apply();
            start();
        }else{
            // The first switch to fixed light holds the current level.
            edit.putInt(FIXED,prefs.getInt(FIXED,level)).apply();
            setFixed(prefs.getInt(FIXED,level));
        }
    }
    void setFixed(int value){
        if(automatic())return;
        level=target=Math.max(LightCurve.MIN,Math.min(100,value));
        night=LightCurve.warm(level,false);
        prefs.edit().putInt(FIXED,level).apply();
        changed.run();
    }

    private final Runnable settle=()->{
        target=pending;
        pending=-1;
        fade();
    };
    private final Runnable nextFrame=this::fade;
    private void fade(){
        ui.removeCallbacks(nextFrame);
        if(!listening || level==target)return;
        level=LightCurve.step(level,target);
        night=LightCurve.warm(level,night);
        changed.run();
        if(level!=target)ui.postDelayed(nextFrame,80);
    }
    @Override public void onSensorChanged(SensorEvent event){
        if(!listening || event.values.length==0)return;
        int next=LightCurve.percent(event.values[0]);
        if(next<0)return;
        if(first){
            first=false;
            level=target=next;
            night=LightCurve.warm(level,false);
            changed.run();
            return;
        }
        // TYPE_LIGHT may report only one sample per change. Schedule even without a second event.
        if(Math.abs(next-target)<2){
            ui.removeCallbacks(settle);
            pending=-1;
            return;
        }
        if(pending<0 || (pending<target)!=(next<target)){
            ui.removeCallbacks(settle);
            ui.postDelayed(settle,next<target?2200:750);
        }
        pending=next;
    }
    @Override public void onAccuracyChanged(Sensor s,int accuracy){}
}
