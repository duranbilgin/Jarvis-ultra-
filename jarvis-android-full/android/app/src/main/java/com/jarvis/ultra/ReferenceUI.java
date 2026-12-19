package com.jarvis.ultra;

import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;

final class ReferenceUI {
    static final String[] TITLES={"Açılış","Ana kontrol","Enerji çekirdeği","Sohbet","Telefon kontrol merkezi",
        "Sistem telemetrisi","Uygulama yönetimi","Ekran analizi ve kamera","Hafıza merkezi","Kendini geliştirme",
        "Otomasyon merkezi","Güvenlik merkezi","Yapay zekâ bağlantıları","Ayarlar","Yüzen küre",
        "Renk paleti","Alt navigasyon","Arayüz durumları"};
    private final MainActivity app;
    private final FrameLayout host;
    private final View original;
    private final Consumer<String> perform;
    private final Function<String,String> read;
    private final android.util.LruCache<Integer,Bitmap> artwork=new android.util.LruCache<>(3);
    private Page visible;
    private View hub;
    private int current, returnPage=2;
    private boolean returnMenu;
    private float inputEnergy;
    private long lastSound;
    private String status="HAZIR", preview="HAZIR", transcript="";
    private final String[] modes={"HAZIR","DİNLİYOR","DÜŞÜNÜYOR","KONUŞUYOR","İŞLEM YAPIYOR","HATA","UYKU MODU","GÜNCELLENİYOR"};
    private final int[] colors={0xff00d9ff,0xff00ffaa,0xffa855f7,0xff007bff,0xffffaa00,0xffff334f,0xff193d85,0xffe6f7ff};
    ReferenceUI(MainActivity app,FrameLayout host,View original, Consumer<String> perform,Function<String,String> read){
        this.app=app;this.host=host;this.original=original;this.perform=perform;this.read=read;
    }
    boolean showing(){return visible!=null||hub!=null;}
    boolean back(){
        if(hub!=null){show(current>=2?current:2);return true;}
        if(showing()&&current==2)return false;
        if(showing()){show(2);return true;}return false;
    }
    int page(){return current;}
    void nativePanel(){
        if(!showing())return;
        returnPage=current==1?2:current;
        returnMenu=hub!=null;
        original.setVisibility(View.VISIBLE);
        replaceSurface(null,null);
        bars(false);
    }
    void returnToPage(){
        if(returnMenu){returnMenu=false;showMenu();}
        else show(returnPage);
    }
    private void replaceSurface(Page nextPage,View nextHub){
        View next=nextPage!=null?nextPage:nextHub;
        Page previous=visible;
        View previousHub=hub;
        visible=nextPage;
        hub=nextHub;
        if(next!=null){
            host.addView(next,new FrameLayout.LayoutParams(-1,-1));
            original.setVisibility(View.INVISIBLE);
        }
        if(previous!=null)host.removeView(previous);
        if(previousHub!=null)host.removeView(previousHub);
    }
    void showMenu(){
        if(hub!=null||app.isFinishing()||app.isDestroyed())return;
        if(!showing()&&current<2)current=2;
        View next=HubMenu.create(app,perform,()->show(current>=2?current:2));
        replaceSurface(null,next);
        bars(true);
    }
    void bars(boolean immersive){
        if(android.os.Build.VERSION.SDK_INT>=30){
            WindowInsetsController bars=app.getWindow().getInsetsController();
            if(bars!=null){
                bars.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                if(immersive)bars.hide(WindowInsets.Type.systemBars());else bars.show(WindowInsets.Type.systemBars());
            }
        }else app.getWindow().getDecorView().setSystemUiVisibility(immersive?5894:0);
    }
    void show(int page){
        if(page<1||page>18||app.isFinishing()||app.isDestroyed())return;
        Bitmap b=artwork.get(page);
        if(b==null)try(InputStream f=app.getAssets().open(String.format(Locale.ROOT,"refs/%02d.webp",page))){
            b=BitmapFactory.decodeStream(f);
            if(b!=null)artwork.put(page,b);
        }catch(Exception ignored){}
        if(b==null){Toast.makeText(app,"Tasarım yüklenemedi.",Toast.LENGTH_SHORT).show();return;}
        current=page;
        replaceSurface(new Page(page,b),null);
        bars(true);
    }
    void refresh(){if(visible!=null){visible.refreshChat();visible.invalidate();}}
    void transcript(String value){transcript=value;if(visible!=null)visible.refreshChat();}
    void status(String value){status=value;refresh();}
    void sound(float rmsDb){
        inputEnergy=Math.max(0f,Math.min(1f,(rmsDb+2f)/13f));
        lastSound=SystemClock.uptimeMillis();
        if(visible!=null&&current==2&&!visible.lowMotion())visible.invalidate();
    }
    void preview(int index){if(index>=0&&index<modes.length){preview=modes[index];refresh();}}

