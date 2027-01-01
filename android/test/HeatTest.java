package it.granze.duetto;

import java.util.Locale;
import static android.os.PowerManager.*;
import static android.os.BatteryManager.*;
import static it.granze.duetto.HeatState.Warning.*;

public final class HeatTest {
    private static void check(boolean ok,String message) {
        if(!ok)throw new AssertionError(message);
    }
    public static void main(String[] args) {
        HeatState s=new HeatState();
        check(s.warning()==NONE && s.reading(Locale.ITALY,"–").equals("–"),"unknown at start");
        s.battery(true,278,BATTERY_HEALTH_GOOD,5,8,true);
        check(s.reading(Locale.ITALY,"–").equals("27,8 °C"),"Italian tenths");
        check(s.reading(Locale.US,"–").equals("27.8 °C"),"English tenths");
        check(s.percent==63 && s.plugged && s.warning()==NONE,"charging normally");
        s.battery(true,350,BATTERY_HEALTH_GOOD,100,100,true);
        for(int i=THERMAL_STATUS_NONE;i<=THERMAL_STATUS_MODERATE;i++){
            s.thermal(i);
            check(s.warning()==NONE,"no warning for ordinary heat");
        }
        for(int i=THERMAL_STATUS_SEVERE;i<=THERMAL_STATUS_SHUTDOWN;i++){
            s.thermal(i);
            check(s.warning()==PHONE,"thermal warning "+i);
        }
        s.battery(true,HeatState.UNKNOWN,BATTERY_HEALTH_OVERHEAT,100,100,true);
        check(s.warning()==BATTERY && s.reading(Locale.US,"n/a").equals("n/a"),"battery with no reading");
        s.thermal(THERMAL_STATUS_NONE);
        check(s.warning()==BATTERY,"clearing thermal status cannot clear battery warning");
        s.battery(true,420,BATTERY_HEALTH_OVERHEAT,100,100,false);
        check(!s.plugged && s.warning()==BATTERY,"still warm after unplugging");
        s.thermal(THERMAL_STATUS_SEVERE);
        s.battery(true,370,BATTERY_HEALTH_GOOD,99,100,false);
        check(s.warning()==PHONE,"clearing battery warning cannot clear thermal warning");
        s.thermal(THERMAL_STATUS_MODERATE);
        check(s.warning()==NONE,"automatic recovery");
        s.battery(false,295,BATTERY_HEALTH_UNKNOWN,100,100,true);
        check(s.reading(Locale.ITALY,"–").equals("–") && s.percent==-1,"absent battery");
        s.battery(true,0,BATTERY_HEALTH_UNKNOWN,0,0,false);
        check(s.reading(Locale.ITALY,"–").equals("0,0 °C") && s.percent==-1,"real zero");
        s.battery(true,-14,BATTERY_HEALTH_COLD,9,100,false);
        check(s.reading(Locale.ITALY,"–").equals("-1,4 °C") && s.warning()==NONE,"below zero");
        System.out.println("OK: battery temperature, charge, Android heat warnings and recovery");
    }
}
