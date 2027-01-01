package it.granze.duetto;

import android.content.Context;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import java.io.IOException;

/** Lifetime is bounded by the visible clock, training or a single test. */
final class WakeListener {
    interface Events {
        void progress(String prompt);
        void failed(String problem);
        void trained(WakeWord.Model model);
        void detected(int slot);
    }
    interface ProbeEvents {
        void progress(String prompt);
        void failed(String problem);
        void tested(int hits,int attempts,WakeWord.Verdict problem,String report);
    }
    private interface Reader {
        Runnable run(Context ctx,AudioRecord mic,WakeWord.Model[] models);
    }
    private final Handler ui=new Handler(Looper.getMainLooper());
    private volatile boolean closed;
    private static String key(int slot){return "wakeFeaturesV1."+slot;}
    private static WakeWord.Enrollment enrollment(Profiles p,int slot){
        boolean bound=slot==0 || Choice.setupComplete(p.prefs.getLong(Profiles.BINDING,-1),
                p.prefs.getLong("wakeSerial",-2));
        return WakeWord.Enrollment.of(bound,p.prefs.contains(key(slot)),p.prefs.getBoolean("phrase"+slot,false));
    }
    // The beta.7 phrase flag also distinguishes older, unmarked templates.
    static boolean has(Profiles p,int slot){
        return enrollment(p,slot)==WakeWord.Enrollment.PHRASE;
    }
    static boolean legacy(Profiles p,int slot){
        return enrollment(p,slot)==WakeWord.Enrollment.LEGACY;
    }
    static boolean needsReminder(Profiles p,int slot){
        return legacy(p,slot) && p.prefs.getBoolean("listen"+slot,false);
    }
    static boolean enabled(Profiles p,int slot){
        return has(p,slot) && p.prefs.getBoolean("listen"+slot,false);
    }
    static void enable(Profiles p,int slot,boolean on){
        p.prefs.edit().putBoolean("listen"+slot,on && has(p,slot)).apply();
    }
    static void forget(Profiles p,int slot){
        p.prefs.edit().remove(key(slot)).remove("phrase"+slot).remove("listen"+slot).apply();
    }
    static void save(Profiles p,int slot,WakeWord.Model model) throws IOException {
        String value=Base64.encodeToString(model.encode(),Base64.NO_WRAP);
        android.content.SharedPreferences.Editor prefs=p.prefs.edit();
        if(slot==1)prefs.putLong("wakeSerial",p.prefs.getLong(Profiles.BINDING,-1));
        prefs.putString(key(slot),value).putBoolean("phrase"+slot,true).putBoolean("listen"+slot,true).apply();
    }
    private static WakeWord.Model read(Profiles p,int slot)throws IOException{
        if(!has(p,slot))throw new IOException();
        return WakeWord.Model.decode(Base64.decode(p.prefs.getString(key(slot),""),Base64.NO_WRAP));
    }
    void close(){closed=true;ui.removeCallbacksAndMessages(null);}
    private void post(Runnable action){ui.post(()->{if(!closed)action.run();});}
    static String phrase(Profiles p,int slot){
        return p.identified(slot)?p.ctx.getString(R.string.wake_phrase,p.alias(slot))
                :p.ctx.getString(R.string.generic_phrase);
    }
    void start(Profiles p,int train,Events events){
        String prompt=train<0?null:phrase(p,train);
        startInput(p,train,-1,(ctx,mic,models)->process(ctx,mic,train,prompt,models,events),
                ()->events.failed(p.ctx.getString(R.string.listen_failed)));
    }
    void test(Profiles p,int slot,ProbeEvents events){
        if(slot<0 || slot>=p.count() || !has(p,slot))throw new IllegalArgumentException();
        String prompt=phrase(p,slot);
        startInput(p,-1,slot,(ctx,mic,models)->probe(ctx,mic,slot,prompt,models,events),
                ()->events.failed(p.ctx.getString(R.string.listen_failed)));
    }
    private void startInput(Profiles p,int train,int target,Reader reader,Runnable failed){
        Context ctx=p.ctx.getApplicationContext();
        new Thread(()->{
            AudioRecord mic=null;
            Runnable done=null;
            try {
                WakeWord.Model[] models=new WakeWord.Model[p.count()];
                for(int i=0;i<models.length;i++){
                    if(i!=train && (train<0?(i==target || enabled(p,i)):has(p,i)))models[i]=read(p,i);
                }
                int format=AudioFormat.ENCODING_PCM_16BIT,mono=AudioFormat.CHANNEL_IN_MONO;
                int min=AudioRecord.getMinBufferSize(WakeWord.RATE,mono,format);
                if(min<=0)throw new IllegalStateException();
                mic=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,
                        WakeWord.RATE,mono,format,Math.max(min*2,WakeWord.RATE));
                if(closed)return;
                mic.startRecording();
                if(mic.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING)throw new IllegalStateException();
                done=reader.run(ctx,mic,models);
            } catch(IOException | RuntimeException e){
                done=failed;
            } finally {
                if(mic!=null){
                    try{mic.stop();}catch(RuntimeException ignored){}
                    mic.release();
                }
            }
            // Release the mic before launching ChatGPT or displaying a result.
            if(done!=null && !closed)post(done);
        },"DotDockVoice").start();
    }
    private boolean readFrame(AudioRecord mic,short[] frame){
        int offset=0;
        while(offset<frame.length && !closed){
            int got=mic.read(frame,offset,frame.length-offset);
            if(got<=0)throw new IllegalStateException();
            offset+=got;
        }
        return !closed;
    }
    // This path has no callback capable of dialing or saving a template.
    private Runnable probe(Context ctx,AudioRecord mic,int target,String phrase,WakeWord.Model[] models,ProbeEvents events){
        WakeWord.Probe test=new WakeWord.Probe();
        short[] frame=new short[WakeWord.BLOCK];
        while(readFrame(mic,frame)){
            boolean ready=test.ready();
            WakeWord.Verdict result=test.feed(frame,models,target);
            if(test.finished()){
                int hits=test.hits,count=test.attempts;
                WakeWord.Verdict problem=test.problem;
                String report=test.report();
                return ()->events.tested(hits,count,problem,report);
            }
            if((!ready && test.ready()) || result!=null){
                String prompt=ctx.getString(R.string.probe_speak,test.attempts+1,WakeWord.Probe.COUNT,phrase);
                post(()->events.progress(prompt));
            }
        }
        return null;
    }
    private Runnable process(Context ctx,AudioRecord mic,int train,String prompt,WakeWord.Model[] models,Events events) {
        WakeWord.Gate gate=new WakeWord.Gate();
        byte[][][] examples=new byte[WakeWord.EXAMPLES][][];
        int n=0,idle=0;boolean ready=false;
        short[] frame=new short[WakeWord.BLOCK];
        while(readFrame(mic,frame)){
            byte[][] word=gate.feed(frame);
            if(!ready && gate.ready()){
                ready=true;
                if(train>=0)post(()->events.progress(ctx.getString(R.string.repeat_phrase,1,WakeWord.EXAMPLES,prompt)));
            }
            if(train>=0 && ++idle>1000)return ()->events.failed(ctx.getString(R.string.train_expired));
            if(word==null)continue;
            if(train<0){
                int slot=WakeWord.match(word,models);
                if(slot>=0)return ()->events.detected(slot);
                continue;
            }
            if(word.length<WakeWord.Model.PHRASE_MIN){
                post(()->events.progress(ctx.getString(R.string.incomplete_phrase,prompt)));continue;
            }
            if(n>0 && WakeWord.distance(examples[0],word)>.34){
                post(()->events.progress(ctx.getString(R.string.different_sound,prompt)));continue;
            }
            examples[n++]=word;idle=0;
            if(n==WakeWord.EXAMPLES){
                WakeWord.Model result=new WakeWord.Model(examples);
                for(byte[][] example:examples){
                    if(!result.wholePhrase(example))return ()->events.failed(ctx.getString(R.string.inconsistent_phrase));
                }
                for(WakeWord.Model other:models)if(other!=null){
                    int conflicts=0;
                    for(byte[][] sample:examples)if(other.score(sample)<other.limit+.04)conflicts++;
                    if(conflicts>=2)return ()->events.failed(ctx.getString(R.string.conflict));
                }
                return ()->events.trained(result);
            }
            String next=ctx.getString(R.string.repeat_phrase,n+1,WakeWord.EXAMPLES,prompt);
            post(()->events.progress(next));
        }
        return null;
    }
}
