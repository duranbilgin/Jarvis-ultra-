package com.jarvis.ultra;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Shared native controls for in-app tools. No embedded web or remote UI. */
final class Hud {
    static final int INK=0xff080f1e,WHITE=0xffe7f7ff,SOFT=0xffa8bed6,CYAN=0xff68f3d7,
        MINT=0xff75d5ff,VIOLET=0xffc5b6ff,RED=0xffffa2ac,PANEL=0xff102035,EDGE=0xff293f59;
    final Context context;
    Hud(Context context){this.context=context;}
    int dp(float value){return Math.round(context.getResources().getDisplayMetrics().density*value);}
    LinearLayout stack(){
        LinearLayout box=new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);return box;
    }
    LinearLayout row(){
        LinearLayout box=new LinearLayout(context);box.setGravity(Gravity.CENTER_VERTICAL);return box;
    }
    LinearLayout.LayoutParams space(int top){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(top);return lp;
    }
    GradientDrawable shape(int fill,int border,int radius){
        GradientDrawable base=new GradientDrawable();
        base.setColor(fill);base.setCornerRadius(dp(radius));
        if(border!=0)base.setStroke(Math.max(1,dp(.8f)),border);
        return base;
    }
    RippleDrawable tap(int fill,int border,int radius){
        return new RippleDrawable(ColorStateList.valueOf(0x3543dcff),shape(fill,border,radius),shape(0xffffffff,0,radius));
    }
    TextView text(String label,int size,int color,boolean bold){
        TextView view=new TextView(context);view.setText(label);view.setTextSize(size);view.setTextColor(color);
        view.setIncludeFontPadding(false);
        if(bold)view.setTypeface(Typeface.DEFAULT_BOLD);
        return view;
    }
    TextView action(String label,boolean primary,Runnable run){
        TextView b=text(label,14,primary?INK:WHITE,true);
        b.setPadding(dp(8),dp(9),dp(8),dp(9));b.setMinHeight(dp(48));b.setGravity(Gravity.CENTER);
        b.setBackground(tap(primary?CYAN:PANEL,primary?0:EDGE,13));
        b.setOnClickListener(v->run.run());
        b.setFocusable(true);
        return b;
    }
    void split(LinearLayout row,View... views){
        for(int i=0;i<views.length;i++){
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
            if(i>0)lp.leftMargin=dp(7);
            row.addView(views[i],lp);
        }
    }
}
