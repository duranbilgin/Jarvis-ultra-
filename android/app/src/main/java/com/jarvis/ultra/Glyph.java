package com.jarvis.ultra;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Single-stroke icons on a 24-unit grid. */
final class Glyph extends Drawable {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int kind;

    Glyph(int type,int size,int color){
        kind=type;setBounds(0,0,size,size);
        p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.65f);
        p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeCap(Paint.Cap.ROUND);
    }
    public void draw(Canvas c){
        c.save();c.translate(getBounds().left,getBounds().top);c.scale(getBounds().width()/24f,getBounds().height()/24f);
        Path a=new Path();
        switch(kind){
        case 0:
            c.drawRoundRect(2,4,22,17,2,2,p);c.drawLine(12,17,12,20,p);c.drawLine(7,21,17,21,p);break;
        case 1:
            a.moveTo(1,13);a.lineTo(6,13);a.lineTo(9,4);a.lineTo(14,20);a.lineTo(17,11);a.lineTo(23,11);break;
        case 2:
            a.moveTo(2,19);a.lineTo(2,5);a.lineTo(9,5);a.lineTo(12,8);a.lineTo(22,8);a.lineTo(22,19);a.close();
            c.drawLine(3,11,21,11,p);break;
        case 3:
            a.moveTo(14,2);a.lineTo(4,14);a.lineTo(11,14);a.lineTo(10,22);a.lineTo(20,10);a.lineTo(13,10);a.close();break;
        case 4:
            for(int i=0;i<3;i++){c.drawOval(2,8,22,16,p);c.rotate(60,12,12);}c.drawCircle(12,12,1,p);break;
        case 5:
            a.moveTo(12,2);a.lineTo(21,6);a.quadTo(21,17,12,22);a.quadTo(3,17,3,6);a.close();
            c.drawLine(8,12,11,15,p);c.drawLine(11,15,16,9,p);break;
        case 6:
            c.drawRoundRect(9,2,15,15,3,3,p);c.drawArc(5,6,19,19,0,180,false,p);c.drawLine(12,19,12,22,p);break;
        case 7:
            a.moveTo(2,10);a.lineTo(22,2);a.lineTo(15,22);a.lineTo(11,14);a.close();c.drawLine(11,14,22,2,p);break;
        case 8:
            p.setStyle(Paint.Style.FILL);c.drawRoundRect(5,5,19,19,3,3,p);break;
        default:
            for(int i=6;i<20;i+=6)c.drawLine(4,i,20,i,p);
        }
        c.drawPath(a,p);c.restore();
    }
    @Override public void setAlpha(int alpha){p.setAlpha(alpha);}
    @Override public void setColorFilter(ColorFilter filter){p.setColorFilter(filter);}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
