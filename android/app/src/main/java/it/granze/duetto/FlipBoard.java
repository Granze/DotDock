package it.granze.duetto;

import android.graphics.*;
import android.view.animation.AccelerateDecelerateInterpolator;

/** Station-style split flaps. Rotate the old upper leaf down, then reveal the new lower face. */
final class FlipBoard {
    static final int DURATION=650;
    private static final float HALF=72,HEIGHT=101;
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix fold=new Matrix();
    private final float[] src=new float[8],dst=new float[8];
    private final AccelerateDecelerateInterpolator easing=new AccelerateDecelerateInterpolator();
    private final boolean night;
    private final float baseline;
    private final Shader upper,lower;
    FlipBoard(boolean night){
        this.night=night;
        ink.setTextAlign(Paint.Align.CENTER);
        ink.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));
        ink.setTextSize(214);
        Rect b=new Rect();ink.getTextBounds("0123456789",0,10,b);baseline=-b.exactCenterY();
        upper=new LinearGradient(0,-HEIGHT,0,0,night?0xff24170f:0xff343b48,night?0xff190e09:0xff232936,Shader.TileMode.CLAMP);
        lower=new LinearGradient(0,0,0,HEIGHT,night?0xff20130b:0xff303745,night?0xff120b06:0xff1d2330,Shader.TileMode.CLAMP);
    }
    void draw(Canvas c,String from,String to,float fraction,float w,float h,boolean only) {
        float k=Math.min(w*(only?.955f:.90f)/642,h*(only?.75f:.59f)/(HEIGHT*2));
        c.save();c.translate(w/2,h*(only?.5f:w>h?.56f:.47f));c.scale(k,k);
        ink.setColor(night?0xff874925:MainActivity.SAGE);
        c.drawCircle(0,-28,6,ink);c.drawCircle(0,28,6,ink);
        for(int i=0;i<5;i++){
            if(i==2)continue;
            c.save();c.translate(i==0?-249:i==1?-95:i==3?95:249,0);
            char next=to.charAt(i),old=from==null?next:from.charAt(i);
            boolean flipping=next!=old && fraction<1;
            leaf(c,next,true,0);
            leaf(c,flipping?old:next,false,0);
            if(flipping){
                float a=easing.getInterpolation(fraction);
                boolean top=a<.5f;
                float height=(float)Math.abs(Math.cos(a*Math.PI));
                float sin=(float)Math.sin(a*Math.PI);
                if(height>.01f){
                    float y=top?-HEIGHT:HEIGHT,edge=HALF*(1+.11f*sin);
                    points(src,y,HALF);points(dst,y*height,edge);
                    c.save();
                    if(fold.setPolyToPoly(src,0,dst,0,4)) {
                        c.concat(fold);
                        leaf(c,top?old:next,top,(int)(130*sin));
                    }
                    c.restore();
                }
            }
            ink.setColor(0xff080a0f);c.drawRect(-HALF,-1.7f,HALF,1.7f,ink);
            for(int side=-1;side<=1;side+=2){
                float x=(HALF-5)*side;
                ink.setColor(0xff0a0c12);c.drawRoundRect(x-3,-8,x+3,8,2,2,ink);
                ink.setColor(night?0xff55321c:0xff555e6d);c.drawRoundRect(x-1.6f,-6,x+1.6f,6,1,1,ink);
            }
            c.restore();
        }
        c.restore();
    }
    private void points(float[] v,float y,float edge){
        v[0]=-HALF;v[1]=0;v[2]=HALF;v[3]=0;v[4]=edge;v[5]=y;v[6]=-edge;v[7]=y;
    }
    private void leaf(Canvas c,char digit,boolean top,int shadow){
        c.save();
        c.clipRect(-HALF,top?-HEIGHT:0,HALF,top?0:HEIGHT);
        ink.setColor(Color.WHITE);
        ink.setShader(top?upper:lower);
        c.drawRoundRect(-HALF,-HEIGHT,HALF,HEIGHT,10,10,ink);
        ink.setShader(null);
        ink.setColor(night?0xffbe7041:top?0xfffaf9f3:0xffe6e5e0);
        c.drawText(String.valueOf(digit),0,baseline,ink);
        if(shadow>0){
            ink.setColor(shadow<<24);
            c.drawRoundRect(-HALF,-HEIGHT,HALF,HEIGHT,10,10,ink);
        }
        c.restore();
    }
}
