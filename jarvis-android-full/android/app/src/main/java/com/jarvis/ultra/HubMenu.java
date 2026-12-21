package com.jarvis.ultra;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.function.Consumer;

/** Full-screen JARVIS command directory. No dialogs or thumbnail/gallery surfaces. */
final class HubMenu {
    private static final int BLUE=0xff0088c6, CYAN=0xff00d9ff, WHITE=0xffe6f7ff, DIM=0xff8aa9be;
    private static final int[] PRIMARY={5,7,6,8,9,11,12,13,14,10};
    private static final String[] PRIMARY_NAMES={"Telefon kontrolü","Uygulamalar","Sistem telemetrisi","Ekran & kamera",
        "Hafıza merkezi","Otomasyonlar","Güvenlik merkezi","Yapay zekâ bağlantısı","Ayarlar","Kendini geliştirme"};
    private static final String[] PRIMARY_HINTS={"Wi-Fi, fener, ses","Aç ve yönet","Pil, RAM, depolama","Tara ve incele",
        "Kayıtlar ve tercihler","Rutinler, adımlar","İzinler ve erişim","Motor ve sağlayıcı","Ses, görünüm, izinler","Tanılama ve sürümler"};
    private static final int[] PRIMARY_ICONS={14,16,1,13,2,3,5,12,14,4};
    private static final int[] ADVANCED={15,16,17,18,1};
    private static final String[] ADVANCED_NAMES={"Yüzen küre","Renk paleti","Alt navigasyon","Arayüz durumları","Açılış sekansı"};
    private static final String[] ADVANCED_HINTS={"Diğer uygulamalar üzerinde","Vurgu rengi","Hızlı sekmeler","Bağlantı, izin, hareket","Başlatma deneyimi"};
    private static final int[] ADVANCED_ICONS={4,13,16,1,3};
    private HubMenu(){}

    static View create(MainActivity app,Consumer<String> open,Runnable close){
        Hud h=new Hud(app);
        LinearLayout screen=h.stack();
        screen.setBackgroundColor(0xff02070d);
        screen.setContentDescription("JARVIS komuta merkezi menüsü");
        ScrollView scroll=new ScrollView(app);
        scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);
        screen.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout content=h.stack();
        content.setPadding(h.dp(15),h.dp(12),h.dp(15),h.dp(15));
        scroll.addView(content,new ScrollView.LayoutParams(-1,-2));

        LinearLayout bar=h.row();
        TextView identity=h.text("J.A.R.V.I.S.  /  ULTIMATE",12,DIM,true);
        identity.setLetterSpacing(.12f);
        bar.addView(identity,new LinearLayout.LayoutParams(0,-2,1));
        TextView back=h.action("Geri",false,close);
        back.setTextSize(12);back.setMinHeight(h.dp(48));
        back.setCompoundDrawables(new Glyph(10,h.dp(14),CYAN),null,null,null);
        back.setCompoundDrawablePadding(h.dp(5));
        bar.addView(back,new LinearLayout.LayoutParams(h.dp(69),-2));
        content.addView(bar);
        content.addView(hero(app,h),h.space(8));
        content.addView(h.action("JARVIS Master Core",true,()->open.accept("native:masterCore")),h.space(7));
        content.addView(h.action("Saha Merkezi · Arıza defteri",false,()->open.accept("native:fieldTickets")),h.space(7));
        content.addView(h.action("Redmi Test Merkezi",false,()->open.accept("native:redmiTests")),h.space(10));

        group(app,h,content,"01","MERKEZLER",PRIMARY,PRIMARY_NAMES,PRIMARY_HINTS,PRIMARY_ICONS,open);
        group(app,h,content,"02","GELİŞMİŞ",ADVANCED,ADVANCED_NAMES,ADVANCED_HINTS,ADVANCED_ICONS,open);
        content.addView(h.action("Diğer araçlar",false,()->open.accept("native:advancedTools")),h.space(8));

