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
        root.addView(screen,new LinearLayout.LayoutParams(-1,0,1));
        GestureDetector tap=new GestureDetector(activity,new GestureDetector.SimpleOnGestureListener(){
            public boolean onDown(MotionEvent e){return true;}
            public boolean onSingleTapUp(MotionEvent e){point(e,"click");return true;}
            public void onLongPress(MotionEvent e){point(e,"right");}
            public boolean onScroll(MotionEvent a,MotionEvent b,float dx,float dy){
                if(events.isEmpty())point(b,"move");
                return true;
            }
        });
        screen.setOnTouchListener((v,e)->tap.onTouchEvent(e));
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
        add(keys,"Enter",()->queue("enter","",0,0));
        add(keys,"Sil",()->queue("backspace","",0,0));
        add(keys,"↑",()->queue("up","",0,0));
        add(keys,"↓",()->queue("down","",0,0));
        bar.addView(keys);
        root.addView(bar);
        setContentView(root);
        setOnDismissListener(d->{
            running=false;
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

    private void point(MotionEvent event,String action){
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
                JSONObject result=link.frame(action==null?"":action);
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
                    if(firstFrame||changed||elapsed>=1000)status.setText((enabled?"KONTROL • Dokun / basılı tut":"YALNIZ İZLEME")+"  •  "+(fps<0?"…":fps)+" FPS");
                    firstFrame=false;
                    rendering=false;
                });
                long now=System.nanoTime();
                deadline=Math.max(now,deadline+1_000_000_000L/target);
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
