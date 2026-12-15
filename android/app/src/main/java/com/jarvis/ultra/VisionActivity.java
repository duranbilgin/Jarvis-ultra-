package com.jarvis.ultra;

import android.os.Bundle;
import android.os.SystemClock;
import android.widget.*;
import androidx.activity.ComponentActivity;
import androidx.camera.core.ImageProxy;
import androidx.camera.view.*;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.label.*;
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions;
import com.google.mlkit.vision.text.*;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

public final class VisionActivity extends ComponentActivity {
    private final ImageLabeler labels=ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS);
    private final TextRecognizer reader=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
    private boolean text=true,paused;
    private long last;
    private TextView result,send,translate;
    private String lastValue="";
    private void output(String text){
        lastValue=text;result.setText(text.isEmpty()?"Okunabilir metin veya etiket bulunamadı.":text);
        translate.setEnabled(!text.isEmpty()&&this.text);translate.setAlpha(translate.isEnabled()?1:.45f);
        send.setEnabled(!text.isEmpty());send.setAlpha(text.isEmpty()?.45f:1);
    }
    private LifecycleCameraController camera;
    private int scanMode;
    private final java.util.concurrent.ExecutorService scanner=java.util.concurrent.Executors.newSingleThreadExecutor();
    private volatile boolean closing;
    private void scan(ImageProxy frame){
        try{
            long now=SystemClock.elapsedRealtime();
            if(closing||now-last<235)return;
            last=now;
            ImageProxy.PlaneProxy plane=frame.getPlanes()[0];
            String value=QrReader.frame(plane.getBuffer(),frame.getWidth(),frame.getHeight(),
                plane.getRowStride(),plane.getPixelStride(),scanMode);
            if(value==null)return;
            runOnUiThread(()->{
                if(closing||isDestroyed()||isFinishing()||
                   !getLifecycle().getCurrentState().isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED))return;
                closing=true;
                setResult(RESULT_OK,new android.content.Intent().putExtra("code",value));
                finish();
            });
        }catch(RuntimeException ignored){}finally{frame.close();}
    }

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        Hud h=new Hud(this);
        root.setBackgroundColor(Hud.INK);
        root.setOnApplyWindowInsetsListener((v,in)->{
            int gap=h.dp(10);
            v.setPadding(in.getSystemWindowInsetLeft()+gap,in.getSystemWindowInsetTop()+gap,
                in.getSystemWindowInsetRight()+gap,in.getSystemWindowInsetBottom()+gap);
            return in;
        });
        TextView title=h.text("JARVIS   /   KAMERA",13,Hud.CYAN,true);
        title.setLetterSpacing(.12f);title.setPadding(h.dp(4),0,0,h.dp(10));root.addView(title);
        PreviewView preview=new PreviewView(this);
        root.addView(preview,new LinearLayout.LayoutParams(-1,0,1));
        result=new TextView(this);
        result.setTextColor(0xff80ecff);result.setTextSize(16);
        result.setMinLines(3);result.setMaxLines(6);result.setPadding(28,20,28,20);
        result.setText("Kamera başlatılıyor…");
        result.setTextIsSelectable(true);
        root.addView(result);
        LinearLayout controls=h.row();
        TextView mode=h.action("Nesneler",false,()->{}),hold=h.action("Dondur",false,()->{});
        h.split(controls,mode,hold,h.action("Kapat",false,this::finish));
        mode.setOnClickListener(v->{text=!text;mode.setText(text?"Nesneler":"Metin");paused=false;hold.setText("Dondur");output("");});
        hold.setOnClickListener(v->{paused=!paused;hold.setText(paused?"Devam":"Dondur");});
        root.addView(controls);
        LinearLayout use=h.row();
        translate=h.action("Türkçeye çevir",false,()->finishWithResult(true));
        send=h.action("Sohbete ekle",true,()->finishWithResult(false));
        h.split(use,translate,send);root.addView(use,h.space(7));
        send.setEnabled(false);send.setAlpha(.45f);translate.setEnabled(false);translate.setAlpha(.45f);
        root.getViewTreeObserver().addOnGlobalLayoutListener(()->{
            boolean compact=root.getHeight()<h.dp(460);
            title.setVisibility(compact?android.view.View.GONE:android.view.View.VISIBLE);
            if(result.getMinLines()!=(compact?1:3)){
                result.setMinLines(compact?1:3);result.setMaxLines(compact?2:6);
            }
        });
        scanMode=getIntent().getIntExtra("scan",0);
        if(scanMode!=0){
            title.setText("JARVIS   /   QR");
            result.setText(scanMode==QrReader.PAIR?"Bilgisayarda Telefonum → QR göster’i seç. Kodu kameraya ortala.":
                "Demirbaş etiketindeki QR kodunu kameraya ortala.");
            result.setTextIsSelectable(false);
            controls.removeAllViews();
            h.split(controls,h.action("Vazgeç",false,this::finish));
            use.setVisibility(android.view.View.GONE);
        }
        setContentView(root);
        try{
            camera=new LifecycleCameraController(this);
            camera.setEnabledUseCases(CameraController.IMAGE_ANALYSIS);
            if(scanMode!=0)camera.setImageAnalysisAnalyzer(scanner,this::scan);
            else camera.setImageAnalysisAnalyzer(androidx.core.content.ContextCompat.getMainExecutor(this),this::analyze);
            preview.setController(camera);
            camera.bindToLifecycle(this);
            camera.getInitializationFuture().addListener(()->{
                try{camera.getInitializationFuture().get();}
                catch(Exception e){result.setText("Kamera kullanılamıyor.");}
            },androidx.core.content.ContextCompat.getMainExecutor(this));
        }catch(Exception e){result.setText("Kamera açılamadı.");}
    }

    private void finishWithResult(boolean translate){
        if(lastValue.isEmpty())return;
        setResult(RESULT_OK,new android.content.Intent()
            .putExtra("reading",lastValue.substring(0,Math.min(4000,lastValue.length())))
            .putExtra("isText",text).putExtra("translate",translate));
        finish();
    }

    @androidx.camera.core.ExperimentalGetImage
    private void analyze(ImageProxy frame){
        long now=SystemClock.elapsedRealtime();
        if(paused||now-last<600||frame.getImage()==null){frame.close();return;}
        last=now;
        try{
            InputImage image=InputImage.fromMediaImage(frame.getImage(),frame.getImageInfo().getRotationDegrees());
            if(text){
                reader.process(image).addOnSuccessListener(this,r->{
                    if(!text||paused)return;
                    output(r.getText());
                }).addOnFailureListener(this,e->{if(text&&!paused)output("");}).addOnCompleteListener(t->frame.close());
            }else{
                labels.process(image).addOnSuccessListener(this,items->{
                    StringBuilder out=new StringBuilder();
                    for(ImageLabel item:items){
                        out.append(Photo.label(item.getText())).append("  %").append(Math.round(item.getConfidence()*100)).append("\n");
                        if(out.toString().split("\n").length>=4)break;
                    }
                    if(!text&&!paused)output(out.toString());
                }).addOnFailureListener(this,e->{if(!text&&!paused)output("");}).addOnCompleteListener(t->frame.close());
            }
        }catch(Exception e){frame.close();}
    }
    @Override protected void onDestroy(){
        closing=true;
        if(camera!=null)camera.clearImageAnalysisAnalyzer();
        scanner.shutdown();
        labels.close();reader.close();super.onDestroy();
    }
}
