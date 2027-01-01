package it.granze.duetto;

import java.util.Locale;
import static android.os.PowerManager.*;
import static android.os.BatteryManager.*;
import static it.granze.duetto.HeatState.Warning.*;

public final class HeatTest {
    private static void check(boolean ok,String message) {
        if(!ok)throw new AssertionError(message);
    }
    private static void powerAndLevel(){
        HeatState s=new HeatState();
        check(!s.lowBattery() && s.displayedPercent(true)==-1,"no reading at startup");
        for(boolean plugged:new boolean[]{true,false}){
            for(int level:new int[]{11,10,9,1,0,10,11,100,-1,101}){
                s.battery(true,300,BATTERY_HEALTH_GOOD,level,100,plugged);
                boolean low=!plugged && level>=0 && level<=10;
                check(s.lowBattery()==low,"threshold "+level);
                check(s.displayedPercent(true)==(low?level:-1),"time only "+level);
                check(s.displayedPercent(false)==(level>100?-1:level),"standard "+level);
                check(s.keepScreenOn(true,false)==plugged,"charging only");
                check(s.keepScreenOn(false,true)!=plugged,"battery only");
                check(s.keepScreenOn(true,true) && !s.keepScreenOn(false,false),"both or neither");
            }
        }
        s.battery(true,300,BATTERY_HEALTH_OVERHEAT,1,10,false);
        check(s.displayedPercent(true)==10 && s.warning()==BATTERY,"heat and low charge coexist");
        s.battery(true,300,BATTERY_HEALTH_GOOD,1,10,true);
        check(!s.lowBattery() && s.displayedPercent(true)==-1 && s.displayedPercent(false)==10,
                "reconnecting at the same percentage");
        s.battery(false,300,BATTERY_HEALTH_UNKNOWN,0,100,false);
        check(!s.lowBattery() && s.displayedPercent(true)==-1,"missing battery");
    }
    public static void main(String[] args) {
        powerAndLevel();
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
        System.out.println("OK: independent screen settings, low charge in both clock modes, heat and recovery");
    }
}
