package it.granze.duetto;

import android.app.admin.DeviceAdminReceiver;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.UserManager;

/** Only the optional, locally created work profile. No remote management. */
public final class ProfileAdmin extends DeviceAdminReceiver {
    static ComponentName component(Context c) { return new ComponentName(c, ProfileAdmin.class); }

    static boolean ownsWork(Context c) {
        DevicePolicyManager d = c.getSystemService(DevicePolicyManager.class);
        return c.getSystemService(UserManager.class).isManagedProfile()
            && d != null && d.isProfileOwnerApp(c.getPackageName());
    }

    static boolean supported(Context c) {
        try {
            DevicePolicyManager d = c.getSystemService(DevicePolicyManager.class);
            return !c.getSystemService(UserManager.class).isManagedProfile() && d != null
                && d.isProvisioningAllowed(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE);
        } catch (RuntimeException e) { return false; }
    }

    static Intent createIntent(Context c) {
        return new Intent(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE)
            .putExtra(DevicePolicyManager.EXTRA_PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME, component(c));
    }

    static boolean init(Context c) {
        if (!ownsWork(c)) return false;
        DevicePolicyManager d = c.getSystemService(DevicePolicyManager.class);
        try {
            d.setProfileName(component(c), "DotDock");
            d.setProfileEnabled(component(c));
            WorkDots.enable(c);
            return true;
        } catch (RuntimeException e) { return false; }
    }

    @Override public void onProfileProvisioningComplete(Context c, Intent i) { init(c); }
}