    final class Page extends android.view.ViewGroup {
        private final int number;
        private final Bitmap bitmap;
        private final RectF art=new RectF();
        private final PanelArtwork panelArtwork=new PanelArtwork();
        private PanelViewport viewport;
        private final AnimatedCoreLayer liveCore=new AnimatedCoreLayer();
        private final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        private final ArrayList<Spot> children=new ArrayList<>();
        private final ArrayList<Spot> fields=new ArrayList<>();
        private long start=SystemClock.uptimeMillis(), previousRefresh, previousPowerCheck;
        private boolean powerSave;
        private LinearLayout messages;
        private ScrollView scrolling;
        private String shownLog;
        private final java.util.Map<String,String> live=new java.util.HashMap<>();
        Page(int number,Bitmap bitmap){
            super(app);this.number=number;this.bitmap=bitmap;
            setWillNotDraw(false);setBackgroundColor(0xff02070d);
            setContentDescription(TITLES[number-1]);
            setClipChildren(true);
            switch(number){
                case 1:data(105,91,895,111,"startupTitle");
                    String[] checks={"startupEngine","startupSpeech","startupMic","startupMemory","startupControl"};
                    for(int i=0;i<checks.length;i++)data(171,514+43*i,865,547+43*i,checks[i]);
                    data(76,854,927,895,"startupReady");
                    tap("Ana kontrol ekranını aç",30,850,970,985,"page:2");break;
                case 2:
                    data(23,3,360,29,"homeClock");data(745,3,974,28,"homeBattery");
                    data(246,82,473,110,"homeLink");data(553,82,764,110,"homeModel");
                    data(145,500,881,542,"homeState");
                    data(223,585,940,620,"homeCommand");data(223,641,940,674,"homeReply");
                    tap("Ayarlar",877,30,992,91,"page:14");
                    tap("Klavye",25,698,247,781,"native:compose");
                    tap("Kamera",259,698,492,781,"native:camera");
                    tap("Ekran analizi",503,698,732,781,"page:8");
                    tap("Geçmiş",747,698,978,781,"native:history");
                    tap("Mikrofon",196,799,808,887,"native:mic");break;
                case 3:
                    data(322,32,688,49,"coreTitle");data(145,331,856,367,"coreMode");
                    for(int i=0;i<8;i++){int x=i%2==0?12:510,y=419+(i/2)*110;
                        tap(modes[i],x,y,x+478,y+102,"preview:"+i);}
                    break;
                case 4:
                    data(621,25,830,56,"homeLink");data(373,692,631,711,"chatStatus");
                    makeChat();
                    tap("Sohbet geçmişi",875,5,994,80,"native:history");
                    tap("Son komutu düzenle",744,640,978,680,"native:reply:4");
                    tap("Dinle",22,720,238,770,"native:reply:0");tap("Kopyala",250,720,487,770,"native:reply:1");
                    tap("Paylaş",498,720,726,770,"native:reply:2");tap("Yeniden yanıtla",741,720,985,770,"native:reply:3");
                    tap("Dosya ekle",22,793,109,850,"native:document");tap("Kamera",110,793,188,850,"native:camera");
                    tap("Mesaj veya komut yaz",191,793,852,850,"native:compose");tap("Mikrofon",864,790,994,852,"native:mic");break;
            }
            if(number>=5&&number<=8)RefDevice.bind(this,number);
            if(number>=9&&number<=14)RefCenters.bind(this,number);
            if(number>=15)RefExtras.bind(this,number);
            if(number>=2&&number<=14){
                int y=number==2?898:number==3?884:number==4?867:number==10?851:number==11?897:876;
                nav(y,995);
            }
        }
        void nav(int y1,int y2){
            String[] labels={"Ana ekran","Sohbet","Enerji çekirdeği","Kontrol","Menü"};
            for(int i=0;i<5;i++)tap(labels[i],2+i*199,y1,200+i*199,y2,ReferenceNavigation.action(i));
        }
        private final class Spot{
            final int l,t,r,b; final String key; final View view;
            Spot(int l,int t,int r,int b,String key,View view){this.l=l;this.t=t;this.r=r;this.b=b;this.key=key;this.view=view;}
        }
        void tap(String label,int x1,int y1,int x2,int y2,String action){
            View target=new View(app);
            target.setContentDescription(label);target.setFocusable(true);
            target.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            target.setBackground(new RippleDrawable(ColorStateList.valueOf(0x5500d9ff),null,new ColorDrawable(0xffffffff)));
            target.setOnClickListener(v->{v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);perform.accept(action);invalidate();});
            addView(target);children.add(new Spot(x1,y1,x2,y2,action,target));
        }
        void data(int x1,int y1,int x2,int y2,String key){fields.add(new Spot(x1,y1,x2,y2,key,null));}
        void makeChat(){
            scrolling=new ScrollView(app);scrolling.setFillViewport(false);scrolling.setBackgroundColor(0xf205111e);
            messages=new LinearLayout(app);messages.setOrientation(LinearLayout.VERTICAL);
            messages.setPadding(app.referenceDp(8),app.referenceDp(6),app.referenceDp(8),app.referenceDp(6));
            scrolling.addView(messages,new ScrollView.LayoutParams(-1,-2));addView(scrolling);
            children.add(new Spot(20,100,980,651,"chat",scrolling));refreshChat();
        }
        void refreshChat(){
            if(messages==null||transcript.equals(shownLog))return;
            shownLog=transcript;
            messages.removeAllViews();
            String[] lines=shownLog.split("\n");
            int begin=Math.max(0,lines.length-28);
            StringBuilder text=new StringBuilder();
            boolean user=false;
            for(int i=begin;i<lines.length;i++){
                String line=lines[i].trim();
                if(line.isEmpty())continue;
                boolean fromUser=line.matches("^Siz\\s*[·•].*");
                boolean newBubble=fromUser||line.matches("^(JARVIS|Yerel model|Çevrimiçi|Görsel|Çeviri)\\s*[·•].*");
                if(newBubble&&text.length()>0){bubble(text.toString(),user);text.setLength(0);}
                if(text.length()==0)user=fromUser;
                if(text.length()>0)text.append('\n');
                text.append(line.replaceFirst("^(Siz|JARVIS|Yerel model|Çevrimiçi|Görsel|Çeviri)\\s*[·•]\\s*",""));
            }
            if(text.length()>0)bubble(text.toString(),user);
            scrolling.post(()->scrolling.fullScroll(View.FOCUS_DOWN));
        }
        private void bubble(String line,boolean user){
            TextView bubble=new TextView(app);
            bubble.setText(line);bubble.setTextColor(0xffe6f7ff);bubble.setTextSize(14);
            bubble.setTextIsSelectable(true);
            android.graphics.drawable.GradientDrawable frame=new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                user?new int[]{0xff153f60,0xff0a203d}:new int[]{0xff102d43,0xff091725});
            frame.setCornerRadius(app.referenceDp(12));frame.setStroke(app.referenceDp(1),user?0xff329ce4:0xff1b6077);
            bubble.setBackground(frame); int pad=app.referenceDp(10);bubble.setPadding(pad,pad,pad,pad);
            bubble.setMaxWidth((int)(getResources().getDisplayMetrics().widthPixels*.82f));
            LinearLayout.LayoutParams item=new LinearLayout.LayoutParams(-2,-2);
            item.gravity=user?Gravity.END:Gravity.START;item.bottomMargin=app.referenceDp(12);
            messages.addView(bubble,item);
        }
        @Override protected void onMeasure(int w,int h){
            int width=MeasureSpec.getSize(w),height=MeasureSpec.getSize(h);
            setMeasuredDimension(width,height);
            viewport=new PanelViewport(number,bitmap.getWidth(),bitmap.getHeight(),width,height);
            art.set(viewport.x(0),viewport.y(0),viewport.x(1000),viewport.y(1000));
            for(Spot s:children)s.view.measure(MeasureSpec.makeMeasureSpec(Math.max(0,Math.round(x(s.r))-Math.round(x(s.l))),MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(Math.max(0,Math.round(y(s.b))-Math.round(y(s.t))),MeasureSpec.EXACTLY));
        }
        private float x(int p){return viewport==null?0:viewport.x(p);}
        private float y(int p){return viewport==null?0:viewport.y(p);}
        @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
            for(Spot s:children){int a=Math.round(x(s.l)),z=Math.round(y(s.t));s.view.layout(a,z,a+s.view.getMeasuredWidth(),z+s.view.getMeasuredHeight());}
        }
        private boolean lowMotion(){
            return app.getSharedPreferences("appearance",0).getBoolean("reduced",false)
                ||!android.animation.ValueAnimator.areAnimatorsEnabled();
        }
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);
            long now=SystemClock.uptimeMillis();
            brush.setColor(Color.WHITE);brush.setAlpha(255);brush.setShader(null);brush.setStyle(Paint.Style.FILL);
            panelArtwork.draw(c,bitmap,viewport,brush);
            boolean reduced=lowMotion();
            if(previousPowerCheck==0||now-previousPowerCheck>=1000){
                android.os.PowerManager power=app.getSystemService(android.os.PowerManager.class);
                powerSave=power!=null&&power.isPowerSaveMode();
                previousPowerCheck=now;
            }
            if(number==2||number==3){
                String mode=number==3?preview:status;
                int state=mode.equals("İŞLİYOR")||mode.equals("OKUYOR")?4:mode.equals("ÇÖZÜMLÜYOR")?2:0;
                for(int i=1;i<modes.length;i++)if(mode.equals(modes[i]))state=i;
                if(state!=0){
                    float cy=y(number==2?270:182);
                    float rad=art.width()*.42f;
                    brush.setShader(new RadialGradient(x(500),cy,rad,new int[]{(colors[state]&0x00ffffff)|0x67000000,0x00000000},null,Shader.TileMode.CLAMP));
                    c.drawCircle(x(500),cy,rad,brush);brush.setShader(null);
                }
                if(!reduced){
                    int energy=state==0?app.getSharedPreferences("appearance",0).getInt("accent",colors[0]):colors[state];
                    c.save();c.clipRect(art);
                    liveCore.draw(c,x(500),y(number==2?275:186),art.width()*(number==2?.30f:.238f),energy,state,now-start,powerSave);
                    if(number==2&&(state==1||state==3))animateWave(c,now,state);
                    c.restore();
                    brush.setStyle(Paint.Style.FILL);brush.setAlpha(255);
                }
                if(number==3&&state!=0){
                    brush.setColor(colors[state]);brush.setAlpha(65);
                    int l=state%2==0?13:510,t=419+(state/2)*110;
                    c.drawRoundRect(x(l),y(t),x(l+478),y(t+102),9,9,brush);
                }
            }
            if(now-previousRefresh>1000){live.clear();previousRefresh=now;}
            for(Spot field:fields){
                String value=field.key.equals("coreMode")?(preview.equals("HAZIR")?"EMRİNİZDEYİM":preview):
                    field.key.equals("chatStatus")?status:live.computeIfAbsent(field.key,k->{String v=read.apply(k);return v==null?"—":v;});
                if(value==null)value="—";
                paintField(c,field,value);
            }
            if(number==1&&now-start<1850&&!reduced){
                long phase=now-start;
                if(phase>100){
                    c.save();c.clipRect(art);
                    liveCore.draw(c,x(500),y(283),art.width()*.30f*(.68f+.32f*Math.min(1f,phase/550f)),
                        colors[0],2,phase,powerSave);
                    c.restore();
                }
                startup(c,phase);
            }
            boolean animating=number==2||number==3||(number==1&&now-start<1850);
            if(isShown()&&getWindowVisibility()==View.VISIBLE)
                postInvalidateDelayed(animating?OrbitMotion.delay(reduced,powerSave):1000);
        }
        @Override protected void dispatchDraw(Canvas c){
            super.dispatchDraw(c);
            long elapsed=SystemClock.uptimeMillis()-start;
            if(number==1||elapsed>=180||lowMotion()||powerSave)return;
            float progress=elapsed/180f;
            brush.setStyle(Paint.Style.FILL);
            brush.setColor(0xff6deaff);
            brush.setAlpha((int)(46*(1-progress)));
            float line=art.top+art.height()*progress;
            c.drawRect(art.left,line,art.right,Math.min(art.bottom,line+app.referenceDp(1)),brush);
            brush.setAlpha(255);
            if(isShown()&&getWindowVisibility()==View.VISIBLE)postInvalidateOnAnimation();
        }
        private void animateWave(Canvas c,long now,int state){
            float strength=state==1?(now-lastSound<420?inputEnergy:0f):
                .31f+.26f*(float)Math.abs(Math.sin(now/155d));
            if(strength<.03f)return;
            brush.setColor(colors[state]);brush.setAlpha(155);
            brush.setStrokeWidth(Math.max(1f,art.width()*.0022f));
            brush.setStrokeCap(Paint.Cap.ROUND);
            for(int i=-18;i<=18;i++){
                float envelope=1-Math.abs(i)/19f;
                float deviation=(float)Math.abs(Math.sin(i*.84+now/82d));
                float h=art.height()*.023f*strength*envelope*(.2f+.8f*deviation);
                float xx=x(500+i*19), yy=y(472);
                c.drawLine(xx,yy-h,xx,yy+h,brush);
            }
            brush.setStrokeCap(Paint.Cap.BUTT);brush.setAlpha(255);
        }
        private void paintField(Canvas c,Spot s,String value){
            float l=x(s.l),t=y(s.t),r=x(s.r),b=y(s.b);
            brush.setShader(new LinearGradient(l,t,r,b,0xff0b2336,0xff061321,Shader.TileMode.CLAMP));
            brush.setStyle(Paint.Style.FILL);brush.setAlpha(255);
            c.drawRoundRect(l,t,r,b,Math.max(1f,(b-t)*.16f),Math.max(1f,(b-t)*.16f),brush);brush.setShader(null);
            if(value.isEmpty())return;
            brush.setColor(0xffe6f7ff);brush.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
            brush.setTextSize(Math.min((b-t)*.70f,art.width()*(s.key.equals("homeState")||s.key.equals("coreMode")?.06f:.038f)));
            android.text.TextPaint tp=new android.text.TextPaint(brush);
            value=TextUtils.ellipsize(value,tp,Math.max(0,r-l-5),TextUtils.TruncateAt.END).toString();
            float yy=(t+b-brush.ascent()-brush.descent())*.5f;
            c.drawText(value,l+(r-l-brush.measureText(value))*.5f,yy,brush);
        }
        private void startup(Canvas c,long elapsed){
            int percent=Math.min(100,(int)(elapsed/18.5f));
            if(elapsed<430){
                brush.setColor(0xff02070d);brush.setAlpha(255-(int)(elapsed/430f*255));c.drawRect(art,brush);
            }
            if(percent<100){
                float fill=x(83)+(x(790)-x(83))*percent/100;
                brush.setColor(0xff071827);c.drawRect(fill,y(808),x(799),y(825),brush);
                Spot info=new Spot(805,800,964,832,"percent",null);paintField(c,info,"%"+percent);
                paintField(c,new Spot(79,855,922,902,"startup",null),"SİSTEM BAŞLATILIYOR");
                int pass=percent/16;
                for(int i=pass;i<6;i++){
                    brush.setColor(0xff02070d);brush.setAlpha(170);
                    c.drawRect(x(159),y(503+i*43),x(232),y(539+i*43),brush);
                }
            }
        }
        @Override protected void onAttachedToWindow(){super.onAttachedToWindow();if(number==1)postDelayed(()->{
            if(visible==this){perform.accept("page:2");perform.accept("native:greet");}
        },app.getSharedPreferences("appearance",0).getBoolean("reduced",false)?850:2150);}
    }
}
