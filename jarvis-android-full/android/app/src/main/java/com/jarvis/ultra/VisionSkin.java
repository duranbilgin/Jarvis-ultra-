package com.jarvis.ultra;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.TextUtils;
import android.view.*;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.function.Supplier;

/** The approved camera artwork with its sample photo replaced by the live camera viewport. */
final class VisionSkin extends ViewGroup {
    private final RectF area=new RectF();
    private final PanelArtwork panelArtwork=new PanelArtwork();
    private PanelViewport viewport;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final ArrayList<Region> regions=new ArrayList<>();
    private final Bitmap art;
    private Supplier<String> reader=()->"Kamera başlatılıyor…";
    VisionSkin(Activity app,View camera){
        super(app);setBackgroundColor(0xff02070d);setWillNotDraw(false);
        Bitmap b=null;try(InputStream file=app.getAssets().open("refs/08.webp")){b=BitmapFactory.decodeStream(file);}catch(Exception ignored){}
        art=b;
        if(art!=null){
            add(camera,25,188,975,510);
            setOnApplyWindowInsetsListener((v,insets)->insets);
            if(android.os.Build.VERSION.SDK_INT>=30){
                app.getWindow().setDecorFitsSystemWindows(false);
                post(()->{
                    WindowInsetsController bars=app.getWindow().getInsetsController();
                    if(bars!=null){
                        bars.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                        bars.hide(WindowInsets.Type.systemBars());
                    }
                });
            }else setSystemUiVisibility(5894);
        }
    }
    boolean ready(){return art!=null;}
    void read(Supplier<String> text){reader=text;}
    private static final class Region {
        final View v;final int l,t,r,b;
        Region(View v,int l,int t,int r,int b){this.v=v;this.l=l;this.t=t;this.r=r;this.b=b;}
    }
    private void add(View v,int l,int t,int r,int b){addView(v);regions.add(new Region(v,l,t,r,b));}
    void hit(String label,int l,int t,int r,int b,Runnable callback){
        View v=new View(getContext());v.setContentDescription(label);v.setFocusable(true);
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x6300d9ff),null,new ColorDrawable(0xffffffff)));
        v.setOnClickListener(button->{button.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);callback.run();});
        add(v,l,t,r,b);
    }
    private float x(int i){return viewport==null?0:viewport.x(i);}
    private float y(int i){return viewport==null?0:viewport.y(i);}
    @Override protected void onMeasure(int w,int h){
        int width=MeasureSpec.getSize(w),height=MeasureSpec.getSize(h);setMeasuredDimension(width,height);
        if(art==null)return;
        viewport=new PanelViewport(8,art.getWidth(),art.getHeight(),width,height);
        area.set(viewport.x(0),viewport.y(0),viewport.x(1000),viewport.y(1000));
        for(Region s:regions)s.v.measure(MeasureSpec.makeMeasureSpec((int)(x(s.r)-x(s.l)),MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec((int)(y(s.b)-y(s.t)),MeasureSpec.EXACTLY));
    }
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
        for(Region s:regions)s.v.layout((int)x(s.l),(int)y(s.t),(int)x(s.r),(int)y(s.b));
    }
    @Override protected void onDraw(Canvas c){
        if(art==null)return;
        paint.setColor(Color.WHITE);panelArtwork.draw(c,art,viewport,paint);
        paint.setColor(0xff0a2436);c.drawRoundRect(x(68),y(524),x(625),y(553),5,5,paint);
        c.drawRoundRect(x(165),y(567),x(878),y(601),5,5,paint);
        paint.setColor(0xffe6f7ff);paint.setTypeface(Typeface.DEFAULT_BOLD);paint.setTextSize(area.width()*.034f);
        c.drawText("Canlı görsel analiz",x(94),y(545),paint);
        String value=reader.get().replace('\n',' ').trim();
        paint.setTypeface(Typeface.DEFAULT);paint.setTextSize(area.width()*.031f);
        value=TextUtils.ellipsize(value,new android.text.TextPaint(paint),x(861)-x(184),TextUtils.TruncateAt.END).toString();
        c.drawText(value,x(184),y(590),paint);
        if(isShown())postInvalidateDelayed(350);
    }
}
