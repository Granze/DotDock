package it.granze.duetto;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.os.Handler;
import android.os.Looper;
import android.util.AtomicFile;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** A single notification thumbnail per slot. Never load a remote URI or store a screen capture. */
final class DotAvatar {
    private static final int SIZE=216;
    private static final ExecutorService io=Executors.newSingleThreadExecutor();
    private static final Handler ui=new Handler(Looper.getMainLooper());

    private static AtomicFile file(Context c,int slot){
        return new AtomicFile(new File(c.getNoBackupFilesDir(),"dot-thumbnail-"+slot));
    }
    // Prior versions only wrote this file on a real call. Check its header once on upgrade.
    static boolean previousCall(Context c,int slot,long serial,String name){
        try(DataInputStream data=new DataInputStream(file(c,slot).openRead())){
            return Choice.sameAvatar(serial,name,data.readLong(),data.readUTF());
        }catch(IOException | RuntimeException ignored){return false;}
    }
    static void forget(Context c,int slot){
        Context app=c.getApplicationContext();
        io.execute(()->file(app,slot).delete());
    }
    private static Bitmap read(Context app,int slot,long serial,String name){
        try(DataInputStream data=new DataInputStream(file(app,slot).openRead())){
            if(!Choice.sameAvatar(serial,name,data.readLong(),data.readUTF()))return null;
            return BitmapFactory.decodeStream(data);
        }catch(IOException | RuntimeException ignored){return null;}
    }
    static CallAvatar<Bitmap> prepare(Profiles p,int slot,long serial){
        if(!p.identified(slot))return null;
        Context app=p.ctx.getApplicationContext();
        String name=p.alias(slot);
        CallAvatar<Bitmap> avatar=new CallAvatar<>(serial,name);
        // Same serial executor as remember(), so the previous file is read first.
        io.execute(()->avatar.preload(read(app,slot,serial,name)));
        return avatar;
    }
    static void remember(Profiles p,CallMonitor.Call call){
        int slot=CallMonitor.slot(p,call);
        String name=Choice.dotName(call.name);
        if(slot<0 || name==null || call.picture==null)return;
        Context app=p.ctx.getApplicationContext();
        long serial=call.serial;
        Icon icon=call.picture;
        io.execute(()->{
            AtomicFile cache=file(app,slot);
            FileOutputStream stream=null;
            try {
                Drawable photo=icon.loadDrawable(app);
                if(photo==null)return;
                if(photo instanceof BitmapDrawable){
                    Bitmap source=((BitmapDrawable)photo).getBitmap();
                    if(source.getConfig()==Bitmap.Config.HARDWARE)
                        photo=new BitmapDrawable(app.getResources(),source.copy(Bitmap.Config.ARGB_8888,false));
                }
                Bitmap small=Bitmap.createBitmap(SIZE,SIZE,Bitmap.Config.ARGB_8888);
                int w=Math.max(1,photo.getIntrinsicWidth()),h=Math.max(1,photo.getIntrinsicHeight());
                float k=(float)SIZE/Math.min(w,h);
                int x=(SIZE-Math.round(w*k))/2,y=(SIZE-Math.round(h*k))/2;
                photo.setBounds(x,y,SIZE-x,SIZE-y);
                photo.draw(new Canvas(small));
                CallAvatar<Bitmap> avatar=call.avatar;
                if(avatar!=null && avatar.saved()!=null){
                    if(!avatar.accept(small,Bitmap::sameAs))return;
                    ui.post(()->{
                        CallMonitor.Call current=CallMonitor.active(new Profiles(app));
                        if(current!=null && current.avatar==avatar)CallMonitor.changed();
                    });
                }
                stream=cache.startWrite();
                DataOutputStream out=new DataOutputStream(stream);
                out.writeLong(serial);
                out.writeUTF(name);
                if(!small.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException();
                out.flush();
                cache.finishWrite(stream);
            } catch(IOException | RuntimeException e){
                if(stream!=null)cache.failWrite(stream);
            }
        });
    }
    static void load(FrameLayout badge,Profiles p,int slot,Profiles.Target target){
        if(target.status!=Choice.Status.READY || !p.identified(slot))return;
        Context app=badge.getContext().getApplicationContext();
        String name=p.alias(slot);
        io.execute(()->{
            Bitmap image=read(app,slot,target.serial,name);
            if(image==null)return;
            ui.post(()->{
                if(!p.identified(slot) || !name.equals(p.alias(slot)))return;
                ImageView avatar=new ImageView(badge.getContext());
                avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
                avatar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                avatar.setImageBitmap(image);
                badge.removeAllViews();
                badge.addView(avatar,-1,-1);
            });
        });
    }
}
