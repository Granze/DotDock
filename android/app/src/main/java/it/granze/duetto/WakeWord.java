package it.granze.duetto;

import java.io.*;
import java.util.Arrays;

/** Short isolated words at 16 kHz. Stores three sequences of quantized spectral features, never PCM. */
final class WakeWord {
    enum Enrollment {
        MISSING, LEGACY, PHRASE;
        static Enrollment of(boolean bound,boolean stored,boolean phrase){
            if(!bound || !stored)return MISSING;
            return phrase?PHRASE:LEGACY;
        }
    }
    static final int RATE=16000, BLOCK=320, EXAMPLES=3;
    private static final int FRAME=400, HOP=160, N=512, BANDS=24, DIM=14;
    private static final int MIN_COMPARISON_FRAMES=15;
    private static final int[] boundaries=new int[BANDS+2];
    private static final double[] window=new double[FRAME];
    private static final double[][] dct=new double[DIM][BANDS];
    static {
        for(int i=0;i<FRAME;i++)window[i]=0.54-0.46*Math.cos(2*Math.PI*i/(FRAME-1));
        for(int i=0;i<boundaries.length;i++){
            double hz=780*Math.pow(7900.0/780,i/(BANDS+1.0))-700;
            boundaries[i]=(int)Math.round(hz*N/RATE);
        }
        for(int i=0;i<DIM;i++)for(int j=0;j<BANDS;j++)
            dct[i][j]=Math.cos(Math.PI*(i+1)*(j+.5)/BANDS);
    }

    /** Energy gate with a short pre-roll and a noise estimate. Ignore uninterrupted speech. */
    static final class Gate {
        private final short[] pre=new short[BLOCK*5], data=new short[BLOCK*110];
        private int loud,quiet,frames,samples;
        private double noise=80;
        private boolean speaking,over;
        private int cool,steady;
        private double low,high;
        // An abrupt rise in room noise can hold the gate open indefinitely.
        // Only re-estimate the floor after discarding an overlong segment,
        // and only from a full second of steady background. Never match it.
        private void recoverNoise(double rms){
            if(steady==0){low=high=rms;}
            low=Math.min(low,rms);
            high=Math.max(high,rms);
            if(high>low*1.6){steady=0;return;}
            if(++steady==RATE/BLOCK){
                noise=Math.max(8,Math.min(800,low));
                steady=0;
            }
        }
        boolean ready(){return frames>=20;}
        boolean speaking(){return speaking;}
        boolean tooLong(){return over;}
        byte[][] feed(short[] chunk){
            double energy=0;
            for(short v:chunk)energy+=(double)v*v;
            double rms=Math.sqrt(energy/BLOCK);
            frames++;
            if(frames<=20){noise=Math.max(8,noise*.82+Math.min(900,rms)*.18);return null;}
            if(!speaking){
                System.arraycopy(pre,BLOCK,pre,0,pre.length-BLOCK);
                System.arraycopy(chunk,0,pre,pre.length-BLOCK,BLOCK);
                boolean above=rms>Math.max(100,noise*3.1);
                if(!above)noise=Math.max(8,noise*.965+rms*.035);
                else noise=Math.min(800,noise*1.005);
                if(cool>0){cool--;return null;}
                loud=above?loud+1:0;
                if(loud>=2){
                    speaking=true;over=false;quiet=steady=0;samples=pre.length;
                    System.arraycopy(pre,0,data,0,samples);
                }
                return null;
            }
            if(samples+BLOCK<=data.length){System.arraycopy(chunk,0,data,samples,BLOCK);samples+=BLOCK;}
            else {over=true;recoverNoise(rms);}
            quiet=rms<Math.max(75,noise*1.9)?quiet+1:0;
            // A brief tap and the following silence can otherwise become
            // the first third of a real phrase. The pre-roll already contains
            // two loud blocks. Discard at most four, after 140 ms of quiet.
            if(!over && quiet==7 && samples<=pre.length+(quiet+2)*BLOCK){
                speaking=false;loud=0;
                Arrays.fill(pre,(short)0);
                Arrays.fill(data,(short)0);
                return null;
            }
            if(quiet<16)return null;
            int length=samples-(quiet-2)*BLOCK;
            speaking=false;loud=0;cool=7;
            Arrays.fill(pre,(short)0);
            byte[][] out=over || length<13*BLOCK?new byte[0][]:extract(data,length);
            Arrays.fill(data,(short)0);
            return out;
        }
    }

