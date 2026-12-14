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

    DesktopViewer(Activity activity,Bridge channel,Consumer<String> finish){
        super(activity,android.R.style.Theme_Material_NoActionBar);
        link=channel;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE|WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        LinearLayout root=new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(4,15,27));
        status=new TextView(activity);
        status.setTextColor(Color.CYAN);
        status.setGravity(Gravity.CENTER);
        status.setText("PC • Bağlanıyor…");
        root.addView(status);
        screen=new ImageView(activity);
        screen.setScaleType(ImageView.ScaleType.FIT_CENTER);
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
        LinearLayout row=new LinearLayout(activity);
        EditText input=new EditText(activity);
        input.setSingleLine();
        input.setHint("PC’ye yaz");
        input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(128)});
        row.addView(input,new LinearLayout.LayoutParams(0,-2,1));
        add(row,"Yaz",()->{
            if(input.length()>0 && queue("text",input.getText().toString(),0,0))input.setText("");
        });
        add(row,"Bitir",this::dismiss);
        root.addView(row);
        HorizontalScrollView bar=new HorizontalScrollView(activity);
        LinearLayout keys=new LinearLayout(activity);
        Button speed=new Button(activity);
        speed.setText("Hedef 60 FPS");
        speed.setOnClickListener(v->{
            target=target==60?90:target==90?120:target==120?30:60;
            speed.setText("Hedef "+target+" FPS");
        });
        keys.addView(speed);
        Button resolution=new Button(activity);
        resolution.setText("Otomatik");
        resolution.setOnClickListener(v->{
            String[] options={"Otomatik","480p","720p","1080p","1440p","2160p"};
            new AlertDialog.Builder(activity).setTitle("Görüntü üst sınırı").setItems(options,(d,i)->{
                quality.select(i-1);resolution.setText(options[i]);
            }).show();
        });
        keys.addView(resolution);
        add(keys,"1×",()->{zoom=1;screen.setScaleX(1);screen.setScaleY(1);});
        add(keys,"Tam ekran",()->{
            cinema=!cinema;
            status.setVisibility(cinema?View.GONE:View.VISIBLE);
            row.setVisibility(cinema?View.GONE:View.VISIBLE);
            bar.setVisibility(cinema?View.GONE:View.VISIBLE);
            getWindow().getDecorView().setSystemUiVisibility(cinema?5894:0);
        });
        add(keys,"Ekranı yorumla",()->{
            if(!(screen.getDrawable() instanceof android.graphics.drawable.BitmapDrawable))return;
            Bitmap snapshot=((android.graphics.drawable.BitmapDrawable)screen.getDrawable()).getBitmap();
            new AlertDialog.Builder(activity).setTitle("Tek kareyi incele")
                .setMessage("Ekrandaki bilgiler telefondaki yerel Ollama görsel modeline gönderilecek.")
                .setPositiveButton("İncele",(dialog,id)->{
                    new Thread(()->{
                        Bitmap small=Bitmap.createScaledBitmap(snapshot,Math.min(1024,snapshot.getWidth()),
                            Math.max(1,snapshot.getHeight()*Math.min(1024,snapshot.getWidth())/snapshot.getWidth()),true);
                        String answer=Photo.read(small);
                        activity.runOnUiThread(()->{
                            if(running&&isShowing()&&!activity.isFinishing())new AlertDialog.Builder(activity)
                                .setTitle("Yerel görsel model").setMessage(answer).setPositiveButton("Kapat",null).show();
                        });
                    }).start();
                }).setNegativeButton("İptal",null).show();
        });
        Button padToggle=new Button(activity);
        padToggle.setText("Dokunmatik yüzey");
        padToggle.setOnClickListener(v->{
            pad=!pad;zoom=1;screen.setScaleX(1);screen.setScaleY(1);
            cursor.setVisibility(pad?View.VISIBLE:View.GONE);
            padToggle.setText(pad?"Doğrudan dokun":"Dokunmatik yüzey");
            cursor.post(this::positionCursor);
        });
        keys.addView(padToggle);
        caption=new TextView(activity);
        caption.setTextColor(Color.WHITE);caption.setMaxLines(3);caption.setVisibility(View.GONE);
        root.addView(caption);
        Button reading=new Button(activity);
        reading.setText("Canlı metin");
        reading.setOnClickListener(v->{
            scan=!scan;
            reading.setText(scan?"Okumayı durdur":"Canlı metin");
            caption.setVisibility(scan?View.VISIBLE:View.GONE);
            caption.setText(scan?"Yerel metin tanıma…":"");
            if(scan&&ocr==null)ocr=com.google.mlkit.vision.text.TextRecognition.getClient(com.google.mlkit.vision.text.latin.TextRecognizerOptions.DEFAULT_OPTIONS);
        });
        keys.addView(reading);

        add(keys,"Enter",()->queue("enter","",0,0));
        add(keys,"Sil",()->queue("backspace","",0,0));
        add(keys,"↑",()->queue("up","",0,0));
        add(keys,"↓",()->queue("down","",0,0));
        bar.addView(keys);
        root.addView(bar);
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

    private void add(LinearLayout row,String title,Runnable task){
        Button button=new Button(getContext());
        button.setText(title);
        button.setOnClickListener(v->task.run());
        row.addView(button);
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
            return events.offer(new JSONObject().put("action",action).put("value",value)
                    .put("x",x).put("y",y).toString());
        }catch(Exception e){return false;}
    }

    private void stream(Activity activity){
        started=SystemClock.elapsedRealtime();
        long deadline=System.nanoTime();
        try{
            while(running){
                String action=events.poll();
                long begin=SystemClock.elapsedRealtime();
                JSONObject result=link.frame(action==null?"":action,quality.height());
                long latency=SystemClock.elapsedRealtime()-begin;
                quality.sample(latency,target);
                if(result.optBoolean("restored")){
                    events.clear();
                    result.put("warning","Yeniden bağlandı. Bekleyen girdiler iptal edildi.");
                }
                if(result.has("error")){
                    failure=result.getString("error");
                    break;
                }
                byte[] data=android.util.Base64.decode(result.getString("jpeg"),2);
                Bitmap image=BitmapFactory.decodeByteArray(data,0,data.length);
                if(image==null)throw new java.io.IOException();
                while(rendering&&running)Thread.sleep(3);
                rendering=true;
                activity.runOnUiThread(()->{
                    if(!running)return;
                    screen.setImageBitmap(image);
                    if(pad)positionCursor();
                    if(scan&&!busyScan&&SystemClock.elapsedRealtime()-lastScan>1500){
                        busyScan=true;lastScan=SystemClock.elapsedRealtime();
                        ocr.process(com.google.mlkit.vision.common.InputImage.fromBitmap(image,0))
                            .addOnSuccessListener(t->{if(running&&scan)caption.setText(t.getText().isEmpty()?"Metin bulunamadı.":t.getText());})
                            .addOnCompleteListener(t->busyScan=false);
                    }
                    boolean changed=enabled!=result.optBoolean("control");
                    enabled=result.optBoolean("control");
                    if(!enabled)events.clear();
                    if(result.has("warning"))Toast.makeText(activity,result.optString("warning"),Toast.LENGTH_SHORT).show();
                    frames++;
                    long elapsed=SystemClock.elapsedRealtime()-started;
                    if(elapsed>=1000){
                        fps=Math.round(frames*1000f/elapsed);
                        frames=0;
                        started=SystemClock.elapsedRealtime();
                    }
                    if(firstFrame||changed||elapsed>=1000)status.setText((enabled?"KONTROL • Dokun / basılı tut":"YALNIZ İZLEME")+"  •  "+(fps<0?"…":fps)+" FPS • "+latency+" ms • "+image.getHeight()+"p");
                    firstFrame=false;
                    rendering=false;
                });
                long now=System.nanoTime();
                deadline=Math.max(now,deadline+1_000_000_000L/quality.rate(target));
                long delay=deadline-now;
                if(delay>0)Thread.sleep(delay/1000000,(int)(delay%1000000));
            }
        }catch(Exception e){
            if(running)failure="Görüntü kesildi. PC’de paylaşım iznini ve ağı kontrol edin.";
        }finally{
            link.close();
            activity.runOnUiThread(this::dismiss);
        }
    }
}
