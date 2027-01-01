package it.granze.duetto;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

abstract class QuickOpen extends Activity {
    abstract int slot();
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Profiles p = new Profiles(this);
        if(!p.isWork() && !p.locked()) {
            if (!p.launch(slot())) {
                Toast.makeText(this, getString(R.string.shortcut_blocked), Toast.LENGTH_SHORT).show();
                startActivity(new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));
            }
        }
        finish();
    }
}
