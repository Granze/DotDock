package it.granze.duetto;
import java.io.IOException;
import java.util.Arrays;

public final class ClockVoiceTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    static String phrase(int h,int m){return String.join(" ",ClockLayout.fuzzy(h,m));}
    static byte[][] sample(double frequency){
        short[] pcm=new short[16000];
        for(int i=0;i<pcm.length;i++)pcm[i]=(short)(9000*Math.sin(i*2*Math.PI*frequency/16000));
        return WakeWord.extract(pcm,pcm.length);
    }
    static void probeChecks(WakeWord.Model[] models,byte[][] a,byte[][] b){
        WakeWord.Model first=models[0];
        check(WakeWord.assess(a,models,0)==WakeWord.Verdict.MATCH);
        check(WakeWord.assess(b,models,0)==WakeWord.Verdict.OTHER);
        check(WakeWord.assess(b,models,1)==WakeWord.Verdict.MATCH);
        check(WakeWord.assess(a,new WakeWord.Model[]{first,first},0)==WakeWord.Verdict.AMBIGUOUS);
        check(WakeWord.assess(b,new WakeWord.Model[]{first,null},0)==WakeWord.Verdict.DIFFERENT);
        check(WakeWord.assess(Arrays.copyOf(a,35),models,0)==WakeWord.Verdict.DURATION);
        check(WakeWord.assess(new byte[0][],models,0)==WakeWord.Verdict.SHORT);
        short[] silence=new short[WakeWord.BLOCK], sound=new short[WakeWord.BLOCK];
        WakeWord.Probe probe=new WakeWord.Probe();
        for(int i=0;i<519;i++)check(probe.feed(silence,models,0)==null);
        check(probe.feed(silence,models,0)==WakeWord.Verdict.NO_SIGNAL);
        probe=new WakeWord.Probe();
        WakeWord.Gate clock=new WakeWord.Gate();
        for(int i=0;i<20;i++){
            check(!probe.ready() && probe.feed(silence,models,1)==null);
            clock.feed(silence);
        }
        check(probe.ready());
        WakeWord.Verdict decision=null;
        byte[][] heard=null;
        for(int i=0;i<66;i++){
            for(int j=0;j<sound.length;j++)
                sound[j]=(short)(9000*Math.sin((i*sound.length+j)*2*Math.PI*1420/16000));
            short[] frame=i<50?sound:silence;
            decision=probe.feed(frame,models,1);
            heard=clock.feed(frame);
            if(i<65)check(decision==null && heard==null);
        }
        check(decision==WakeWord.Verdict.MATCH && WakeWord.match(heard,models)==1);
        for(int pass=0;pass<2;pass++){
            for(int i=0;i<24;i++)check(probe.feed(silence,models,1)==null);
            for(int i=0;i<66;i++){
                double f=pass==0?460:1420;
                for(int j=0;j<sound.length;j++)
                    sound[j]=(short)(9000*Math.sin((i*sound.length+j)*2*Math.PI*f/16000));
                decision=probe.feed(i<50?sound:silence,models,1);
            }
            check(decision==(pass==0?WakeWord.Verdict.OTHER:WakeWord.Verdict.MATCH));
        }
        check(probe.finished() && probe.hits==2 && probe.attempts==3);
        check(probe.report().contains("#2=OTHER") && probe.report().contains("#3=MATCH"));
        probe=new WakeWord.Probe();
        for(int i=0;i<20;i++)probe.feed(silence,models,0);
        for(int i=0;i<130 && !probe.finished();i++)probe.feed(sound,models,0);
        check(probe.problem==WakeWord.Verdict.LONG && probe.attempts==1);
    }
    private static byte[][] command(int first,int last,int strength){
        byte[][] data=new byte[90][14];
        for(int i=0;i<90;i++){
            data[i][i<30?first:last]=(byte)strength;
            data[i][13]=(byte)Math.round(Math.sqrt(112*112-strength*strength));
        }
        return data;
    }
    private static byte[][] shortPhrase(int length,int first,int last){
        byte[][] data=new byte[length][14];
        for(int i=0;i<length;i++)data[i][i<length/3?first:last]=112;
        return data;
    }
    private static void shortPhraseChecks()throws Exception{
        // Observed frame counts with synthetic features. No user audio or templates.
        WakeWord.Model enrolled=new WakeWord.Model(new byte[][][]{
                shortPhrase(55,0,1),shortPhrase(52,0,1),shortPhrase(53,0,1)});
        WakeWord.Model model=WakeWord.Model.decode(enrolled.encode());
        WakeWord.Model other=new WakeWord.Model(new byte[][][]{
                shortPhrase(54,0,2),shortPhrase(53,0,2),shortPhrase(52,0,2)});
        WakeWord.Model[] models={model,other};
        for(int n:new int[]{45,46,48,49,50,53,56}){
            byte[][] faster=shortPhrase(n,0,1);
            check(WakeWord.match(faster,models)==0);
            check(WakeWord.assess(faster,models,0)==WakeWord.Verdict.MATCH);
            check(WakeWord.match(shortPhrase(n,0,2),models)==1);
            check(WakeWord.match(shortPhrase(n,1,1),models)==-1);
            check(WakeWord.match(shortPhrase(n,0,0),models)==-1);
            check(WakeWord.match(shortPhrase(n,3,1),models)==-1);
            check(WakeWord.match(shortPhrase(n,0,3),models)==-1);
            check(WakeWord.match(faster,new WakeWord.Model[]{model,model})==-1);
        }
        check(WakeWord.assess(shortPhrase(44,0,1),models,0)==WakeWord.Verdict.DURATION);
        check(WakeWord.Model.PHRASE_MIN==50);
        WakeWord.Model longer=new WakeWord.Model(new byte[][][]{
                shortPhrase(72,0,1),shortPhrase(73,0,1),shortPhrase(74,0,1)});
        check(!longer.wholePhrase(shortPhrase(52,0,1)));
        check(longer.wholePhrase(shortPhrase(53,0,1)));
        System.out.println("OK: shorter repetitions, duration floor, prefix, name and ambiguity checks");
    }
    private static short[] tone(int frame,int frequency,int amplitude){
        short[] chunk=new short[WakeWord.BLOCK];
        for(int i=0;i<chunk.length;i++)
            chunk[i]=(short)(amplitude*Math.sin((frame*chunk.length+i)*2*Math.PI*frequency/WakeWord.RATE));
        return chunk;
    }
    private static byte[][] withEnding(int strength){
        byte[][] data=shortPhrase(54,0,1);
        for(int i=36;i<data.length;i++){
            data[i][1]=(byte)strength;
            data[i][3]=(byte)Math.round(Math.sqrt(112*112-strength*strength));
        }
        return data;
    }
    private static void endingChecks(){
        byte[][] word=withEnding(112);
        WakeWord.Model model=new WakeWord.Model(new byte[][][]{
                withEnding(68),withEnding(68),withEnding(88)});
        check(!model.wholePhrase(word));
        check(model.accepts(word,.85*model.limit,.35));
        check(!model.accepts(word,.85*model.limit,.06));
        check(!model.accepts(word,.97*model.limit,.35));
        check(!model.accepts(shortPhrase(54,2,1),.85*model.limit,.35));
        check(WakeWord.match(word,new WakeWord.Model[]{model})==0);
        WakeWord.Model none=new WakeWord.Model(new byte[][][]{
                withEnding(68),withEnding(68),withEnding(68)});
        check(!none.accepts(word,.05,.35));
        WakeWord.Model far=new WakeWord.Model(new byte[][][]{
                withEnding(55),withEnding(55),withEnding(88)});
        check(!far.accepts(word,.05,.35));
        System.out.println("OK: a near ending requires two prefixes, one strict ending and a clear winner");
    }
    private static byte[][] afterBurst(int burst){
        WakeWord.Gate gate=new WakeWord.Gate();
        for(int i=0;i<60;i++)gate.feed(tone(i,100,14));
        for(int i=0;i<burst;i++)check(gate.feed(tone(i,240,600))==null);
        for(int i=0;i<9;i++)check(gate.feed(tone(i,100,14))==null);
        byte[][] heard=null;
        for(int i=0;i<46;i++){
            byte[][] speech=gate.feed(i<26?tone(i,i<9?530:1590,1350):tone(i,100,14));
            if(speech!=null){check(heard==null);heard=speech;}
        }
        check(heard!=null);
        return heard;
    }
    private static void ambientChecks(){
        byte[][] clean=afterBurst(0);
        check(Arrays.deepEquals(clean,afterBurst(3)));
        check(Arrays.deepEquals(clean,afterBurst(4)));
        check(afterBurst(5).length>clean.length);
        check(afterBurst(9).length>clean.length);
        WakeWord.Gate gate=new WakeWord.Gate();
        for(int i=0;i<80;i++)check(gate.feed(tone(i,100,15))==null);
        for(int i=0;i<600;i++){
            byte[][] result=gate.feed(tone(i,190,180));
            check(result==null || result.length==0);
        }
        check(!gate.speaking());
        byte[][] heard=null;
        for(int i=0;i<95;i++){
            byte[][] result=gate.feed(i<55?tone(i,1420,2200):tone(i,190,180));
            if(result!=null){check(heard==null);heard=result;}
        }
        check(heard!=null && heard.length>=50);
        // Long, varying input must never be split up into trigger candidates.
        gate=new WakeWord.Gate();
        for(int i=0;i<80;i++)gate.feed(tone(i,100,15));
        for(int i=0;i<600;i++)check(gate.feed(tone(i,200,i%3==0?1600:400))==null);
        check(gate.speaking() && gate.tooLong());
        System.out.println("OK: continuous noise recovery and rejection of overlong input");
    }
    private static void phraseChecks()throws Exception{
        byte[][] first=command(0,1,112),second=command(0,2,112);
        check(WakeWord.Enrollment.of(true,true,true)==WakeWord.Enrollment.PHRASE);
        check(WakeWord.Enrollment.of(true,true,false)==WakeWord.Enrollment.LEGACY);
        check(WakeWord.Enrollment.of(false,true,true)==WakeWord.Enrollment.MISSING);
        check(WakeWord.Enrollment.of(false,true,false)==WakeWord.Enrollment.MISSING);
        check(WakeWord.Enrollment.of(true,false,true)==WakeWord.Enrollment.MISSING);
        WakeWord.Model stored=new WakeWord.Model(new byte[][][]{first,first,first});
        WakeWord.Model phrase=WakeWord.Model.decode(stored.encode());
        WakeWord.Model other=new WakeWord.Model(new byte[][][]{second,second,second});
        WakeWord.Model[] models={phrase,other};
        check(Arrays.equals(stored.encode(),phrase.encode()));
        check(phrase.limit==.15);
        check(WakeWord.match(first,models)==0 && WakeWord.match(second,models)==1);
        byte[][] variant=command(0,1,97);
        check(WakeWord.match(variant,models)==0);
        check(WakeWord.match(variant,new WakeWord.Model[]{phrase,phrase})==-1);
        check(WakeWord.match(Arrays.copyOfRange(first,30,90),models)==-1);
        check(WakeWord.match(Arrays.copyOfRange(first,0,30),models)==-1);
        check(WakeWord.match(command(0,0,112),models)==-1);
        check(WakeWord.match(command(1,1,112),models)==-1);
        check(!phrase.wholePhrase(command(3,1,112)) && !phrase.wholePhrase(command(0,3,112)));
        check(WakeWord.match(command(0,3,112),models)==-1);
        check(WakeWord.assess(Arrays.copyOfRange(first,30,90),models,0)==WakeWord.Verdict.DURATION);
        System.out.println("OK: enrollment migration, phrase tolerance, partial phrases, shared prefix and ambiguity");
    }
    public static void main(String[] args)throws Exception{
        phraseChecks();
        shortPhraseChecks();
        endingChecks();
        ambientChecks();
        for(int elapsed:new int[]{0,86,460,599}){
            check(!ClockLayout.canReveal(elapsed,true,false));
            check(!ClockLayout.canReveal(elapsed,false,false));
        }
        check(ClockLayout.canReveal(600,true,false));
        check(!ClockLayout.canReveal(899,false,false));
        check(ClockLayout.canReveal(900,false,false));
        check(ClockLayout.canReveal(0,true,true));
        check(ClockLayout.canReveal(700,false,true));
        System.out.println("OK: call display handoff, early and missing entry callbacks, read-only lookup");
        check(ClockLayout.transitionDegrees(1,0,1080,2220)==90);
        check(ClockLayout.transitionDegrees(3,0,1080,2220)==-90);
        check(ClockLayout.transitionDegrees(1,1,2220,1080)==0);
        check(ClockLayout.transitionDegrees(-1,0,1080,2220)==0);
        for(int[] size:new int[][]{{2220,1080},{1080,2220}}){
            ClockLayout f=new ClockLayout(size[0],size[1],113,49,-144,2,false);
            ClockLayout only=new ClockLayout(size[0],size[1],113,49,-144,2,true);
            check(only.scale>f.scale && only.center(2)==0 && only.center(0)==-only.center(4));
            check((only.center(4)+56.5)*only.scale<size[0]*.48);
            check(f.center(2)==0 && f.center(1)==-f.center(3) && f.center(0)==-f.center(4));
            check((f.center(4)+56.5)*f.scale<size[0]*.45);
            check(146*f.scale<size[1]*.6);
            for(int t=0;t<1440;t++){
                String text=phrase(t/60,t%60);
                check(text.startsWith("It’s ") && !text.endsWith(" ") && !text.contains("null"));
                check(text.equals(phrase(((t+2)/5*5/60)%24,(t+2)/5*5%60)));
            }
        }
        check(phrase(9,59).equals("It’s ten o’clock"));
        check(phrase(12,31).equals("It’s half past twelve"));
        check(phrase(12,32).equals("It’s half past twelve"));
        check(phrase(12,33).equals("It’s twenty-five to one"));
        check(phrase(23,59).equals("It’s midnight"));
        check(phrase(12,0).equals("It’s noon"));
        check(phrase(18,45).equals("It’s a quarter to seven"));
        check(phrase(0,15).equals("It’s a quarter past twelve"));
        check(LightCurve.percent(-1)==-1 && LightCurve.percent(Float.NaN)==-1);
        check(LightCurve.percent(0)==3 && LightCurve.percent(100)==36);
        check(LightCurve.percent(150000)==90);
        for(int lux=1;lux<=6000;lux++)check(LightCurve.percent(lux)>=LightCurve.percent(lux-1));
        check(LightCurve.warm(6,false) && LightCurve.warm(10,true));
        check(!LightCurve.warm(7,false) && !LightCurve.warm(11,true));
        for(int from=3;from<=100;from++)for(int to=3;to<=100;to++){
            int level=from;
            for(int i=0;i<24 && level!=to;i++){
                int next=LightCurve.step(level,to);
                check(Math.abs(next-to)<Math.abs(level-to));
                check(next>=Math.min(from,to) && next<=Math.max(from,to));
                level=next;
            }
            check(level==to);
        }
        System.out.println("OK: light curve, warm palette hysteresis and 9604 brightness transitions");
        WakeWord.Gate gate=new WakeWord.Gate();
        for(int i=0;i<150;i++)check(gate.feed(new short[WakeWord.BLOCK])==null);
        byte[][] a=sample(460), b=sample(1420);
        WakeWord.Model first=new WakeWord.Model(new byte[][][]{a,a,a});
        WakeWord.Model back=WakeWord.Model.decode(first.encode());
        WakeWord.Model[] models={back,new WakeWord.Model(new byte[][][]{b,b,b})};
        probeChecks(models,a,b);
        System.out.println("OK: eight voice test outcomes, live gate parity and temporary clock rotation");
        check(WakeWord.match(a,models)==0 && WakeWord.match(b,models)==1);
        check(WakeWord.match(a,new WakeWord.Model[]{back,first})==-1);
        check(WakeWord.match(b,new WakeWord.Model[]{first,null})==-1);
        check(WakeWord.match(new byte[0][],models)==-1);
        try{WakeWord.Model.decode(Arrays.copyOf(first.encode(),13));throw new AssertionError();}
        catch(IOException expected){}
        System.out.println("OK: 1440 minutes, layouts, English phrases, silence, template separation, ambiguity and persistence");
    }
}
