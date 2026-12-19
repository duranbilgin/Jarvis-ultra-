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
    @Override protected void attachBaseContext(android.content.Context base){
        super.attachBaseContext(Turkish.context(base));
    }

    private final ImageLabeler labels=ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS);
    private final TextRecognizer reader=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
    private boolean text=true,paused;
    private long last;
    private TextView result,send,translate;
    private ScanFrame frameGuide;
    private String lastValue="";
    private void output(String text){
        lastValue=text;if(frameGuide!=null)frameGuide.found(!text.isEmpty());result.setText(text.isEmpty()?"Okunabilir metin veya etiket bulunamadı.":text);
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
        TextView title=h.text("GÖRSEL ANALİZ   /   KAMERA",15,Hud.CYAN,true);
        title.setLetterSpacing(.12f);title.setPadding(h.dp(4),0,0,h.dp(10));root.addView(title);
        PreviewView preview=new PreviewView(this);
        preview.setImplementationMode(PreviewView.ImplementationMode.COMPATIBLE);
        FrameLayout cameraFrame=new FrameLayout(this);
        cameraFrame.addView(preview,new FrameLayout.LayoutParams(-1,-1));
        frameGuide=new ScanFrame();
        cameraFrame.addView(frameGuide,new FrameLayout.LayoutParams(-1,-1));
        root.addView(cameraFrame,new LinearLayout.LayoutParams(-1,0,1));
        TextView channel=h.text("◆  CİHAZDA İŞLENİYOR",11,Hud.MINT,true);
        channel.setPadding(h.dp(8),h.dp(9),h.dp(8),0);root.addView(channel);
        result=new TextView(this);
        result.setTextColor(0xff80ecff);result.setTextSize(16);
        result.setMinLines(3);result.setMaxLines(6);result.setPadding(28,20,28,20);
        result.setText("Kamera başlatılıyor…");
        result.setTextIsSelectable(true);
        result.setBackground(h.shape(Hud.PANEL,Hud.EDGE,13));
        root.addView(result);
        LinearLayout controls=h.row();
        TextView mode=h.action("Nesne tanı",false,()->{}),hold=h.action("Dondur",false,()->{});
        h.split(controls,mode,hold,h.action("Kapat",false,this::finish));
        mode.setOnClickListener(v->{text=!text;mode.setText(text?"Nesne tanı":"Metin oku");channel.setText(text?"◆  METİN TARAMA":"◆  NESNE TANIMA");paused=false;hold.setText("Dondur");output("");});
        hold.setOnClickListener(v->{paused=!paused;hold.setText(paused?"Devam":"Dondur");frameGuide.freeze(paused);channel.setText(paused?"‖  ANALİZ DONDURULDU":text?"◆  METİN TARAMA":"◆  NESNE TANIMA");});
        root.addView(controls,h.space(7));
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
            title.setText("GÖRSEL ANALİZ   /   QR");
            channel.setText("◆  QR TARAMA");
            result.setText(scanMode==QrReader.PAIR?"Bilgisayarda Telefonum → QR göster’i seç. Kodu kameraya ortala.":
                scanMode==QrReader.GENERIC?"QR kodu veya barkodu kameraya ortala. Kod bağlantıları kendiliğinden açılmaz.":
                "Demirbaş etiketindeki QR kodunu kameraya ortala.");
            result.setTextIsSelectable(false);
            controls.removeAllViews();
            h.split(controls,h.action("Vazgeç",false,this::finish));
            use.setVisibility(android.view.View.GONE);
        }
        if(scanMode==0){
            cameraFrame.setLayoutParams(new LinearLayout.LayoutParams(-1,-2));
            root.removeView(cameraFrame);
            VisionSkin skin=new VisionSkin(this,cameraFrame);
            skin.hit("Kamera",40,134,510,177,()->{if(paused)hold.performClick();});
            skin.hit("Ekran görüntüsü seç",516,134,958,177,()->{
                setResult(RESULT_OK,new android.content.Intent().putExtra("reference_screenshot",true));finish();
            });
            skin.hit("Algılanan metni görüntüle",60,560,945,610,()->new android.app.AlertDialog.Builder(this)
                .setTitle("Analiz sonucu").setMessage(result.getText()).setPositiveButton("Kapat",null).show());
            skin.hit("Fotoğraf çek",35,629,491,669,this::capture);
            skin.hit("Metin oku",515,629,961,669,()->{if(!text)mode.performClick();});
            skin.hit("Nesne tanı",35,678,491,722,()->{if(text)mode.performClick();});
            skin.hit("Çevir",515,678,961,722,()->{if(translate.isEnabled())translate.performClick();else noReading();});
            skin.hit("Belge tara",35,727,491,772,()->{if(!text)mode.performClick();android.widget.Toast.makeText(this,"Belgeyi çerçeveye hizala.",0).show();});
            skin.hit("JARVIS’e sor",515,727,961,772,()->{if(send.isEnabled())send.performClick();else noReading();});
            skin.hit("Fotoğraf çek",396,781,607,887,this::capture);
            int[] pages={2,4,3,5,14};
            String[] names={"Ana ekran","Sohbet","Enerji çekirdeği","Kontrol","Ayarlar"};
            for(int i=0;i<5;i++){int page=pages[i];skin.hit(names[i],i*200,891,(i+1)*200,998,()->{
                setResult(RESULT_OK,new android.content.Intent().putExtra("reference_page",page));finish();
            });}
            skin.read(()->result.getText().toString());
            if(skin.ready())setContentView(skin);
            else {root.addView(cameraFrame,1,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);}
        }else setContentView(root);
        try{
            camera=new LifecycleCameraController(this);
            camera.setEnabledUseCases(CameraController.IMAGE_ANALYSIS|(scanMode==0?CameraController.IMAGE_CAPTURE:0));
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

    private void noReading(){android.widget.Toast.makeText(this,"Henüz okunabilir sonuç yok.",0).show();}
    private void capture(){
        if(camera==null||android.os.Build.VERSION.SDK_INT<29){
            android.widget.Toast.makeText(this,"Bu cihazda fotoğraf kaydı kullanılamıyor.",0).show();return;
        }
        android.content.ContentValues metadata=new android.content.ContentValues();
        metadata.put(android.provider.MediaStore.Images.Media.DISPLAY_NAME,"JARVIS_"+System.currentTimeMillis()+".jpg");
        metadata.put(android.provider.MediaStore.Images.Media.MIME_TYPE,"image/jpeg");
        metadata.put(android.provider.MediaStore.Images.Media.RELATIVE_PATH,"Pictures/JARVIS");
        androidx.camera.core.ImageCapture.OutputFileOptions target=new androidx.camera.core.ImageCapture.OutputFileOptions.Builder(
            getContentResolver(),android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,metadata).build();
        try{camera.takePicture(target,androidx.core.content.ContextCompat.getMainExecutor(this),new androidx.camera.core.ImageCapture.OnImageSavedCallback(){
            public void onImageSaved(androidx.camera.core.ImageCapture.OutputFileResults f){
                android.widget.Toast.makeText(VisionActivity.this,"Fotoğraf galeriye kaydedildi.",0).show();
            }
            public void onError(androidx.camera.core.ImageCaptureException e){
                android.widget.Toast.makeText(VisionActivity.this,"Fotoğraf çekilemedi.",0).show();
            }
        });}catch(RuntimeException e){android.widget.Toast.makeText(this,"Kamera henüz hazır değil.",0).show();}
    }

    private final class ScanFrame extends android.view.View {
        private final android.graphics.Paint paint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private boolean detected,frozen;
        ScanFrame(){super(VisionActivity.this);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        void found(boolean value){detected=value;invalidate();}
        void freeze(boolean value){frozen=value;invalidate();}
        @Override protected void onDraw(android.graphics.Canvas canvas){
            float w=getWidth(),height=getHeight();if(w==0||height==0)return;
            float left=w*.12f,right=w*.88f,top=height*.14f,bottom=height*.86f;
            float elbow=Math.min(w,height)*.09f;
            paint.setStyle(android.graphics.Paint.Style.FILL);paint.setColor(0x6602070d);
            canvas.drawRect(0,0,w,top,paint);canvas.drawRect(0,bottom,w,height,paint);
            canvas.drawRect(0,top,left,bottom,paint);canvas.drawRect(right,top,w,bottom,paint);
            paint.setStrokeWidth(Math.max(2,getResources().getDisplayMetrics().density*2));
            paint.setColor(detected?Hud.MINT:Hud.CYAN);
            for(float x:new float[]{left,right})for(float y:new float[]{top,bottom}){
                canvas.drawLine(x,y,x+(x==left?elbow:-elbow),y,paint);
                canvas.drawLine(x,y,x,y+(y==top?elbow:-elbow),paint);
            }
            boolean motion=android.animation.ValueAnimator.areAnimatorsEnabled()&&
                !getSharedPreferences("appearance",0).getBoolean("reduced",false);
            if(!frozen&&motion){
                float y=top+((SystemClock.uptimeMillis()%2400)/2400f)*(bottom-top);
                paint.setColor(0x8000d9ff);paint.setStrokeWidth(2);canvas.drawLine(left,y,right,y,paint);
                if(isShown())postInvalidateDelayed(45);
            }
        }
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
