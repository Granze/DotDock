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
    public static void main(String[] args)throws Exception{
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
        check(WakeWord.match(a,models)==0 && WakeWord.match(b,models)==1);
        check(WakeWord.match(a,new WakeWord.Model[]{back,first})==-1);
        check(WakeWord.match(b,new WakeWord.Model[]{first,null})==-1);
        check(WakeWord.match(new byte[0][],models)==-1);
        try{WakeWord.Model.decode(Arrays.copyOf(first.encode(),13));throw new AssertionError();}
        catch(IOException expected){}
        System.out.println("OK: 1440 minutes, layouts, English phrases, silence, template separation, ambiguity and persistence");
    }
}
