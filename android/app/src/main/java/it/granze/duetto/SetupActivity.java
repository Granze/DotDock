package it.granze.duetto;

import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.Intent;
import android.os.Bundle;
import java.util.ArrayList;

/** Only the system provisioning wizard is allowed to start this activity. */
public final class SetupActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setResult(RESULT_CANCELED);
        String action = getIntent().getAction();
        if (DevicePolicyManager.ACTION_GET_PROVISIONING_MODE.equals(action)) {
            int work = DevicePolicyManager.PROVISIONING_MODE_MANAGED_PROFILE;
            ArrayList<Integer> allowed = getIntent().getIntegerArrayListExtra(
                DevicePolicyManager.EXTRA_PROVISIONING_ALLOWED_PROVISIONING_MODES);
            if (allowed == null || allowed.contains(work)) {
                setResult(RESULT_OK, new Intent().putExtra(DevicePolicyManager.EXTRA_PROVISIONING_MODE, work));
            }
        } else if (DevicePolicyManager.ACTION_ADMIN_POLICY_COMPLIANCE.equals(action)
                && ProfileAdmin.ownsWork(this)) {
            ProfileAdmin.init(this);
            setResult(RESULT_OK);
        }
        finish();
    }
}
