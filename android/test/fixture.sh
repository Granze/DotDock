set -eu
mkdir -p /tmp/fixture
cd /tmp/fixture
export PATH="$BT:$PATH"
cat > AndroidManifest.xml <<'XML'
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="it.granze.prova">
<uses-sdk android:minSdkVersion="29" android:targetSdkVersion="35"/>
<uses-permission android:name="android.permission.USE_FULL_SCREEN_INTENT"/>
<application android:allowBackup="false" android:label="Sessione di prova">
<activity android:name=".Prova" android:exported="true">
<intent-filter><action android:name="android.intent.action.MAIN"/><category android:name="android.intent.category.LAUNCHER"/></intent-filter>
</activity></application></manifest>
XML
cat > Prova.java <<'JAVA'
package it.granze.prova;
import android.app.*;
import android.os.Bundle;
import android.os.UserManager;
import android.widget.TextView;
public class Prova extends Activity {
 public void onCreate(Bundle b) {
    super.onCreate(b);
    long id=getSystemService(UserManager.class).getSerialNumberForUser(android.os.Process.myUserHandle());
    android.content.SharedPreferences prefs=getSharedPreferences("markers",0);
    long stored=prefs.getLong("id",id);
    prefs.edit().putLong("id",stored).apply();
    String s="profilo "+id+" / dati "+stored;
    android.util.Log.i("DotDockTest",s);
    String mode=getIntent().getStringExtra("mode");
    if(mode!=null && android.os.Build.VERSION.SDK_INT>=31) {
        NotificationManager m=getSystemService(NotificationManager.class);
        m.createNotificationChannel(new NotificationChannel("test","DotDock test",NotificationManager.IMPORTANCE_LOW));
        if(mode.equals("stop"))m.cancel(73);
        else {
            Notification.Builder nb=new Notification.Builder(this,"test")
                .setSmallIcon(android.R.drawable.sym_call_outgoing).setContentTitle("Test").setOngoing(true);
            if(!mode.equals("message")){
                android.graphics.Bitmap image=android.graphics.Bitmap.createBitmap(320,320,android.graphics.Bitmap.Config.ARGB_8888);
                android.graphics.Canvas c=new android.graphics.Canvas(image);
                c.drawColor(0xffbeb4ff);
                android.graphics.Paint ink=new android.graphics.Paint(1);
                ink.setColor(0xff3c3275);c.drawRoundRect(52,82,268,236,64,64,ink);
                ink.setColor(0xffffcc9f);c.drawCircle(117,152,14,ink);c.drawCircle(203,152,14,ink);
                ink.setStyle(android.graphics.Paint.Style.STROKE);ink.setStrokeWidth(9);ink.setStrokeCap(android.graphics.Paint.Cap.ROUND);
                c.drawArc(126,163,194,204,25,130,false,ink);
                Person person=new Person.Builder().setName("Nora").setIcon(android.graphics.drawable.Icon.createWithBitmap(image)).build();
                android.content.Intent end=new android.content.Intent(this,Prova.class).putExtra("mode","stop");
                PendingIntent stop=PendingIntent.getActivity(this,0,end,PendingIntent.FLAG_IMMUTABLE);
                nb.setFullScreenIntent(stop,false);
                if(mode.equals("incoming")) nb.setStyle(Notification.CallStyle.forIncomingCall(person,stop,stop));
                else nb.setStyle(Notification.CallStyle.forOngoingCall(person,stop));
            }
            Notification notice=nb.build();
            android.util.Log.i("DotDockTest",notice.extras.getString(Notification.EXTRA_TEMPLATE)+" call="+notice.extras.getInt(Notification.EXTRA_CALL_TYPE,-1));
            m.notify(73,notice);
        }
        finish();
    }
    TextView t=new TextView(this); t.setText(s);t.setTextSize(27);setContentView(t);
 }
}
JAVA
aapt2 link -I "$PLATFORM" --manifest AndroidManifest.xml -o base.apk
javac -source 8 -target 8 -bootclasspath "$PLATFORM" Prova.java
d8 --min-api 29 --lib "$PLATFORM" Prova.class
jar uf0 base.apk classes.dex
apksigner sign --ks "$SIGN"/duetto.p12 --ks-pass file:"$SIGN"/password --out "$OUT"/fixture.apk base.apk
