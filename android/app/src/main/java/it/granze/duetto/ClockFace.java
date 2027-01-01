package it.granze.duetto;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

final class ClockFace extends LinearLayout {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean night;
    private final boolean only;
    private String time,date,previous,battery="";
    private final TextView warning;
    private final View dial;
    private String[] phrase;
    private final int style;
    private FlipBoard board;
    private long started;
    private boolean preview;
    private int levelPct=-1;
    private boolean lowBattery;
    private final Runnable tick=new Runnable() {
        public void run() {
            long now=System.currentTimeMillis();
            Date d=new Date(now);
            SimpleDateFormat digital=new SimpleDateFormat("HH:mm",Locale.ROOT);
            previous=preview?digital.format(new Date(now-60000)):time;
            preview=false;
            time=digital.format(d);
            if(board!=null && previous!=null && !previous.equals(time) && android.animation.ValueAnimator.areAnimatorsEnabled())
                started=android.os.SystemClock.uptimeMillis();
            else started=0;
            phrase=ClockLayout.fuzzy(Integer.parseInt(time.substring(0,2)),Integer.parseInt(time.substring(3)));
            Locale locale=UiLanguage.locale(getContext());
            String pattern=android.text.format.DateFormat.getBestDateTimePattern(locale,"EEEEdMMMM");
            date=new SimpleDateFormat(pattern,locale).format(d).toUpperCase(locale);
            describe();
            dial.invalidate();
            postDelayed(this,60100L-now%60000L);
        }
    };
    ClockFace(Context c,boolean night,int style,boolean preview,boolean only) {
        super(c);this.night=night;this.only=only;this.style=style;this.preview=preview;
        board=style==ClockLayout.FLIP?new FlipBoard(night):null;
        setOrientation(VERTICAL);
        warning=new TextView(c);
        warning.setVisibility(GONE);
        warning.setGravity(Gravity.CENTER);
        warning.setBackgroundColor(0xff49211d);
        warning.setTextColor(0xffffd6bd);
        warning.setTextSize(16);
        warning.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        int pad=Math.round(8*getResources().getDisplayMetrics().density);
        warning.setPadding(2*pad,pad,2*pad,pad);
        warning.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        addView(warning,new LayoutParams(-1,-2));
        dial=new View(c){
            @Override protected void onDraw(Canvas canvas){drawClock(canvas,getWidth(),getHeight());}
        };
        addView(dial,new LayoutParams(-1,0,1));
    }
    void setBattery(HeatState state){
        int nextLevel=state.displayedPercent(only);
        boolean levelChanged=levelPct!=nextLevel || lowBattery!=state.lowBattery();
        if(levelChanged){
            levelPct=nextLevel;
            lowBattery=state.lowBattery();
            battery=levelPct<0?"":levelPct+"%";
            dial.invalidate();
        }
        String message="";
        if(state.warning()!=HeatState.Warning.NONE){
            int title=state.warning()==HeatState.Warning.BATTERY?R.string.hot_battery:R.string.hot_phone;
            int action=state.plugged?R.string.cool_unplug:R.string.cool_phone;
            message=getContext().getString(title)+" "+getContext().getString(action);
        }
        boolean changed=!message.contentEquals(warning.getText());
        if(changed){
            warning.setText(message);
            warning.setVisibility(message.isEmpty()?GONE:VISIBLE);
            if(!message.isEmpty() && isShown())announceForAccessibility(message);
        }
        if(changed || levelChanged)describe();
    }
    private void describe(){
        if(time==null)return;
        String label=only?time:date+", "+time;
        if(levelPct>=0)label+=getContext().getString(lowBattery?
                R.string.low_battery_description:R.string.battery_description,battery);
        setContentDescription(warning.getVisibility()==VISIBLE?warning.getText()+" "+label:label);
    }
    void setNight(boolean value){
        if(night==value)return;
        night=value;
        if(board!=null)board=new FlipBoard(night);
        dial.invalidate();
    }
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();tick.run();}
    @Override protected void onDetachedFromWindow(){removeCallbacks(tick);super.onDetachedFromWindow();}
    private void drawClock(Canvas c,float w,float h) {
        if(time==null || w<=0 || h<=0)return;
        float u=Math.min(w,h);
        boolean wide=w>h;
        float dp=getResources().getDisplayMetrics().density;
        float left=wide?w*.068f:w*.07f;
        float dotX=w-40*dp, dotY=40*dp;
        if(board!=null){
            float f=started==0?1:Math.min(1,(android.os.SystemClock.uptimeMillis()-started)/(float)FlipBoard.DURATION);
            board.draw(c,previous,time,f,w,h,only);
            if(f<1)dial.postInvalidateOnAnimation();
        } else if(style==ClockLayout.FUZZY) drawPhrase(c,w,h,wide);
        else drawDigits(c,w,h,wide);
        if(only){
            // Even the tallest digits leave the top 10.5% clear. Keep the clock centered.
            if(lowBattery)drawBattery(c,w*.95f,h*.055f,u*.05f,true);
            return;
        }
        float size=Math.min(u*(wide?.059f:.052f),30*dp);
        p.setTextSize(size);p.setLetterSpacing(.082f);
        p.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        p.setColor(night?0xff955830:0xff86bba7);
        float max=wide?.55f*w:.90f*w;
        if(p.measureText(date)>max)p.setTextSize(size*max/p.measureText(date));
        p.setTextAlign(wide?Paint.Align.LEFT:Paint.Align.CENTER);
        c.drawText(date,wide?left:w/2, (wide?dotY:h*.64f) + p.getTextSize()*.355f,p);
        if(levelPct>=0)drawBattery(c,wide?dotX-34*dp:left,dotY,u*.045f,wide);
    }

    private void drawBattery(Canvas c,float edge,float dotY,float s,boolean alignRight){
        p.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        p.setColor(lowBattery?(night?0xffd88359:0xffff927d):(night?0xff89583f:0xffadb2c2));
        p.setTextSize(s);p.setLetterSpacing(.02f);
        float x=alignRight?edge-p.measureText(battery)-s*1.93f:edge;
        p.setTextAlign(Paint.Align.LEFT);
        c.drawText(battery,x+s*1.93f,dotY+s*.36f,p);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.087f*s);
        c.drawRoundRect(x,dotY-s*.39f,x+s*1.35f,dotY+s*.39f,.12f*s,.12f*s,p);
        c.drawLine(x+s*1.48f,dotY-s*.16f,x+s*1.48f,dotY+s*.16f,p);
        p.setStyle(Paint.Style.FILL);
        if(levelPct>0)c.drawRoundRect(x+s*.11f,dotY-s*.27f,x+s*(.11f+1.13f*levelPct/100f),dotY+s*.27f,.05f*s,.05f*s,p);
    }

    private void drawDigits(Canvas c,float w,float h,boolean wide){
        p.setColor(night?0xffbe7041:0xfff7f2eb);
        p.setTypeface(Typeface.create(style==ClockLayout.BOLD?"sans-serif-black":"sans-serif-light",Typeface.NORMAL));
        p.setTextSize(200);p.setLetterSpacing(0);
        p.setTextAlign(Paint.Align.CENTER);
        String digits="0123456789";
        Rect bounds=new Rect();p.getTextBounds(digits,0,digits.length(),bounds);
        float widest=0;
        for(int i=0;i<digits.length();i++)widest=Math.max(widest,p.measureText(digits,i,i+1));
        ClockLayout face=new ClockLayout(w,h,widest,p.measureText(":"),bounds.top,bounds.bottom,only);
        c.save();c.translate(w/2,h*(only?.5f:wide?.561f:.47f));c.scale(face.scale,face.scale);
        for(int i=0;i<5;i++)c.drawText(time,i,i+1,face.center(i),face.baseline,p);
        c.restore();
    }
    private void drawPhrase(Canvas c,float w,float h,boolean wide){
        p.setLetterSpacing(-.024f);p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create("sans-serif-light",Typeface.NORMAL));
        p.setTextSize(100);
        float a=Math.min(Math.min(h*(only?.19f:.156f),w*(only?.155f:.135f)),w*(only?92:86)/p.measureText(phrase[0]));
        Typeface bold=Typeface.create("sans-serif-black",Typeface.NORMAL);
        p.setTypeface(bold);
        float b=Math.min(Math.min(h*(only?.435f:.36f),w*(only?.29f:.246f)),w*(only?94:87)/p.measureText(phrase[1]));
        float top=h*(only?.50f:wide?.557f:.47f)-(.86f*a+.91f*b)*.5f;
        p.setTypeface(Typeface.create("sans-serif-light",Typeface.NORMAL));
        p.setColor(night?0xffbe7041:0xfff7f2eb);
        p.setTextSize(a);
        c.drawText(phrase[0],w/2,top+.75f*a,p);
        p.setTypeface(bold);p.setTextSize(b);
        p.setColor(night?0xff955830:MainActivity.SAGE);
        c.drawText(phrase[1],w/2,top+1.14f*a+.70f*b,p);
    }
}
