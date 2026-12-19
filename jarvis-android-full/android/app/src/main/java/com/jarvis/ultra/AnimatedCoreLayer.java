package com.jarvis.ultra;

import android.graphics.*;

/** Runtime light on top of the original interface image. The reference art remains unchanged. */
final class AnimatedCoreLayer {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF ring=new RectF();
    private final Path route=new Path();
    private final int[] tilt={-27,23,-64};
    private Shader halo;
    private float haloX,haloY,haloR;
    private int haloColor;

    void draw(Canvas canvas,float x,float y,float r,int color,int mode,long time,boolean eco){
        if(r<=0)return;
        float beat=OrbitMotion.pulse(time);
        if(halo==null||haloX!=x||haloY!=y||haloR!=r||haloColor!=color){
            halo=new RadialGradient(x,y,r,new int[]{(color&0xffffff)|0x65000000,(color&0xffffff)|0x28000000,0},
                new float[]{0,.50f,1},Shader.TileMode.CLAMP);
            haloX=x;haloY=y;haloR=r;haloColor=color;
        }
        paint.setStyle(Paint.Style.FILL);paint.setShader(halo);paint.setAlpha((int)(125+110*beat));
        canvas.drawCircle(x,y,r*.97f,paint);paint.setShader(null);
        float rotation=OrbitMotion.turn(time,3,mode);
        grid(canvas,x,y,r*.865f,color,rotation,eco);
        for(int index=0;index<(eco?2:3);index++){
            float size=r*(1.12f-index*.09f);
            drawOrbit(canvas,x,y,size,size*(.44f+index*.10f),tilt[index],OrbitMotion.turn(time,index,mode),color,beat,index);
        }
        // Moving marks on a circular outer scale make the rotation readable against the static art.
        int marks=eco?8:15;
        float phase=OrbitMotion.turn(time,4,mode),outside=r*1.04f;
        paint.setStrokeWidth(Math.max(.65f,r*.011f));paint.setStyle(Paint.Style.STROKE);
        for(int i=0;i<marks;i++){
            double t=(phase+i*360d/marks)*Math.PI/180d;
            float c=(float)Math.cos(t),s=(float)Math.sin(t);
            paint.setColor(i%3==0?0xffbcf5ff:color);paint.setAlpha(i%3==0?132:64);
            float part=i%3==0?.089f:.04f;
            canvas.drawLine(x+c*(outside-r*part),y+s*(outside-r*part),x+c*outside,y+s*outside,paint);
        }
        paint.setAlpha(255);paint.setStyle(Paint.Style.FILL);
    }
    private void grid(Canvas canvas,float x,float y,float r,int color,float yaw,boolean eco){
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Math.max(.65f,r*.008f));
        int longitudes=eco?4:7;
        float lean=.30f;
        for(int line=0;line<longitudes;line++){
            double a=(yaw+line*360d/longitudes)*Math.PI/180d;
            float sa=(float)Math.sin(a),ca=(float)Math.cos(a);
            route.reset();boolean began=false;
            for(int j=0;j<=18;j++){
                double t=(-90+j*10)*Math.PI/180d;
                float row=(float)Math.sin(t),width=(float)Math.cos(t);
                float depth=ca*width+row*lean;
                if(depth<0){began=false;continue;}
                float A=x+r*sa*width,B=y+r*(row*.955f-ca*width*lean);
                if(began)route.lineTo(A,B);else{route.moveTo(A,B);began=true;}
            }
            paint.setColor(color);paint.setAlpha(ca>=0?96:46);canvas.drawPath(route,paint);
        }
    }
    private void drawOrbit(Canvas c,float x,float y,float wide,float tall,int angle,float phase,int color,float pulse,int index){
        c.save();c.rotate(angle,x,y);
        ring.set(x-wide,y-tall,x+wide,y+tall);
        float extent=80+index*16;
        paint.setStrokeCap(Paint.Cap.ROUND);paint.setStyle(Paint.Style.STROKE);
        paint.setColor(color);paint.setAlpha(65);paint.setStrokeWidth(Math.max(1f,wide*.035f));
        c.drawArc(ring,phase-extent,extent,false,paint);
        paint.setAlpha(208);paint.setStrokeWidth(Math.max(1f,wide*.012f));
        c.drawArc(ring,phase-extent,extent,false,paint);
        paint.setAlpha(91);c.drawArc(ring,phase+85,31,false,paint);
        float point=(float)Math.toRadians(phase),px=x+wide*(float)Math.cos(point),py=y+tall*(float)Math.sin(point);
        paint.setStrokeCap(Paint.Cap.BUTT);paint.setStyle(Paint.Style.FILL);
        paint.setAlpha(89);c.drawCircle(px,py,wide*(.034f+.014f*pulse),paint);
        paint.setColor(0xffeaffff);paint.setAlpha(249);
        c.drawCircle(px,py,Math.max(1.45f,wide*.027f),paint);
        c.restore();
    }
}
