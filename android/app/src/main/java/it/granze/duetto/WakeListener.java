package it.granze.duetto;

import android.content.Context;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import java.io.IOException;

/** Lifetime is bounded by the visible clock, or an explicit training dialog. */
final class WakeListener {
    interface Events {
        void progress(String prompt);
        void trained(WakeWord.Model model);
        void detected(int slot);
        void failed(String problem);
    }
    private final Handler ui=new Handler(Looper.getMainLooper());
    private volatile boolean closed;
    private static String key(int slot){return "wakeFeaturesV1."+slot;}
    static boolean has(Profiles p,int slot){
        return p.prefs.contains(key(slot)) && (slot==0 ||
                p.prefs.getLong("wakeSerial",-2)==p.prefs.getLong(Profiles.BINDING,-1));
    }
    static boolean enabled(Profiles p,int slot){
        return has(p,slot) && p.prefs.getBoolean("listen"+slot,false);
    }
    static void enable(Profiles p,int slot,boolean on){
        p.prefs.edit().putBoolean("listen"+slot,on).apply();
    }
    static void forget(Profiles p,int slot){
        p.prefs.edit().remove(key(slot)).remove("listen"+slot).apply();
    }
    static void save(Profiles p,int slot,WakeWord.Model model) throws IOException {
        String value=Base64.encodeToString(model.encode(),Base64.NO_WRAP);
        android.content.SharedPreferences.Editor prefs=p.prefs.edit();
        if(slot==1)prefs.putLong("wakeSerial",p.prefs.getLong(Profiles.BINDING,-1));
        prefs.putString(key(slot),value).putBoolean("listen"+slot,true).apply();
    }
    private static WakeWord.Model read(Profiles p,int slot)throws IOException{
        return WakeWord.Model.decode(Base64.decode(p.prefs.getString(key(slot),""),Base64.NO_WRAP));
    }
    void close(){closed=true;ui.removeCallbacksAndMessages(null);}
    private void post(Runnable action){ui.post(()->{if(!closed)action.run();});}
    void start(Profiles p,int train,Events events){
        Context ctx=p.ctx.getApplicationContext();
        new Thread(()->{
            AudioRecord mic=null;
            Runnable done=null;
            try {
                WakeWord.Model[] models=new WakeWord.Model[p.count()];
                for(int i=0;i<models.length;i++){
                    if(i!=train && (train<0?enabled(p,i):has(p,i)))models[i]=read(p,i);
                }
                int format=AudioFormat.ENCODING_PCM_16BIT,mono=AudioFormat.CHANNEL_IN_MONO;
                int min=AudioRecord.getMinBufferSize(WakeWord.RATE,mono,format);
                if(min<=0)throw new IllegalStateException();
                mic=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,
                        WakeWord.RATE,mono,format,Math.max(min*2,WakeWord.RATE));
                if(closed)return;
                mic.startRecording();
                if(mic.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING)throw new IllegalStateException();
                done=process(ctx,mic,train,models,events);
            } catch(IOException | RuntimeException e){
                done=()->events.failed(ctx.getString(R.string.listen_failed));
            } finally {
                if(mic!=null){
                    try{mic.stop();}catch(RuntimeException ignored){}
                    mic.release();
                }
            }
            // The mic is released before Android launches ChatGPT.
            if(done!=null && !closed)post(done);
        },"DotDockVoice").start();
    }
    private Runnable process(Context ctx,AudioRecord mic,int train,WakeWord.Model[] models,Events events) {
        WakeWord.Gate gate=new WakeWord.Gate();
        byte[][][] examples=new byte[WakeWord.EXAMPLES][][];
        int n=0,idle=0;boolean ready=false;
        short[] frame=new short[WakeWord.BLOCK];
        while(!closed){
            int offset=0;
            while(offset<frame.length && !closed){
                int got=mic.read(frame,offset,frame.length-offset);
                if(got<=0)throw new IllegalStateException();
                offset+=got;
            }
            if(closed)break;
            byte[][] word=gate.feed(frame);
            if(!ready && gate.ready()){
                ready=true;
                post(()->events.progress(ctx.getString(R.string.first_sample)));
            }
            if(train>=0 && ++idle>1000)return ()->events.failed(ctx.getString(R.string.train_expired));
            if(word==null)continue;
            if(train<0){
                int slot=WakeWord.match(word,models);
                if(slot>=0)return ()->events.detected(slot);
                continue;
            }
            if(word.length<15){
                post(()->events.progress(ctx.getString(R.string.short_phrase)));continue;
            }
            if(n>0 && WakeWord.distance(examples[0],word)>.34){
                post(()->events.progress(ctx.getString(R.string.different_sound)));continue;
            }
            examples[n++]=word;idle=0;
            if(n==WakeWord.EXAMPLES){
                WakeWord.Model result=new WakeWord.Model(examples);
                for(WakeWord.Model other:models)if(other!=null){
                    int conflicts=0;
                    for(byte[][] sample:examples)if(other.score(sample)<other.limit+.04)conflicts++;
                    if(conflicts>=2)return ()->events.failed(ctx.getString(R.string.conflict));
                }
                return ()->events.trained(result);
            }
            String prompt=ctx.getString(R.string.repeat_sample,n+1);
            post(()->events.progress(prompt));
        }
        return null;
    }
}
