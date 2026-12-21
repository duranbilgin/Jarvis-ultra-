package com.jarvis.ultra;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Single-stroke icons on a 24-unit grid. */
final class Glyph extends Drawable {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int kind,size;

    Glyph(int type,int size,int color){
        kind=type;this.size=size;setBounds(0,0,size,size);
        p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.65f);
        p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeCap(Paint.Cap.ROUND);
    }
    @Override public int getIntrinsicWidth(){return size;}
    @Override public int getIntrinsicHeight(){return size;}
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
        case 10: // Back
            a.moveTo(11,4);a.lineTo(3,12);a.lineTo(11,20);c.drawLine(3,12,21,12,p);break;
        case 11: // Conversation
            a.moveTo(6,18);a.lineTo(3,21);a.lineTo(3,7);a.quadTo(3,3,7,3);a.lineTo(17,3);
            a.quadTo(21,3,21,7);a.lineTo(21,14);a.quadTo(21,18,17,18);a.close();
            c.drawLine(8,9,16,9,p);c.drawLine(8,13,13,13,p);break;
        case 12: // Globe
            c.drawCircle(12,12,9.5f,p);c.drawOval(8,2.5f,16,21.5f,p);c.drawLine(3,12,21,12,p);break;
        case 13: // Image
            c.drawRoundRect(2.5f,3.5f,21.5f,20.5f,3,3,p);c.drawCircle(8,9,1.6f,p);
            a.moveTo(4,19);a.lineTo(10,13);a.lineTo(13,16);a.lineTo(17,11);a.lineTo(21,15);break;
        case 14: // Sliders
            for(int i=0;i<3;i++){
                int y=5+7*i,x=i==1?16:8;
                c.drawLine(3,y,x-2.5f,y,p);c.drawCircle(x,y,2.4f,p);c.drawLine(x+2.5f,y,21,y,p);
            }break;
        case 15: // Document
            c.drawRoundRect(4,2,20,22,2,2,p);c.drawLine(8,8,16,8,p);c.drawLine(8,12,16,12,p);c.drawLine(8,16,13,16,p);break;
        case 16: // Checklist
            for(int i=0;i<3;i++){int y=5+i*7;a.moveTo(2,y);a.lineTo(4,y+2);a.lineTo(8,y-2);c.drawLine(12,y,21,y,p);}break;
        case 17: // Translation
            c.drawLine(3,6,15,6,p);c.drawLine(9,3,9,6,p);a.moveTo(13,6);a.quadTo(11,14,3,17);
            a.moveTo(6,9);a.quadTo(8,13,12,15);a.moveTo(13,21);a.lineTo(17,10);a.lineTo(21,21);c.drawLine(15,17,19,17,p);break;
        case 18: // Search
            c.drawCircle(10,10,7,p);c.drawLine(15,15,21,21,p);break;
        case 19: // Weather
            c.drawCircle(8,8,4,p);c.drawLine(8,1,8,2,p);c.drawLine(1,8,2,8,p);c.drawLine(3,3,4,4,p);
            a.moveTo(8,20);a.cubicTo(2,20,2,12,8,12);a.cubicTo(9,6,18,6,18,13);a.cubicTo(23,13,23,20,18,20);a.close();break;
        case 20: // Exchange
            a.moveTo(3,8);a.lineTo(21,8);a.lineTo(16,3);a.moveTo(21,16);a.lineTo(3,16);a.lineTo(8,21);break;
        case 21: // Camera
            a.moveTo(2,7);a.lineTo(7,7);a.lineTo(9,4);a.lineTo(15,4);a.lineTo(17,7);a.lineTo(22,7);
            a.lineTo(22,20);a.lineTo(2,20);a.close();c.drawCircle(12,13,4,p);break;
        case 22:
            a.moveTo(9,5);a.lineTo(16,12);a.lineTo(9,19);break;
        case 23: // Sound
            a.moveTo(3,9);a.lineTo(7,9);a.lineTo(12,4);a.lineTo(12,20);a.lineTo(7,15);a.lineTo(3,15);a.close();
            c.drawArc(9,5,21,19,-50,100,false,p);c.drawArc(10,8,17,16,-50,100,false,p);break;
        case 24: // Attachment
            a.moveTo(8.5f,12.5f);a.lineTo(15,6);
            a.cubicTo(17,4,20,7,18,9);a.lineTo(9,18);
            a.cubicTo(4,23,-1,16,3,12);a.lineTo(12,3);
            a.cubicTo(18,-3,27,6,21,12);a.lineTo(11,22);break;
        case 25: // Yankı waveform
            p.setStrokeWidth(2.25f);
            for(int i=0;i<7;i++){
                float half=new float[]{2,5,9,4,7,3,1.5f}[i];
                c.drawLine(3+i*3,12-half,3+i*3,12+half,p);
            }break;
        default:
            for(int i=6;i<20;i+=6)c.drawLine(4,i,20,i,p);
        }
        c.drawPath(a,p);c.restore();
    }
    @Override public void setAlpha(int alpha){p.setAlpha(alpha);}
    @Override public void setColorFilter(ColorFilter filter){p.setColorFilter(filter);}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
