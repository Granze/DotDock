package it.granze.duetto;

import android.app.Notification;
import android.app.Person;
import android.graphics.Bitmap;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.SystemClock;
import android.os.UserManager;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import java.util.LinkedHashMap;
import java.util.Map;

/** Opt-in. Android dispatches notification callbacks on the main thread.
 * The profile retains only the validated name and a small avatar. */
public final class CallMonitor extends NotificationListenerService {
    static boolean ready(android.content.Context c) {
        return Build.VERSION.SDK_INT>=31 && connected && c.getSystemService(android.app.NotificationManager.class)
                .isNotificationListenerAccessGranted(new android.content.ComponentName(c,CallMonitor.class));
    }
    private static boolean connected;
    static boolean busy(){return !calls.isEmpty();}
    static final class Call {
        final long serial,started;
        final CharSequence name;
        final Icon picture;
        CallAvatar<Bitmap> avatar;
        Call(long user,long when,Person caller) {
            serial=user;started=when;
            name=caller==null?null:caller.getName();
            Icon icon=caller==null?null:caller.getIcon();
            picture=icon!=null && (icon.getType()==Icon.TYPE_BITMAP || icon.getType()==Icon.TYPE_ADAPTIVE_BITMAP)?icon:null;
        }
    }
    private static final Map<String,Call> calls=new LinkedHashMap<>();
    private static Runnable observer;
    static void watch(Runnable listener){observer=listener;}
    static void unwatch(Runnable listener){if(observer==listener)observer=null;}
    static void changed(){if(observer!=null)observer.run();}
    static int slot(Profiles p,Call c){
        UserManager mgr=p.ctx.getSystemService(UserManager.class);
        long mine=mgr.getSerialNumberForUser(android.os.Process.myUserHandle());
        if(c.serial<0)return -1;
        if(c.serial==mine)return 0;
        return p.multiple() && p.prefs.getLong(Profiles.BINDING,-1)==c.serial?1:-1;
    }
    static Call active(Profiles p) {
        if(p.locked()) return null;
        Call found=null;
        for(Call c:calls.values())if(slot(p,c)>=0) {
            if(found!=null)return null;
            found=c;
        }
        return found;
    }
    private void update(StatusBarNotification sbn) {
        if (sbn==null || !Profiles.CHAT.equals(sbn.getPackageName()))return;
        Call old=calls.remove(sbn.getKey());
        if(Build.VERSION.SDK_INT<31)return;
        Notification n=sbn.getNotification();
        try {
            // The public API 34 constants are inlined. Older Android releases
            // only qualify when they supply the same explicit ongoing value.
            if(n!=null && n.extras!=null && Notification.CallStyle.class.getName().equals(n.extras.getString(Notification.EXTRA_TEMPLATE))
                    && n.extras.getInt(Notification.EXTRA_CALL_TYPE,-1)==Notification.CallStyle.CALL_TYPE_ONGOING) {
                long serial=getSystemService(UserManager.class).getSerialNumberForUser(sbn.getUser());
                long now=SystemClock.elapsedRealtime();
                long ms=System.currentTimeMillis()-sbn.getPostTime();
                long start=old==null?now-Math.max(0,Math.min(ms,now)):old.started;
                Person person=n.extras.getParcelable(Notification.EXTRA_CALL_PERSON);
                if(serial>=0){
                    Call call=new Call(serial,start,person);
                    calls.put(sbn.getKey(),call);
                    Profiles p=new Profiles(this);
                    if(active(p)==call){
                        int slot=slot(p,call);
                        p.confirmSetup(slot,serial);
                        CallAvatar<Bitmap> saved=old==null?DotAccess.takeAvatar(serial):old.avatar;
                        if(saved!=null && p.identified(slot) && saved.matches(serial,p.alias(slot)) &&
                                saved.matches(serial,Choice.callerName(p.alias(slot),call.name)))
                            call.avatar=saved;
                        if(p.remember(serial,call.name))DotAvatar.remember(p,call);
                    }
                }
            }
        } catch(RuntimeException ignored) { /* An incomplete notification never indicates a call. */ }
        if(old!=null || calls.containsKey(sbn.getKey()))changed();
    }
    @Override public void onListenerConnected() {
        connected=true;
        calls.clear();
        try {
            StatusBarNotification[] all=getActiveNotifications();
            if(all!=null)for(StatusBarNotification s:all)update(s);
        } catch(RuntimeException ignored){calls.clear();}
        changed();
    }
    @Override public void onNotificationPosted(StatusBarNotification s){update(s);}
    @Override public void onNotificationRemoved(StatusBarNotification s) {
        if(s!=null && Profiles.CHAT.equals(s.getPackageName()) && calls.remove(s.getKey())!=null)changed();
    }
    @Override public void onListenerDisconnected(){connected=false;calls.clear();changed();}
    @Override public void onDestroy(){connected=false;calls.clear();changed();super.onDestroy();}
}
