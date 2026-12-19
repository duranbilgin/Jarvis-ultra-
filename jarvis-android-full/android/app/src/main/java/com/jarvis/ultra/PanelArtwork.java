package com.jarvis.ultra;

import android.graphics.*;

/** Keep reference-card artwork at its original aspect; resize divider strips on tall displays. */
final class PanelArtwork {
    private final Rect from=new Rect();
    private final RectF to=new RectF();
    void draw(Canvas c,Bitmap bitmap,PanelViewport frame,Paint paint){
        if(frame==null||frame.width()==0||frame.height()==0)return;
        if(frame.count()==2){
            to.set(frame.x(0),frame.y(0),frame.x(1000),frame.y(1000));
            c.drawBitmap(bitmap,null,to,paint);
            return;
        }
        int w=bitmap.getWidth();
        float left=frame.x(0),right=frame.x(1000);
        for(int i=1;i<frame.count();i++){
            int y0=frame.source(i-1),y1=frame.source(i);
            if(y1<=y0)continue;
            from.set(0,y0,w,y1);
            to.set(left,frame.dest(i-1),right,frame.dest(i));
            c.drawBitmap(bitmap,from,to,paint);
        }
    }
}
