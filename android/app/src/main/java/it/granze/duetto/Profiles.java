package it.granze.duetto;

import android.app.KeyguardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.LauncherActivityInfo;
import android.content.pm.LauncherApps;
import android.os.Process;
import android.os.UserHandle;
import android.os.UserManager;
import java.util.ArrayList;
import java.util.List;
import static it.granze.duetto.Choice.Status;

final class Profiles {
    static final String CHAT = "com.openai.chatgpt";
    static final String BINDING = "work_serial";
    final Context ctx;
    final SharedPreferences prefs;
    private final LauncherApps apps;
    private final UserManager users;
    Profiles(Context c) {
        ctx = c;
        prefs = c.getSharedPreferences("duetto",Context.MODE_PRIVATE);
        apps = c.getSystemService(LauncherApps.class);
        users = c.getSystemService(UserManager.class);
    }
    boolean isWork() { return users.isManagedProfile(); }
    private static final String MULTIPLE = "multiple";
    int count() {
        Boolean override = prefs.contains(MULTIPLE) ? prefs.getBoolean(MULTIPLE,false) : null;
        return Choice.count(prefs.contains(BINDING), override);
    }
    boolean multiple() { return count()==2; }
    void useMultiple(boolean enabled) {
        SharedPreferences.Editor change = prefs.edit().putBoolean(MULTIPLE,enabled);
        change.apply();
    }
    private long serialFor(int slot){
        return slot==0 ? users.getSerialNumberForUser(Process.myUserHandle()) : prefs.getLong(BINDING,-1);
    }
    boolean identified(int slot){
        long serial=serialFor(slot);
        return serial>=0 && prefs.getLong("identitySerial"+slot,-1)==serial
                && Choice.dotName(prefs.getString("dotName"+slot,null))!=null;
    }
    String alias(int slot) {
        return identified(slot)?prefs.getString("dotName"+slot,""):(slot==0?ctx.getString(R.string.personal):ctx.getString(R.string.work));
    }
    // This records a completed walkthrough, not another app’s Android permission state.
    private String setupKey(int slot){return "callSetupSerial"+slot;}
    boolean setupComplete(int slot){
        long serial=serialFor(slot);
        if(serial<0 || !Choice.enabled(slot,count()))return false;
        String key=setupKey(slot);
        if(!prefs.contains(key)){
            boolean migrated=identified(slot) && DotAvatar.previousCall(ctx,slot,serial,alias(slot));
            prefs.edit().putLong(key,migrated?serial:-1).apply();
        }
        return Choice.setupComplete(serial,prefs.getLong(key,-1));
    }
    void confirmSetup(int slot,long serial){
        if(!isWork() && Choice.enabled(slot,count()) && Choice.setupComplete(serialFor(slot),serial)
                && prefs.getLong(setupKey(slot),-1)!=serial)
            prefs.edit().putLong(setupKey(slot),serial).apply();
    }
    void clearSetup(int slot){prefs.edit().remove(setupKey(slot)).apply();}
    boolean remember(long serial,CharSequence value){
        String name=Choice.dotName(value);
        if(serial<0 || name==null || isWork() || locked())return false;
        int slot=serialFor(0)==serial?0:1;
        if(!Choice.enabled(slot,count()) || serialFor(slot)!=serial)return false;
        if(!identified(slot) || !alias(slot).equals(name)){
            DotAvatar.forget(ctx,slot);
            prefs.edit().putString("dotName"+slot,name).putLong("identitySerial"+slot,serial).apply();
        }
        return true;
    }
    static boolean openLocal(Context c){
        try {
            c.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse("https://chatgpt.com/dots")).setPackage(CHAT)
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK|android.content.Intent.FLAG_ACTIVITY_NO_ANIMATION));
            return true;
        }catch(RuntimeException e){return false;}
    }
    boolean openDot(Target t, int slot) {
        if(t.status!=Status.READY || t.user==null || locked() || isWork())return false;
        if(slot==0)return Process.myUserHandle().equals(t.user) && openLocal(ctx);
        if(slot!=1 || !multiple() || Process.myUserHandle().equals(t.user)
            || t.serial!=prefs.getLong(BINDING,-1))return false;
        try {
            ComponentName relay=new ComponentName(ctx,WorkDots.class);
            if(!apps.isActivityEnabled(relay,t.user))return false;
            apps.startMainActivity(relay,t.user,null,null);
            return true;
        }catch(RuntimeException e){return false;}
    }
    boolean locked() { return ctx.getSystemService(KeyguardManager.class).isDeviceLocked(); }
    static final class Target {
        final Status status;
        final UserHandle user;
        final long serial;
        final ComponentName component;
        Target(Status s, UserHandle u, long id, ComponentName c) {
            status=s; user=u; serial=id; component=c;
        }
        Target(Status s) { this(s,null,-1,null); }
    }

    // Only the Android profile serial is persisted. Re-creating a work profile must
    // never transfer an old shortcut to it without explicit confirmation.
    Target resolve(int slot) {
        try {
            if (!Choice.enabled(slot,count()) || isWork()) return new Target(Status.UNAVAILABLE);
            UserHandle user = Process.myUserHandle();
            if (slot==1) {
                List<UserHandle> others = new ArrayList<>();
                for (UserHandle x: apps.getProfiles()) if (!x.equals(user)) others.add(x);
                long serial = others.size()==1 ? users.getSerialNumberForUser(others.get(0)) : -1;
                Status binding = Choice.binding(serial,prefs.getLong(BINDING,-1),others.size());
                if (others.size()!=1) return new Target(binding);
                user = others.get(0);
                if (binding!=Status.READY) return new Target(binding,user,serial,null);
                if (users.isQuietModeEnabled(user)) return new Target(Status.PAUSED,user,serial,null);
            }
            long serial = users.getSerialNumberForUser(user);
            if (!users.isUserUnlocked(user) || locked()) return new Target(Status.LOCKED,user,serial,null);
            Target found = find(CHAT,user,serial);
            if(found.status==Status.READY && !apps.isActivityEnabled(found.component,user))
                return new Target(Status.UNAVAILABLE);
            return found;
        } catch (RuntimeException e) { return new Target(Status.UNAVAILABLE); }
    }
    private Target find(String pkg, UserHandle user, long serial) {
        List<LauncherActivityInfo> list = apps.getActivityList(pkg,user);
        if(list!=null) for (LauncherActivityInfo a: list) {
            ComponentName cn = a.getComponentName();
            if(user.equals(a.getUser()) && pkg.equals(cn.getPackageName())
               && !cn.getClassName().equals(WorkDots.class.getName())
               && !cn.getClassName().contains("app.AppDetailsActivity"))
                return new Target(Status.READY,user,serial,cn);
        }
        return new Target(Status.MISSING,user,serial,null);
    }
    boolean launch(int slot) {
        Target t=resolve(slot);
        if (t.status!=Status.READY || t.user==null || t.component==null
            || !CHAT.equals(t.component.getPackageName()) || locked()) return false;
        if ((slot==0)!=Process.myUserHandle().equals(t.user)) return false;
        try {
            if (slot==1 && t.serial!=prefs.getLong(BINDING,-1)) return false;
            apps.startMainActivity(t.component,t.user,null,null);
            return true;
        } catch (RuntimeException e) { return false; }
    }
    boolean setupInWork() {
        try {
            Target t = resolve(1);
            if (t.status!=Status.MISSING || t.user==null) return false;
            // Prefer DotDock in the managed profile to reach the exact local store listing.
            Target store = find(ctx.getPackageName(), t.user,t.serial);
            if(store.status!=Status.READY) store=find("com.android.vending",t.user,t.serial);
            if (store.status!=Status.READY) return false;
            apps.startMainActivity(store.component,store.user,null,null);
            return true;
        } catch (RuntimeException e) { return false; }
    }
}
