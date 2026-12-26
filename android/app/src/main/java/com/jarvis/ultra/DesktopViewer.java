package com.jarvis.ultra;

import android.app.*;
import android.graphics.*;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.function.Consumer;
import org.json.JSONObject;

final class DesktopViewer extends Dialog {
    private final StreamQuality quality=new StreamQuality();
    private boolean multi, cinema,pad;
    private float pointerX=.5f,pointerY=.5f;
    private TextView cursor;
    private LinearLayout inputTools;
    private EditText input;
    private TextView padToggle;
    private boolean scan,busyScan;
    private long lastScan;
    private com.google.mlkit.vision.text.TextRecognizer ocr;
    private float zoom=1f;
    private final Bridge link;
    private final ImageView screen;
    private final TextView status;
    private final ArrayBlockingQueue<String> events=new ArrayBlockingQueue<>(8);
    private volatile boolean running=true;
    private volatile boolean rendering;
    private boolean enabled;
    private String failure="";
    private int fps=-1;
    private volatile int target=60;
    private boolean firstFrame=true;
    private long started;
    private int frames;
    private long downloaded;
    private int kib;
    private boolean needsScan;

    DesktopViewer(Activity activity,Bridge channel,Consumer<String> finish){
        super(activity,android.R.style.Theme_Material_NoActionBar);
        link=channel;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE|WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        LinearLayout root=new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        Hud h=new Hud(activity);
        root.setBackgroundColor(Hud.INK);
        root.setOnApplyWindowInsetsListener((v,in)->{
            int bottom=in.getSystemWindowInsetBottom();
            if(android.os.Build.VERSION.SDK_INT>=30)
                bottom=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.ime()).bottom;
            v.setPadding(in.getSystemWindowInsetLeft(),in.getSystemWindowInsetTop(),in.getSystemWindowInsetRight(),bottom);
            return in;
        });
        status=h.text("PC   ·   Bağlanıyor…",12,Hud.CYAN,true);
        status.setGravity(Gravity.CENTER);
        status.setPadding(h.dp(10),h.dp(12),h.dp(10),h.dp(12));
        root.addView(status,new LinearLayout.LayoutParams(-1,-2));
        screen=new ImageView(activity);
        screen.setScaleType(ImageView.ScaleType.FIT_CENTER);
        screen.setContentDescription("Bilgisayar ekranı");
        screen.setBackgroundColor(0xff040a11);
        FrameLayout viewport=new FrameLayout(activity);
        viewport.addView(screen,new FrameLayout.LayoutParams(-1,-1));
        cursor=new TextView(activity);
        cursor.setText("⊕");cursor.setTextSize(24);cursor.setTextColor(Color.CYAN);
        cursor.setShadowLayer(5,1,1,Color.BLACK);cursor.setVisibility(View.GONE);
        viewport.addView(cursor,new FrameLayout.LayoutParams(-2,-2));
        root.addView(viewport,new LinearLayout.LayoutParams(-1,0,1));
        GestureDetector tap=new GestureDetector(activity,new GestureDetector.SimpleOnGestureListener(){
            public boolean onDown(MotionEvent e){return true;}
            public boolean onSingleTapUp(MotionEvent e){point(e,"click");return true;}
            public void onLongPress(MotionEvent e){point(e,"right");}
            public boolean onScroll(MotionEvent a,MotionEvent b,float dx,float dy){
                if(pad){
                    pointerX=Math.min(1f,Math.max(0f,pointerX-dx/Math.max(1,screen.getWidth())));
                    pointerY=Math.min(1f,Math.max(0f,pointerY-dy/Math.max(1,screen.getHeight())));
                    positionCursor();
                }
                if(events.isEmpty()&&enabled)point(b,"move");
                return true;
            }
        });
        ScaleGestureDetector pinch=new ScaleGestureDetector(activity,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
            public boolean onScale(ScaleGestureDetector detector){
                if(pad)return false;
                zoom=Math.max(1f,Math.min(4f,zoom*detector.getScaleFactor()));
                screen.setPivotX(detector.getFocusX());
                screen.setPivotY(detector.getFocusY());
                screen.setScaleX(zoom);screen.setScaleY(zoom);
                return true;
            }
        });
        pinch.setQuickScaleEnabled(false);
        screen.setOnTouchListener((v,e)->{
            if(cinema&&e.getActionMasked()==MotionEvent.ACTION_DOWN){
                cinema=false;
                for(int i=0;i<root.getChildCount();i++)root.getChildAt(i).setVisibility(View.VISIBLE);
                caption.setVisibility(scan?View.VISIBLE:View.GONE);
                getWindow().getDecorView().setSystemUiVisibility(0);
                multi=true;return true;
            }
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN)multi=false;
            if(!multi&&e.getPointerCount()>1){
                multi=true;
                MotionEvent cancel=MotionEvent.obtain(e);
                cancel.setAction(MotionEvent.ACTION_CANCEL);
                tap.onTouchEvent(cancel);cancel.recycle();
            }
            pinch.onTouchEvent(e);
            if(!multi)tap.onTouchEvent(e);
            return true;
        });
        caption=h.text("",15,Hud.WHITE,false);
        caption.setTextIsSelectable(true);
        caption.setMaxLines(3);caption.setVisibility(View.GONE);
        caption.setPadding(h.dp(12),h.dp(8),h.dp(12),h.dp(8));
        root.addView(caption,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout bar=h.stack();
        bar.setPadding(h.dp(10),0,h.dp(10),h.dp(10));
        ScrollView panel=new ScrollView(activity){
            @Override protected void onMeasure(int width,int height){
                int max=Math.max(h.dp(66),View.MeasureSpec.getSize(height)*2/3);
                super.onMeasure(width,View.MeasureSpec.makeMeasureSpec(max,View.MeasureSpec.AT_MOST));
            }
        };
        panel.addView(bar);
        root.addView(panel,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout extra=h.stack();
        extra.setVisibility(View.GONE);
        bar.addView(extra);
        LinearLayout sizes=h.stack();
        sizes.setVisibility(View.GONE);
        bar.addView(sizes);
        String[] choices={"Otomatik","480p","720p","1080p","1440p","2160p"};
        TextView resolution=h.action(choices[0],false,()->{
            extra.setVisibility(View.GONE);
            sizes.setVisibility(sizes.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE);
        });
        for(int start=0;start<choices.length;start+=3){
            LinearLayout line=h.row();
            TextView[] options=new TextView[3];
            for(int i=0;i<3;i++){
                int index=start+i;
                options[i]=h.action(choices[index],false,()->{
                    quality.select(index-1);resolution.setText(choices[index]);
                    sizes.setVisibility(View.GONE);
                });
            }
            h.split(line,options);sizes.addView(line,h.space(7));
        }
        TextView speed=h.action("60 FPS",false,()->{});
        speed.setContentDescription("Hedef 60 FPS");
        speed.setOnClickListener(v->{
            target=target==60?90:target==90?120:target==120?30:60;
            speed.setText(target+" FPS");speed.setContentDescription("Hedef "+target+" FPS");
            Toast.makeText(activity,"Hedef "+target+" FPS",Toast.LENGTH_SHORT).show();
        });
        TextView wide=h.action("Tam ekran",false,()->{
            cinema=true;
            status.setVisibility(View.GONE);
            panel.setVisibility(View.GONE);
            caption.setVisibility(View.GONE);
            getWindow().getDecorView().setSystemUiVisibility(5894);
        });
        TextView analyze=h.action("Kareyi incele",false,()->{
            if(!(screen.getDrawable() instanceof android.graphics.drawable.BitmapDrawable))return;
            Bitmap snapshot=((android.graphics.drawable.BitmapDrawable)screen.getDrawable()).getBitmap();
            new AlertDialog.Builder(activity).setTitle("Tek kareyi incele")
                .setMessage("Yalnızca bu karedeki metin ve nesneler telefonda işlenecek.")
                .setPositiveButton("İncele",(dialog,id)->{
                    new Thread(()->{
                        Bitmap small=Bitmap.createScaledBitmap(snapshot,Math.min(1024,snapshot.getWidth()),
                            Math.max(1,snapshot.getHeight()*Math.min(1024,snapshot.getWidth())/snapshot.getWidth()),true);
                        String answer=Photo.read(small);
                        activity.runOnUiThread(()->{
                            if(running&&isShowing()&&!activity.isFinishing())new AlertDialog.Builder(activity)
                                .setTitle("Cihazda görsel analizi").setMessage(answer).setPositiveButton("Kapat",null).show();
                        });
                    }).start();
                }).setNegativeButton("İptal",null).show();
        });
        TextView reset=h.action("Yakınlığı sıfırla",false,()->{zoom=1;screen.setScaleX(1);screen.setScaleY(1);});
        LinearLayout tools=h.row();
        h.split(tools,reset,analyze);
        extra.addView(tools,h.space(7));
        inputTools=h.stack();inputTools.setVisibility(View.GONE);
        extra.addView(inputTools);
        LinearLayout keyRow=h.row();
        padToggle=h.action("Dokunmatik yüzey",false,()->{});
        padToggle.setOnClickListener(v->{
            pad=!pad;zoom=1;screen.setScaleX(1);screen.setScaleY(1);
            cursor.setVisibility(pad?View.VISIBLE:View.GONE);
            padToggle.setText(pad?"Doğrudan dokun":"Dokunmatik yüzey");
            cursor.post(this::positionCursor);
        });
        inputTools.addView(padToggle,h.space(7));
        h.split(keyRow,h.action("Enter",false,()->queue("enter","",0,0)),h.action("Sil",false,()->queue("backspace","",0,0)),
                  h.action("↑",false,()->queue("up","",0,0)),h.action("↓",false,()->queue("down","",0,0)));
        inputTools.addView(keyRow,h.space(7));
        LinearLayout edit=h.row();
        input=new EditText(activity);
        input.setSingleLine();input.setTextColor(Hud.WHITE);input.setHintTextColor(Hud.SOFT);
        input.setBackground(h.shape(Hud.PANEL,Hud.EDGE,12));
        input.setPadding(h.dp(12),h.dp(8),h.dp(12),h.dp(8));
        input.setMinHeight(h.dp(48));
        input.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        input.setHint("PC’ye yaz");
        input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(128)});
        edit.addView(input,new LinearLayout.LayoutParams(0,-2,2));
        TextView send=h.action("Yaz",true,()->{
            if(input.length()>0 && queue("text",input.getText().toString(),0,0))input.setText("");
        });
        LinearLayout.LayoutParams sendParams=new LinearLayout.LayoutParams(0,-2,1);
        sendParams.leftMargin=h.dp(7);
        edit.addView(send,sendParams);
        inputTools.addView(edit,h.space(7));
        TextView reading=h.action("Canlı metin",false,()->{});
        reading.setOnClickListener(v->{
            scan=!scan;needsScan=scan;
            reading.setText(scan?"Okumayı durdur":"Canlı metin");
            reading.setTextColor(scan?Hud.CYAN:Hud.WHITE);
            caption.setVisibility(scan?View.VISIBLE:View.GONE);
            caption.setText(scan?"Yerel metin tanıma…":"");
            if(scan&&ocr==null)ocr=com.google.mlkit.vision.text.TextRecognition.getClient(com.google.mlkit.vision.text.latin.TextRecognizerOptions.DEFAULT_OPTIONS);
        });
        TextView toggle=h.action("Araçlar",false,()->{
            sizes.setVisibility(View.GONE);
            extra.setVisibility(extra.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE);
        });
        TextView finishView=h.action("Bitir",false,this::dismiss);
        finishView.setTextColor(Hud.RED);
        finishView.setBackground(h.tap(0xff341d2b,0xff734052,13));
        LinearLayout displayRow=h.row(),actions=h.row();
        h.split(displayRow,speed,resolution,wide);bar.addView(displayRow,h.space(7));
        h.split(actions,reading,toggle,finishView);bar.addView(actions,h.space(7));
        setContentView(root);
        setOnDismissListener(d->{
            running=false;
            if(ocr!=null)ocr.close();
            link.close();
            events.clear();
            screen.setImageDrawable(null);
            finish.accept(failure);
        });
        setOnShowListener(d->new Thread(()->stream(activity),"PC-view").start());
    }

    private TextView caption;
    private void positionCursor(){
        if(!pad||screen.getDrawable()==null)return;
        float[] p={pointerX*screen.getDrawable().getIntrinsicWidth(),pointerY*screen.getDrawable().getIntrinsicHeight()};
        screen.getImageMatrix().mapPoints(p);
        cursor.setX(p[0]-cursor.getWidth()/2f);
        cursor.setY(p[1]-cursor.getHeight()/2f);
    }

    private void point(MotionEvent event,String action){
        if(pad){queue(action,"",pointerX,pointerY);return;}
        if(screen.getDrawable()==null)return;
        Matrix inverse=new Matrix();
        if(!screen.getImageMatrix().invert(inverse))return;
        float[] p={event.getX(),event.getY()};
        inverse.mapPoints(p);
        float x=p[0]/screen.getDrawable().getIntrinsicWidth();
        float y=p[1]/screen.getDrawable().getIntrinsicHeight();
        if(x>=0&&x<=1&&y>=0&&y<=1)queue(action,"",x,y);
    }

    private boolean queue(String action,String value,float x,float y){
        if(!enabled){
            Toast.makeText(getContext(),"PC’de fare ve klavye iznini açın.",Toast.LENGTH_SHORT).show();
            return false;
        }
        try{
            synchronized(events){
                boolean offered=events.offer(new JSONObject().put("action",action).put("value",value)
                        .put("x",x).put("y",y).toString());
                events.notifyAll();
                return offered;
            }
        }catch(Exception e){return false;}
    }

    private void stream(Activity activity){
        started=SystemClock.elapsedRealtime();
        long deadline=System.nanoTime();
        Bitmap lastImage=null;
        int repeated=0;
        try{
            while(running){
                String action=events.poll();
                long begin=SystemClock.elapsedRealtime();
                int requested=quality.height();
                Picture picture=link.picture(action==null?"":action,requested);
                JSONObject result=picture.info;
                long latency=SystemClock.elapsedRealtime()-begin;
                if(result.optBoolean("restored")){
                    events.clear();
                    result.put("warning","Yeniden bağlandı. Bekleyen girdiler iptal edildi.");
                }
                if(result.has("error")){
                    failure=result.getString("error");
                    break;
                }
                if(!picture.unchanged){
                    BitmapFactory.Options bounds=new BitmapFactory.Options();
                    bounds.inJustDecodeBounds=true;
                    BitmapFactory.decodeByteArray(picture.data,picture.offset,picture.length,bounds);
                    if(bounds.outWidth<1||bounds.outWidth>3840||bounds.outHeight<1||bounds.outHeight>requested)
                        throw new java.io.IOException("Görüntü boyutu geçersiz.");
                    lastImage=BitmapFactory.decodeByteArray(picture.data,picture.offset,picture.length);
                    quality.sample(SystemClock.elapsedRealtime()-begin,target);
                    repeated=0;
                }else repeated++;
                if(lastImage==null)throw new java.io.IOException();
                Bitmap image=lastImage;
                while(rendering&&running)Thread.sleep(3);
                rendering=true;
                activity.runOnUiThread(()->{
                    if(!running)return;
                    if(!picture.unchanged){
                        screen.setImageBitmap(image);
                        if(pad)positionCursor();
                        if(scan)needsScan=true;
                    }
                    if(scan&&needsScan&&!busyScan&&SystemClock.elapsedRealtime()-lastScan>1500){
                        busyScan=true;needsScan=false;lastScan=SystemClock.elapsedRealtime();
                        ocr.process(com.google.mlkit.vision.common.InputImage.fromBitmap(image,0))
                            .addOnSuccessListener(t->{if(running&&scan)caption.setText(t.getText().isEmpty()?"Metin bulunamadı.":t.getText());})
                            .addOnCompleteListener(t->busyScan=false);
                    }
                    boolean changed=enabled!=result.optBoolean("control");
                    enabled=result.optBoolean("control");
                    if(changed){
                        inputTools.setVisibility(enabled?View.VISIBLE:View.GONE);
                        status.setTextColor(enabled?Hud.VIOLET:Hud.CYAN);
                        if(!enabled){
                            input.setText("");pad=false;cursor.setVisibility(View.GONE);
                            padToggle.setText("Dokunmatik yüzey");
                        }
                    }
                    if(!enabled)events.clear();
                    if(result.has("warning"))Toast.makeText(activity,result.optString("warning"),Toast.LENGTH_SHORT).show();
                    if(!picture.unchanged)frames++;
                    downloaded+=picture.received;
                    long elapsed=SystemClock.elapsedRealtime()-started;
                    if(elapsed>=1000){
                        fps=Math.round(frames*1000f/elapsed);
                        kib=Math.round(downloaded*1000f/(1024*elapsed));
                        downloaded=0;
                        frames=0;
                        started=SystemClock.elapsedRealtime();
                    }
                    if(firstFrame||changed||elapsed>=1000){
                        String pace=fps<0?"Bağlandı":fps==0?"Sabit görüntü":fps+" FPS";
                        status.setText((enabled?"KONTROL":"YALNIZ İZLEME")+"   ·   "+image.getHeight()+"p   ·   "+pace+
                                "   ·   "+latency+" ms"+(fps<0?"":"   ·   "+kib+" KiB/sn"));
                    }
                    firstFrame=false;
                    rendering=false;
                });
                long now=System.nanoTime();
                // Poll static screens less often. New input wakes the sender below.
                int rate=repeated>=15?Math.min(12,target):quality.rate(target);
                long period=1_000_000_000L/rate;
                deadline=Math.min(now+period,Math.max(now,deadline+period));
                long delay=deadline-now;
                if(delay>0){
                    synchronized(events){
                        if(events.isEmpty()&&running)events.wait(delay/1000000,(int)(delay%1000000));
                    }
                }
            }
        }catch(Exception e){
            if(running)failure="Görüntü kesildi. PC’de paylaşım iznini ve ağı kontrol edin.";
        }finally{
            link.close();
            activity.runOnUiThread(this::dismiss);
        }
    }
}
