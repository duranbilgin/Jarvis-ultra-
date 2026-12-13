package com.jarvis.ultra;
import android.content.Context;
import android.graphics.*;
import android.view.View;
public final class CoreView extends View {
 private final Paint paint=new Paint(3);
 private String state="HAZIR";
 public CoreView(Context c){super(c);setContentDescription("JARVIS sistem durumu: hazır");}
 public void setState(String s){state=s;setContentDescription("JARVIS sistem durumu: "+s);invalidate();}
 @Override protected void onDraw(Canvas c){
 super.onDraw(c);
 float x=getWidth()/2f,y=getHeight()/2f,r=Math.min(x,y)*.78f;
 if(r<=0)return;
 float angle=(android.os.SystemClock.uptimeMillis()%12000)*360f/12000f;
 paint.setShader(new RadialGradient(x,y,r,new int[]{0xffd4ffff,0xff168eae,0x00168eae},null,Shader.TileMode.CLAMP));paint.setStyle(Paint.Style.FILL);c.drawCircle(x,y,r*.75f,paint);paint.setShader(null);
 paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(3);
 for(int i=0;i<4;i++){float q=r*(.65f+i*.13f);paint.setColor(i%2==0?0xff55dfff:0xff226c99);c.drawArc(x-q,y-q,x+q,y+q,angle*(i%2==0?1:-1)+i*55,250,false,paint);}
 paint.setStyle(Paint.Style.FILL);paint.setColor(Color.WHITE);paint.setTextAlign(Paint.Align.CENTER);paint.setTextSize(14*getResources().getDisplayMetrics().scaledDensity);c.drawText(state,x,y+5,paint);
 if(isShown())postInvalidateDelayed(33);
 }
}
