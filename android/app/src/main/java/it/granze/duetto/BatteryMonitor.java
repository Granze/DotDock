package it.granze.duetto;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Build;
import android.os.PowerManager;

/** Only the visible personal activity listens. Both callbacks run on the main thread. */
final class BatteryMonitor {
    final HeatState state=new HeatState();
    private final Context context;
    private final PowerManager power;
    private final Runnable changed;
    private boolean active,listening;

    BatteryMonitor(Context context,Runnable changed) {
        this.context=context;
        this.changed=changed;
        power=context.getSystemService(PowerManager.class);
    }
    private final BroadcastReceiver receiver=new BroadcastReceiver() {
        @Override public void onReceive(Context c,Intent intent) {
            if(!active)return;
            read(intent);
            changed.run();
        }
    };
    private final PowerManager.OnThermalStatusChangedListener thermal=this::onThermal;
    private void onThermal(int status) {
        if(!active)return;
        state.thermal(status);
        changed.run();
    }
    private void read(Intent data) {
        if(data==null)data=new Intent();
        state.battery(data.getBooleanExtra(BatteryManager.EXTRA_PRESENT,true),
            data.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,HeatState.UNKNOWN),
            data.getIntExtra(BatteryManager.EXTRA_HEALTH,BatteryManager.BATTERY_HEALTH_UNKNOWN),
            data.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),data.getIntExtra(BatteryManager.EXTRA_SCALE,100),
            data.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0);
    }
    void start() {
        if(active)return;
        active=true;
        IntentFilter filter=new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        read(Build.VERSION.SDK_INT>=33?context.registerReceiver(receiver,filter,Context.RECEIVER_NOT_EXPORTED)
            :context.registerReceiver(receiver,filter));
        state.thermal(PowerManager.THERMAL_STATUS_NONE);
        if(power!=null) {
            try {
                power.addThermalStatusListener(thermal);
                listening=true;
                state.thermal(power.getCurrentThermalStatus());
            } catch(RuntimeException ignored) {
                // Devices without a working thermal service still report battery health.
            }
        }
        changed.run();
    }
    void stop() {
        if(!active)return;
        active=false;
        context.unregisterReceiver(receiver);
        if(listening) {
            try {power.removeThermalStatusListener(thermal);} catch(RuntimeException ignored) {}
            listening=false;
        }
    }
}
