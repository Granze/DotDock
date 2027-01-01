package it.granze.duetto;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Bundle;

/** Only enabled in the managed profile. Opens the Dot page locally without dialing. */
public final class WorkDots extends Activity {
    static void enable(Context c){
        if(!new Profiles(c).isWork())return;
        try {
            c.getPackageManager().setComponentEnabledSetting(new ComponentName(c,WorkDots.class),
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,PackageManager.DONT_KILL_APP);
        } catch(RuntimeException ignored){}
    }
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Profiles p=new Profiles(this);
        if(p.isWork() && !p.locked())Profiles.openLocal(this);
        finish();
    }
}
