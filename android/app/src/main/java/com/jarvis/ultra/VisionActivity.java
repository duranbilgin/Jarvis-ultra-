package com.jarvis.ultra;

import android.os.Bundle;
import com.google.mlkit.nl.translate.*;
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
    private boolean text=true,paused,translate;
    private Translator translator;
    private long last;
    private TextView result;
    private LifecycleCameraController camera;

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xff061727);
        PreviewView preview=new PreviewView(this);
        root.addView(preview,new LinearLayout.LayoutParams(-1,0,1));
        result=new TextView(this);
        result.setTextColor(0xff80ecff);result.setTextSize(16);
        result.setMinLines(3);result.setMaxLines(6);result.setPadding(28,20,28,20);
        result.setText("Kamera başlatılıyor…");
        result.setTextIsSelectable(true);
        root.addView(result);
        LinearLayout controls=new LinearLayout(this);
        Button mode=new Button(this),hold=new Button(this),close=new Button(this);
        for(Button item:new Button[]{mode,hold,close})controls.addView(item,new LinearLayout.LayoutParams(0,-2,1));
        mode.setText("Nesneler");hold.setText("Dondur");close.setText("Kapat");
        mode.setOnClickListener(v->{text=!text;mode.setText(text?"Nesneler":"Metin");paused=false;hold.setText("Dondur");});
        hold.setOnClickListener(v->{paused=!paused;hold.setText(paused?"Devam":"Dondur");});
        close.setOnClickListener(v->finish());
        root.addView(controls);
        Button translateButton=new Button(this);
        translateButton.setText("İngilizce metni Türkçeye çevir");
        root.addView(translateButton);
        translateButton.setOnClickListener(v->{
            if(translate){translate=false;translateButton.setText("İngilizce metni Türkçeye çevir");return;}
            new android.app.AlertDialog.Builder(this).setTitle("Cihaz içi çeviri")
                .setMessage("Gerekli dil modeli Wi-Fi üzerinden indirilebilir. Kamera görüntüsü yerelde kalır.")
                .setNegativeButton("İptal",null).setPositiveButton("Başlat",(d,w)->{
                    if(translator==null)translator=Translation.getClient(new TranslatorOptions.Builder()
                        .setSourceLanguage(TranslateLanguage.ENGLISH).setTargetLanguage(TranslateLanguage.TURKISH).build());
                    translateButton.setEnabled(false);translateButton.setText("Dil modeli hazırlanıyor");
                    translator.downloadModelIfNeeded(new com.google.mlkit.common.model.DownloadConditions.Builder().requireWifi().build())
                        .addOnCompleteListener(this,t->{
                            translateButton.setEnabled(true);
                            translate=t.isSuccessful();
                            translateButton.setText(translate?"Çeviriyi kapat":"Dil indirilemedi • yeniden dene");
                            if(translate){text=true;paused=false;mode.setText("Nesneler");hold.setText("Dondur");}
                        });
                }).show();
        });
        setContentView(root);
        try{
            camera=new LifecycleCameraController(this);
            camera.setEnabledUseCases(CameraController.IMAGE_ANALYSIS);
            camera.setImageAnalysisAnalyzer(androidx.core.content.ContextCompat.getMainExecutor(this),this::analyze);
            preview.setController(camera);
            camera.bindToLifecycle(this);
            camera.getInitializationFuture().addListener(()->{
                try{camera.getInitializationFuture().get();}
                catch(Exception e){result.setText("Kamera kullanılamıyor.");}
            },androidx.core.content.ContextCompat.getMainExecutor(this));
        }catch(Exception e){result.setText("Kamera açılamadı.");}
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
                    String value=r.getText();
                    if(translate&&!value.isEmpty()){
                        long stamp=last;
                        translator.translate(value.substring(0,Math.min(800,value.length())))
                            .addOnSuccessListener(this,translated->{if(translate&&text&&!paused&&stamp==last)result.setText(translated);});
                    }else result.setText(value.isEmpty()?"Metin bulunamadı.":value);
                }).addOnFailureListener(this,e->result.setText("Metin tanınamadı.")).addOnCompleteListener(t->frame.close());
            }else{
                labels.process(image).addOnSuccessListener(this,items->{
                    StringBuilder out=new StringBuilder();
                    for(ImageLabel item:items){
                        out.append(item.getText()).append("  %").append(Math.round(item.getConfidence()*100)).append("\n");
                        if(out.toString().split("\n").length>=4)break;
                    }
                    if(!text&&!paused)result.setText(out.length()==0?"Etiket bulunamadı.":out.toString());
                }).addOnFailureListener(this,e->result.setText("Sınıflandırma başarısız.")).addOnCompleteListener(t->frame.close());
            }
        }catch(Exception e){frame.close();}
    }
    @Override protected void onDestroy(){
        if(camera!=null)camera.clearImageAnalysisAnalyzer();
        if(translator!=null)translator.close();
        labels.close();reader.close();super.onDestroy();
    }
}