    private static void power(double[] x,double[] y){
        for(int i=1,j=0;i<N;i++){
            int b=N>>1;while((j&b)!=0){j^=b;b>>=1;}j^=b;
            if(i<j){double t=x[i];x[i]=x[j];x[j]=t;}
        }
        for(int m=2;m<=N;m*=2){
            double c=Math.cos(2*Math.PI/m),s=-Math.sin(2*Math.PI/m);
            for(int base=0;base<N;base+=m){
                double a=1,b=0;
                for(int k=base;k<base+m/2;k++){
                    int j=k+m/2;
                    double u=x[j]*a-y[j]*b,v=y[j]*a+x[j]*b;
                    x[j]=x[k]-u;y[j]=y[k]-v;x[k]+=u;y[k]+=v;
                    double next=a*c-b*s;b=a*s+b*c;a=next;
                }
            }
        }
        for(int i=0;i<=N/2;i++)x[i]=x[i]*x[i]+y[i]*y[i];
    }
    static byte[][] extract(short[] pcm,int size){
        int frames=1+(size-FRAME)/HOP;
        double[] x=new double[N],y=new double[N],mel=new double[BANDS];
        double[] energy=new double[frames];double max=0;
        double[][] coeff=new double[frames][DIM];
        for(int f=0;f<frames;f++){
            Arrays.fill(x,0);Arrays.fill(y,0);
            int start=f*HOP;
            for(int i=0;i<FRAME;i++){
                double v=pcm[i+start];energy[f]+=v*v;
                x[i]=window[i]*(v-.96*(i+start>0?pcm[i+start-1]:0));
            }
            max=Math.max(max,energy[f]);
            power(x,y);
            for(int i=0;i<BANDS;i++){
                int a=boundaries[i],b=boundaries[i+1],c=boundaries[i+2];
                double v=0;
                for(int k=a;k<b;k++)v+=x[k]*(k-a)/(b-a);
                for(int k=b;k<c;k++)v+=x[k]*(c-k)/(c-b);
                mel[i]=Math.log(1+v/(c-a));
            }
            for(int j=0;j<DIM;j++)for(int i=0;i<BANDS;i++)coeff[f][j]+=mel[i]*dct[j][i];
        }
        int start=0,end=frames;
        while(start<end && energy[start]<.003*max)start++;
        while(end>start && energy[end-1]<.003*max)end--;
        if(end-start<MIN_COMPARISON_FRAMES || max<=0)return new byte[0][];
        double[] mean=new double[DIM];
        for(int i=start;i<end;i++)for(int j=0;j<DIM;j++)mean[j]+=coeff[i][j]/(end-start);
        byte[][] out=new byte[end-start][DIM];
        for(int i=start;i<end;i++){
            double norm=0;
            for(int j=0;j<DIM;j++){
                double v=coeff[i][j]-.45*mean[j];
                if(j<2)v*=.64;
                coeff[i][j]=v;norm+=v*v;
            }
            double scale=112/Math.sqrt(Math.max(1,norm));
            for(int j=0;j<DIM;j++)out[i-start][j]=(byte)Math.round(coeff[i][j]*scale);
        }
        return out;
    }
    private static boolean comparableLengths(int n,int m){
        return Math.min(n,m)>=MIN_COMPARISON_FRAMES && Math.min(n,m)>=.60*Math.max(n,m);
    }
    /** Symmetric dynamic time warping with a limited rate difference. Lower is closer. */
    static double distance(byte[][] a,byte[][] b){
        int n=a.length,m=b.length;
        if(!comparableLengths(n,m))return 1;
        double[] prev=new double[m+1],cur=new double[m+1];
        Arrays.fill(prev,1000);prev[0]=0;
        for(int i=1;i<=n;i++){
            Arrays.fill(cur,1000);
            for(int j=1;j<=m;j++){
                if(Math.abs(i/(double)n-j/(double)m)>.25)continue;
                int dot=0;
                for(int k=0;k<DIM;k++)dot+=a[i-1][k]*b[j-1][k];
                double d=Math.max(0,1.0-dot/(112.*112));
                cur[j]=Math.min(prev[j-1]+2*d,Math.min(prev[j],cur[j-1])+d+.045);
            }
            double[] tmp=prev;prev=cur;cur=tmp;
        }
        return prev[m]/(n+m)+.08*Math.abs(n-m)/Math.max(n,m);
    }
    static final class Model {
        final byte[][][] words;
        final double limit;
        private final int minFrames;
        static final int PHRASE_MIN=50;
        Model(byte[][][] examples){
            words=examples;
            double d=(distance(words[0],words[1])+distance(words[1],words[2])+distance(words[2],words[0]))/3;
            limit=Math.min(.26,Math.max(.12,d*1.25+.018)+.03);
            int[] lengths={words[0].length,words[1].length,words[2].length};
            Arrays.sort(lengths);
            // Keep enrollment strict, but allow a faster repetition. Each
            // third must still be long enough for an independent comparison.
            minFrames=Math.max(3*MIN_COMPARISON_FRAMES,(int)Math.ceil(lengths[1]*.72));
        }
        private static byte[][] edge(byte[][] word,boolean first){
            int n=word.length/3;
            return first?Arrays.copyOf(word,n):Arrays.copyOfRange(word,word.length-n,word.length);
        }
        // A shared prefix alone or an isolated name must not earn the extra
        // tolerance. Check both ends independently on two reference phrases.
        boolean wholePhrase(byte[][] speech){
            return wholePhrase(speech,false);
        }
        // Keep enrollment strict. A clear winner can tolerate a small change
        // at the end of one example. Both prefixes and one ending must pass
        // the original check, including when both Dots share the prefix.
        boolean wholePhrase(byte[][] speech,boolean allowNearEnd){
            if(speech.length<minFrames)return false;
            byte[][] start=edge(speech,true),end=edge(speech,false);
            int matches=0,near=0;
            for(byte[][] word:words){
                double prefix=distance(start,edge(word,true));
                if(prefix>=.38)continue;
                double ending=distance(end,edge(word,false));
                if(ending<.38)matches++;
                else if(allowNearEnd && prefix<.30 && ending<.42)near++;
            }
            return matches>=2 || (matches==1 && near>=1);
        }
        boolean accepts(byte[][] speech,double score,double margin){
            return score<limit && margin>.04 && wholePhrase(speech,score<limit*.90 && margin>.08);
        }
        double score(byte[][] speech){
            double[] d=new double[EXAMPLES];
            for(int i=0;i<EXAMPLES;i++)d[i]=distance(speech,words[i]);
            Arrays.sort(d);
            return d[0]*.4+d[1]*.6;
        }
        byte[] encode() throws IOException{
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();
            DataOutputStream d=new DataOutputStream(bytes);d.writeInt(1);
            for(byte[][] word:words){d.writeInt(word.length);for(byte[] frame:word)d.write(frame);}
            return bytes.toByteArray();
        }
        static Model decode(byte[] data) throws IOException {
            DataInputStream d=new DataInputStream(new ByteArrayInputStream(data));
            if(d.readInt()!=1)throw new IOException();
            byte[][][] words=new byte[EXAMPLES][][];
            for(int i=0;i<EXAMPLES;i++){
                int n=d.readInt();if(n<PHRASE_MIN || n>220)throw new IOException();
                words[i]=new byte[n][DIM];for(byte[] frame:words[i])d.readFully(frame);
            }
            if(d.read()!=-1)throw new IOException();
            return new Model(words);
        }
    }
    enum Verdict { MATCH, OTHER, AMBIGUOUS, DIFFERENT, DURATION, SHORT, LONG, NO_SIGNAL }
    /** A bounded test using the live gate, including its pause between attempts.
     * Only scalar comparisons survive each attempt. No phrase is enrolled here. */
    static final class Probe {
        static final int COUNT=3;
        private final Gate gate=new Gate();
        private int blocks,peak;
        private final StringBuilder summary=new StringBuilder();
        int attempts,hits;
        Verdict problem;
        boolean ready(){return gate.ready();}
        boolean finished(){return attempts>=COUNT || problem==Verdict.NO_SIGNAL || problem==Verdict.LONG;}
        String report(){return summary.toString();}
        private static int points(double d){return (int)Math.round(1000*d);}
        Verdict feed(short[] frame,Model[] models,int target){
            if(finished())throw new IllegalStateException();
            blocks++;
            if(ready())for(short sample:frame)peak=Math.max(peak,Math.abs((int)sample));
            byte[][] word=gate.feed(frame);
            Verdict verdict;
            if(gate.tooLong())verdict=Verdict.LONG;
            else if(word!=null)verdict=assess(word,models,target);
            else if(blocks>=520 && !gate.speaking())verdict=Verdict.NO_SIGNAL;
            else return null;
            attempts++;
            if(verdict==Verdict.MATCH)hits++;
            else if(problem==null || verdict==Verdict.NO_SIGNAL || verdict==Verdict.LONG)problem=verdict;
            Model expected=models[target];
            summary.append(" #").append(attempts).append('=').append(verdict)
                .append(" peak=").append(peak).append(" noise=").append(Math.round(gate.noise))
                .append(" frames=").append(word==null?0:word.length);
            if(word!=null && word.length>=MIN_COMPARISON_FRAMES){
                summary.append(" score=").append(points(expected.score(word)))
                    .append(" limit=").append(points(expected.limit)).append(" refs=");
                for(byte[][] sample:expected.words)
                    summary.append(sample.length).append('/').append(points(distance(word,sample))).append(',');
                for(int i=0;i<models.length;i++)if(i!=target && models[i]!=null)
                    summary.append(" other=").append(points(models[i].score(word)));
            }
            blocks=peak=0;
            return verdict;
        }
    }
    static Verdict assess(byte[][] word,Model[] models,int target){
        if(word.length<MIN_COMPARISON_FRAMES)return Verdict.SHORT;
        int slot=match(word,models);
        if(slot>=0)return slot==target?Verdict.MATCH:Verdict.OTHER;
        Model expected=models[target];
        int comparable=0;
        for(byte[][] sample:expected.words)
            if(comparableLengths(word.length,sample.length))comparable++;
        if(comparable<2 || word.length<expected.minFrames)return Verdict.DURATION;
        if(!expected.wholePhrase(word))return Verdict.DIFFERENT;
        return expected.score(word)<expected.limit?Verdict.AMBIGUOUS:Verdict.DIFFERENT;
    }
    static int match(byte[][] word,Model[] models){
        if(word.length<MIN_COMPARISON_FRAMES)return -1;
        double best=1,next=1;int slot=-1;
        for(int i=0;i<models.length;i++){
            if(models[i]==null)continue;
            double d=models[i].score(word);
            if(d<best){next=best;best=d;slot=i;}else next=Math.min(next,d);
        }
        return slot>=0 && models[slot].accepts(word,best,next-best)?slot:-1;
    }
}
