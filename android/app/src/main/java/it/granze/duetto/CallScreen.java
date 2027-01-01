package it.granze.duetto;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

final class CallScreen {
    private static int dp(Context c,int d){return Math.round(c.getResources().getDisplayMetrics().density*d);}
    static View make(Context c,Profiles p,CallMonitor.Call call) {
        int n=CallMonitor.slot(p,call);
        int color=n==0?MainActivity.SAGE:MainActivity.LILAC;
        boolean wide=c.getResources().getConfiguration().screenWidthDp>=600;
        String name=Choice.callerName(p.alias(n),call.name);
        LinearLayout row=new LinearLayout(c);
        row.setOrientation(wide?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        row.setGravity(Gravity.CENTER);
        row.setPadding(dp(c,44),dp(c,12),dp(c,44),dp(c,12));
        int d=dp(c,Math.min(190,Math.min(c.getResources().getConfiguration().screenHeightDp,c.getResources().getConfiguration().screenWidthDp)/2));
        FrameLayout badge=new FrameLayout(c);
        GradientDrawable circle=new GradientDrawable();circle.setShape(GradientDrawable.OVAL);circle.setColor(color);
        badge.setBackground(circle);badge.setClipToOutline(true);
        Bitmap saved=call.avatar!=null && call.avatar.matches(call.serial,name)?call.avatar.saved():null;
        Drawable remote=saved==null?null:new BitmapDrawable(c.getResources(),saved);
        if(remote==null && call.picture!=null)try{remote=call.picture.loadDrawable(c);}catch(RuntimeException ignored){}
        if(remote==null){
            TextView initial=new TextView(c);initial.setGravity(Gravity.CENTER);initial.setTextColor(MainActivity.INK);
            initial.setTextSize(64);initial.setText(name.substring(0,name.offsetByCodePoints(0,1)));
            badge.addView(initial,-1,-1);
        } else {
            ImageView image=new ImageView(c);image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            image.setImageDrawable(remote);
            badge.addView(image,-1,-1);
        }
        row.addView(badge,d,d);
        LinearLayout details=new LinearLayout(c);
        details.setOrientation(LinearLayout.VERTICAL);details.setGravity(wide?Gravity.START:Gravity.CENTER_HORIZONTAL);
        details.setPadding(wide?dp(c,42):0,wide?0:dp(c,25),0,0);
        TextView title=new TextView(c);title.setTextColor(MainActivity.PAPER);title.setText(name);
        title.setTextSize(43);title.setSingleLine(true);title.setEllipsize(TextUtils.TruncateAt.END);
        title.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        details.addView(title);
        LinearLayout state=new LinearLayout(c);state.setOrientation(LinearLayout.HORIZONTAL);state.setGravity(Gravity.CENTER_VERTICAL);
        ImageView handset=new ImageView(c);handset.setImageResource(R.drawable.phone);handset.setColorFilter(color);
        state.addView(handset,dp(c,21),dp(c,21));
        Chronometer timer=new Chronometer(c);timer.setTextSize(18);timer.setTextColor(color);
        timer.setFormat(c.getString(R.string.during_call));timer.setBase(call.started);timer.setPadding(dp(c,10),0,0,0);
        timer.start();state.addView(timer);
        details.addView(state);row.addView(details,new LinearLayout.LayoutParams(-2,-2));
        return row;
    }
}