        LinearLayout nav=h.row();nav.setGravity(Gravity.BOTTOM);
        nav.setPadding(h.dp(5),h.dp(3),h.dp(5),h.dp(7));
        nav.setBackground(h.shape(0xff071827,0xff1b566f,16));
        String[] tabs={"Ana Ekran","Sohbet","JARVIS","Kontrol","Menü"};
        int[] icons={0,11,4,14,16};
        for(int i=0;i<tabs.length;i++){
            final String target=ReferenceNavigation.action(i);boolean core=i==2, selected=i==4;
            TextView t=h.text(tabs[i],core?12:10,selected||core?CYAN:WHITE,true);
            t.setGravity(Gravity.CENTER);t.setSingleLine();t.setFocusable(true);t.setSelected(selected);
            t.setCompoundDrawables(null,new Glyph(icons[i],h.dp(core?30:20),selected||core?CYAN:0xff90cce0),null,null);
            t.setCompoundDrawablePadding(h.dp(3));
            t.setPadding(0,h.dp(core?6:4),0,h.dp(3));
            if(core){
                t.setBackground(reactive(h,panel(h,0xff103347,0xff061526,CYAN,24)));
                t.setShadowLayer(h.dp(4),0,0,BLUE);
            }else t.setBackground(h.tap(selected?0xff102f40:0xff071827,selected?0xff1f6280:0,13));
            t.setOnClickListener(v->{if(target.equals("native:menu"))scroll.smoothScrollTo(0,0);else open.accept(target);});
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,h.dp(core?70:55),core?1.18f:1f);
            if(i>0)lp.leftMargin=h.dp(3);nav.addView(t,lp);
        }
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.leftMargin=h.dp(7);p.rightMargin=h.dp(7);p.bottomMargin=h.dp(5);screen.addView(nav,p);
        return screen;
    }

    private static View hero(MainActivity app,Hud h){
        FrameLayout frame=new FrameLayout(app);
        frame.setBackground(panel(h,0xff0d2a40,0xff050e19,0xff276786,20));
        frame.setClipToOutline(true);
        View art=new View(app){
            final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            final Path trace=new Path();
            Shader light; float x,y,r;
            final android.os.PowerManager power=app.getSystemService(android.os.PowerManager.class);
            long started=android.os.SystemClock.uptimeMillis(), lastPowerCheck;
            boolean powerSave;
            boolean motionEnabled(){
                return !app.getSharedPreferences("appearance",0).getBoolean("reduced",false)
                    &&android.animation.ValueAnimator.areAnimatorsEnabled();
            }
            @Override protected void onAttachedToWindow(){
                super.onAttachedToWindow();
                started=android.os.SystemClock.uptimeMillis();invalidate();
            }
            @Override protected void onWindowVisibilityChanged(int visibility){
                super.onWindowVisibilityChanged(visibility);
                if(visibility==View.VISIBLE)invalidate();
            }
            @Override protected void onSizeChanged(int w,int height,int oldW,int oldH){
                x=w*.84f;y=height*.51f;r=Math.max(1,height*.34f);
                light=new RadialGradient(x,y,r*1.55f,new int[]{0xff126c95,0xff0e314a,0x00061526},null,Shader.TileMode.CLAMP);
            }
            @Override protected void onDraw(Canvas c){
                long now=android.os.SystemClock.uptimeMillis();
                if(lastPowerCheck==0||now-lastPowerCheck>1000){
                    powerSave=power!=null&&power.isPowerSaveMode();
                    lastPowerCheck=now;
                }
                boolean moving=motionEnabled();
                float t=moving?((now-started)%360000L)/1000f:0;
                float pulse=moving?(float)(.5+.5*Math.sin(t*3.15)):0;
                p.setShader(light);p.setStyle(Paint.Style.FILL);p.setAlpha((int)(215+40*pulse));
                c.drawCircle(x,y,r*(1.55f+.07f*pulse),p);p.setShader(null);p.setAlpha(255);
                p.setColor(0xff143a50);p.setStrokeWidth(h.dp(1));
                for(int i=0;i<9;i++){float line=getHeight()*i/8f;c.drawLine(getWidth()*.48f,line,getWidth(),line,p);}
                p.setStyle(Paint.Style.STROKE);
                p.setColor(0xff2b7897);c.drawCircle(x,y,r*1.13f,p);
                p.setColor(CYAN);p.setStrokeWidth(h.dp(1.6f));
                float spin=(t*104)%360;
                c.drawArc(x-r,y-r,x+r,y+r,202+spin,84,false,p);
                c.drawArc(x-r,y-r,x+r,y+r,28+spin,62,false,p);
                float inner=r*.72f, counter=360-(t*156)%360;
                p.setColor(0xff63dfff);p.setStrokeWidth(h.dp(1.05f));
                c.drawArc(x-inner,y-inner,x+inner,y+inner,counter+142,61,false,p);
                c.drawArc(x-inner,y-inner,x+inner,y+inner,counter+318,39,false,p);
                if(moving&&!powerSave){
                    float outer=r*1.24f;
                    p.setColor(0xff397e9b);
                    c.drawArc(x-outer,y-outer,x+outer,y+outer,(t*58)%360+84,53,false,p);
                }
                p.setColor(0xff48a6c0);c.drawOval(x-r*.86f,y-r*.39f,x+r*.86f,y+r*.39f,p);
                c.drawOval(x-r*.39f,y-r*.86f,x+r*.39f,y+r*.86f,p);
                p.setColor(0xff83f1ff);p.setStrokeWidth(h.dp(1.5f));
                trace.reset();trace.moveTo(x-r*.54f,y);trace.lineTo(x-r*.27f,y);
                trace.lineTo(x-r*.13f,y-r*.26f);trace.lineTo(x+r*.12f,y+r*.28f);
                trace.lineTo(x+r*.23f,y);trace.lineTo(x+r*.54f,y);c.drawPath(trace,p);
                p.setStyle(Paint.Style.FILL);
                if(moving){
                    int sparks=powerSave?2:5;
                    for(int i=0;i<sparks;i++){
                        double a=t*(1.75+i*.26)+i*1.63;
                        float rr=r*(.81f+i*.081f);
                        p.setColor((i%2==0)?0xffbbf9ff:CYAN);
                        p.setAlpha(108+(int)(105*(.5+.5*Math.sin(t*3+i))));
                        float xx=x+(float)Math.cos(a)*rr, yy=y+(float)Math.sin(a)*rr;
                        c.drawCircle(xx,yy,h.dp(i==0?2:1),p);
                    }
                    p.setAlpha(255);
                    if(isAttachedToWindow()&&isShown()&&getWindowVisibility()==View.VISIBLE)
                        postInvalidateDelayed(powerSave?85:20);
                }
            }
        };
        frame.addView(art,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout copy=h.stack();copy.setPadding(h.dp(15),h.dp(15),h.dp(4),h.dp(14));
        copy.setGravity(Gravity.CENTER_VERTICAL);
        TextView label=h.text("KOMUTA AĞI   /   01",10,CYAN,true);label.setLetterSpacing(.19f);
        copy.addView(label);
        TextView title=h.text("Merkezler",27,WHITE,true);copy.addView(title,h.space(5));
        TextView info=h.text("Bir sistem seç ve yönet.",12,DIM,false);copy.addView(info,h.space(5));
        frame.addView(copy,new FrameLayout.LayoutParams(-1,h.dp(106)));
        frame.setMinimumHeight(h.dp(106));
        return frame;
    }

    private static void group(MainActivity app,Hud h,LinearLayout root,String id,String title,int[] pages,String[] labels,String[] descriptions,int[] icons,Consumer<String> open){
        TextView text=h.text(id+"   /   "+title,11,CYAN,true);text.setLetterSpacing(.14f);
        root.addView(text,h.space(15));
        for(int i=0;i<pages.length;i+=2){
            LinearLayout row=h.row();
            for(int j=i;j<i+2;j++){
                LinearLayout.LayoutParams cell=new LinearLayout.LayoutParams(0,h.dp(94),1);
                if(j>i)cell.leftMargin=h.dp(8);
                if(j>=pages.length){row.addView(new View(app),cell);break;}
                final int destination=pages[j];
                LinearLayout item=h.stack();
                item.setGravity(Gravity.CENTER_VERTICAL);
                item.setPadding(h.dp(11),h.dp(6),h.dp(8),h.dp(6));
                item.setBackground(reactive(h,panel(h,0xff0b283a,0xff061420,0xff21607b,13)));
                item.setFocusable(true);
                item.setContentDescription(labels[j]+". "+descriptions[j]);
                item.setOnClickListener(v->open.accept("page:"+destination));
                TextView icon=h.text("0"+destination,9,DIM,true);
                if(destination>9)icon.setText(Integer.toString(destination));
                icon.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
                icon.setCompoundDrawables(new Glyph(icons[j],h.dp(22),CYAN),null,null,null);
                item.addView(icon,new LinearLayout.LayoutParams(-1,h.dp(23)));
                TextView name=h.text(labels[j],14,WHITE,true);
                name.setMaxLines(2);item.addView(name,h.space(5));
                TextView description=h.text(descriptions[j],10,DIM,false);
                description.setSingleLine();description.setEllipsize(android.text.TextUtils.TruncateAt.END);
                item.addView(description,h.space(4));row.addView(item,cell);
            }
            root.addView(row,h.space(8));
        }
    }

    private static GradientDrawable panel(Hud h,int top,int bottom,int border,int radius){
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{top,bottom});
        d.setCornerRadius(h.dp(radius));d.setStroke(h.dp(1),border);return d;
    }
    private static RippleDrawable reactive(Hud h,GradientDrawable surface){
        return new RippleDrawable(ColorStateList.valueOf(0x5400d9ff),surface,null);
    }
}

