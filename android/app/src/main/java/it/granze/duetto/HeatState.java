package it.granze.duetto;

import android.os.BatteryManager;
import android.os.PowerManager;
import java.util.Locale;

/** The battery temperature and the two independent Android warnings have different sources. */
final class HeatState {
    enum Warning { NONE, BATTERY, PHONE }
    static final int UNKNOWN=Integer.MIN_VALUE;
    private int tenths=UNKNOWN;
    private boolean overheated,severe;
    int percent=-1;
    boolean plugged;

    void battery(boolean present,int temperature,int health,int level,int scale,boolean connected) {
        tenths=present?temperature:UNKNOWN;
        overheated=present && health==BatteryManager.BATTERY_HEALTH_OVERHEAT;
        percent=present && level>=0 && level<=scale && scale>0?Math.round(100f*level/scale):-1;
        plugged=connected;
    }
    void thermal(int status) {
        severe=status>=PowerManager.THERMAL_STATUS_SEVERE;
    }
    boolean keepScreenOn(boolean onPower,boolean onBattery) {
        return plugged?onPower:onBattery;
    }
    boolean lowBattery() {
        return !plugged && percent>=0 && percent<=10;
    }
    int displayedPercent(boolean timeOnly) {
        return timeOnly && !lowBattery()?-1:percent;
    }
    Warning warning() {
        if(overheated)return Warning.BATTERY;
        return severe?Warning.PHONE:Warning.NONE;
    }
    String reading(Locale locale,String unavailable) {
        return tenths==UNKNOWN?unavailable:String.format(locale,"%.1f °C",tenths/10.0);
    }
}
