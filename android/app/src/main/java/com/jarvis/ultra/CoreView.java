package com.jarvis.ultra;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.os.SystemClock;

public final class CoreView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private String state="HAZIR";
    private final float dp;
    private int color=0xff59e4ff;
    private RadialGradient glow;
    private float radius;
    public CoreView(Context context){
        super(context);
        dp=getResources().getDisplayMetrics().density;
        setState(state);
    }
    public void setState(String next){
        state=next;
        color=state.equals("DİNLİYOR")?0xff4de89f:state.equals("HAZIR")?0xff59e4ff:0xffffc464;
        setContentDescription("JARVIS • "+state);
        invalidate();
    }
    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
        radius=Math.max(1,Math.min(w,h-24*dp)*.47f);
        glow=new RadialGradient(0,0,radius,new int[]{0x5521e8fc,0x1a02a3dd,0x000972aa},null,Shader.TileMode.CLAMP);
    }
    @Override protected void onDraw(Canvas c){
        if(radius<1)return;
        float r=radius;
        float phase=SystemClock.uptimeMillis()%24000*360f/24000;
        c.save();
        c.translate(getWidth()/2f,(getHeight()-24*dp)/2f);
        p.setStyle(Paint.Style.FILL);
        p.setShader(glow);c.drawCircle(0,0,r,p);p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        for(int i=0;i<5;i++){
            float q=r*(.35f+i*.135f);
            p.setColor(i==1||i==3?0xff20dafa:0xff185269);
            p.setStrokeWidth(dp);
            c.drawCircle(0,0,q,p);
            p.setColor(color);
            p.setStrokeWidth(dp*1.7f);
            float start=phase*(i%2==0?1:-1)+i*72;
            c.drawArc(-q,-q,q,q,start,42,false,p);
            c.drawArc(-q,-q,q,q,start+180,42,false,p);
        }
        c.save();
        c.rotate(phase);
        for(int i=0;i<72;i++){
            p.setStrokeWidth(dp*(i%6==0?1.6f:.8f));
            p.setColor(i%6==0?color:0xff2192b1);
            c.drawLine(0,-r*.92f,0,-r*(i%6==0?1:.97f),p);
            c.rotate(5);
        }
        c.restore();
        p.setColor(color);p.setStrokeWidth(1.4f*dp);
        for(int i=0;i<6;i++){c.drawLine(-r*.15f,-r*.26f,r*.15f,-r*.26f,p);c.rotate(60);}
        p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.DEFAULT_BOLD);p.setStyle(Paint.Style.FILL);
        p.setColor(0xffecfcff);p.setTextSize(r*.136f);c.drawText("JARVIS",0,r*.05f,p);
        c.restore();
        p.setTextSize(12*dp);p.setColor(color);
        c.drawText(state,getWidth()/2f,getHeight()-6*dp,p);
        if(isShown())postInvalidateDelayed(state.equals("HAZIR")?70:32);
    }
}
