package com.jarvis.ultra;

import android.Manifest;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.speech.SpeechRecognizer;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Arrays;

/** Readiness and live evidence are kept separate. No audio, contact data or report is retained. */
final class RedmiTestCenter {
    private static final String NONE="Henüz denenmedi.";
    private static final String[] TITLES={"Mikrofon","Ekran kapalı uyandırma","Wi-Fi","Arama ve rehber"};
    private static final String[] results={NONE,NONE,NONE,NONE};
    private static final boolean[] busy=new boolean[4];
    private static final int[] run=new int[4];
    private final MainActivity a;
    private final FullPanel p;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final TextView[] readiness=new TextView[4], evidence=new TextView[4];
    private final TextView[] buttons=new TextView[4];

    private RedmiTestCenter(MainActivity a,FullPanel p){this.a=a;this.p=p;}
    static void open(MainActivity a){
        FullPanel.content(a,"Redmi Test Merkezi",
            "İzinler ve ölçülen sonuçlar farklı satırlarda. Testler elle başlar. Ses, isim ve numara kaydedilmez.",
            p->new RedmiTestCenter(a,p).build());
    }
    private boolean permitted(String permission){return a.checkSelfPermission(permission)==PackageManager.PERMISSION_GRANTED;}
    private boolean alive(){return p.body.isAttachedToWindow()&&!a.isFinishing()&&!a.isDestroyed();}
    private String microphone(){return permitted(Manifest.permission.RECORD_AUDIO)?"Mikrofon izni var":"Mikrofon izni gerekli";}
    private boolean notices(){
        NotificationManager n=a.getSystemService(NotificationManager.class);
        return n!=null&&n.areNotificationsEnabled()&&(Build.VERSION.SDK_INT<33||permitted(Manifest.permission.POST_NOTIFICATIONS));
    }
    private boolean localSpeech(){
        try{return Build.VERSION.SDK_INT>=31&&SpeechRecognizer.isOnDeviceRecognitionAvailable(a);}
        catch(RuntimeException e){return false;}
    }
    private String wifi(){return QuickPhoneService.statusTag(a,QuickRequest.Kind.WIFI);}
    private void build(){
        p.action("İzin sihirbazını aç",()->{p.close();FirstSetup.show(a);});
        add(0,"Konuşarak mikrofonu dene",this::testMic);
        p.note("Yaklaşık 3 saniye ses seviyesi ölçülür. Türkçe konuşma tanıma bu ölçüme dahil değildir.");
        add(1,"Ekran kapalı testi başlat",this::testWake);
        p.action("Uyandırma sözünü tanıt",()->{p.close();a.runCommand("uyandırma sözünü tanıt");});
        p.action("Uyandırma testini durdur",()->{
            if(!WakeForegroundService.testing()){Toast.makeText(a,"Çalışan uyandırma testi yok.",Toast.LENGTH_SHORT).show();return;}
            WakeForegroundService.cancelTest();
            a.stopService(new Intent(a,WakeForegroundService.class));
            refresh();
        });
        add(2,"Wi-Fi aç/kapat testini başlat",this::testWifi);
        p.note("Wi-Fi’nin açık veya kapalı olduğu Android’den okunur; bu sonuç internet erişimini göstermez.");
        add(3,"Rehber eşleşmesini komutla dene",this::testContact);
        p.action("Telefon ekranını numarasız aç",this::testDialer);
        p.note("Rehber testi komutu çalıştırmaz. Numara çevrilmez; operatör araması test edilmez.");
        p.action("Sonuçları kopyala",()->{
            StringBuilder out=new StringBuilder("JARVIS • Redmi Test Merkezi\n");
            for(int i=0;i<TITLES.length;i++)out.append(TITLES[i]).append(": ").append(result(i)).append('\n');
            ClipboardManager clipboard=a.getSystemService(ClipboardManager.class);
            if(clipboard!=null){clipboard.setPrimaryClip(ClipData.newPlainText("JARVIS cihaz testi",out.toString()));
                Toast.makeText(a,"Test sonuçları kopyalandı.",Toast.LENGTH_SHORT).show();}
        });
        refresh();
        p.body.addOnAttachStateChangeListener(new android.view.View.OnAttachStateChangeListener(){
            @Override public void onViewAttachedToWindow(android.view.View v){ui.post(tick);}
            @Override public void onViewDetachedFromWindow(android.view.View v){ui.removeCallbacks(tick);}
        });
    }
    private void add(int index,String label,Runnable test){
        p.section(TITLES[index]);
        readiness[index]=p.h.text("",13,Hud.SOFT,false);
        evidence[index]=p.h.text("",13,Hud.WHITE,true);
        evidence[index].setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);
        p.body.addView(readiness[index],p.h.space(4));
        p.body.addView(evidence[index],p.h.space(5));
        buttons[index]=p.action(label,test);
    }
    private final Runnable tick=new Runnable(){
        @Override public void run(){if(alive()){refresh();ui.postDelayed(this,850);}}
    };
    private void update(TextView field,String next){
        if(!next.contentEquals(field.getText()))field.setText(next);
    }
    private static String result(int index){return index==1?WakeForegroundService.testResult():results[index];}
    private void refresh(){
        update(readiness[0],"İZİN: "+microphone());
        update(readiness[1],"HAZIRLIK: "+microphone()+" • Bildirim "+(notices()?"açık":"gerekli")
            +" • "+(localSpeech()?"Cihaz içi tanıyıcı var":"Cihaz içi tanıyıcı yok"));
        update(readiness[2],"DURUM: "+wifi()+" • Hızlı Kontroller "+(QuickPhoneService.available()?"bağlı":"bağlı değil"));
        update(readiness[3],"İZİN: Rehber "+(permitted(Manifest.permission.READ_CONTACTS)?"var":"gerekli")
            +" • Doğrudan arama "+(permitted(Manifest.permission.CALL_PHONE)?"var":"gerekli"));
        for(int i=0;i<4;i++){
            String r=result(i);
            update(evidence[i],"SONUÇ: "+r);
            evidence[i].setTextColor(r.startsWith("Doğrulandı")?0xff00ffaa:r.startsWith("Doğrulanamadı")||r.startsWith("İzin")?0xffffaa00:Hud.WHITE);
            boolean enabled=i==1?!WakeForegroundService.testing():!busy[i];
            buttons[i].setEnabled(enabled);buttons[i].setAlpha(enabled?1f:.62f);
        }
    }
    private void report(int index,String value){results[index]=value;refresh();}
    private int begin(int index,String message){
        busy[index]=true;report(index,message);return ++run[index];
    }
    private void finish(int index,int ticket,String message){
        if(run[index]!=ticket||!busy[index])return;
        busy[index]=false;report(index,message);
    }
    private void testMic(){
        if(busy[0])return;
        if(!permitted(Manifest.permission.RECORD_AUDIO)){report(0,"İzin gerekli. İzin sihirbazından mikrofonu aç.");return;}
        if(a.redmiMicBusy()||WakeForegroundService.isRunning()){
            report(0,"Önce konuşmayı veya arka plan dinlemeyi durdur.");return;
        }
        int ticket=begin(0,"Şimdi telefonun mikrofonuna doğru konuş.");
        new Thread(()->{
            String result=sample();
            ui.post(()->finish(0,ticket,result));
        },"jarvis-mic-test").start();
    }
    private String sample(){
        short[] frame=new short[320];
        AudioRecord mic=null;
        try{
            if(!alive()||!a.hasWindowFocus())return "Test kapandı. Mikrofon açılmadı.";
            final int format=AudioFormat.ENCODING_PCM_16BIT, mono=AudioFormat.CHANNEL_IN_MONO;
            int size=AudioRecord.getMinBufferSize(16000,mono,format);
            if(size<=0)return "Doğrulanamadı. Android mikrofon biçimini açamadı.";
            mic=new AudioRecord(MediaRecorder.AudioSource.MIC,16000,mono,format,Math.max(size,3200));
            if(mic.getState()!=AudioRecord.STATE_INITIALIZED)return "Doğrulanamadı. Mikrofon başlatılamadı.";
            mic.startRecording();
            if(mic.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING)return "Doğrulanamadı. Mikrofon kayıt durumuna geçmedi.";
            long until=SystemClock.elapsedRealtime()+2900;
            int positive=0,readable=0;
            while(SystemClock.elapsedRealtime()<until){
                if(!alive()||!a.hasWindowFocus())return "Test kesildi. JARVIS ekranı açıkken tekrar dene.";
                int n=mic.read(frame,0,frame.length,AudioRecord.READ_NON_BLOCKING);
                if(n<0)return "Doğrulanamadı. Android ses örneği döndürmedi.";
                if(n>0){readable+=n;if(RedmiEvidence.voiceFrame(frame,n))positive++;}
                if(positive>=6)return "Doğrulandı. Mikrofondan ses sinyali alındı.";
                SystemClock.sleep(12);
            }
            return readable==0?"Doğrulanamadı. Mikrofon veri vermedi.":
                "Doğrulanamadı. Ölçülebilir ses yok. Konuşarak ve sistemin mikrofon anahtarı açıkken tekrar dene.";
        }catch(SecurityException e){return "Doğrulanamadı. Android mikrofon erişimini reddetti.";}
        catch(RuntimeException e){return "Doğrulanamadı. Mikrofon meşgul veya kullanılamıyor.";}
        finally{if(mic!=null){try{mic.stop();}catch(RuntimeException ignored){}mic.release();}Arrays.fill(frame,(short)0);}
    }
    private void testWake(){
        if(!permitted(Manifest.permission.RECORD_AUDIO)){WakeForegroundService.preflight("İzin gerekli. Mikrofon izni kapalı.");refresh();return;}
        if(!notices()){WakeForegroundService.preflight("İzin gerekli. Durdurma bildirimi için bildirimleri aç.");refresh();return;}
        if(!WakeEnrollment.exists(a)){WakeForegroundService.preflight("Önce uyandırma sözünü üç örnekle tanıt.");refresh();return;}
        if(busy[0]||a.redmiMicBusy()||WakeForegroundService.isRunning()){
            WakeForegroundService.preflight("Önce mevcut mikrofon veya arka plan dinleme oturumunu durdur.");refresh();return;
        }
        new AlertDialog.Builder(a).setTitle("Ekran kapalı uyandırma testi")
            .setMessage("Başlatınca 45 saniyen var. Bildirimde dinleme başlayınca ekranı tamamen kapat, tanıttığın sözü söyle ve sonra ekranı aç. Test komut çalıştırmaz; mikrofon test bitince kapanır.")
            .setNegativeButton("Vazgeç",null).setPositiveButton("Başlat",(d,i)->{
                WakeForegroundService.requestTest();
                try{a.startForegroundService(new Intent(a,WakeForegroundService.class).setAction(WakeForegroundService.TEST));}
                catch(RuntimeException e){WakeForegroundService.preflight("Doğrulanamadı. Android arka plan mikrofon servisini başlatmadı.");}
                refresh();
            }).show();
    }
    private void testWifi(){
        if(busy[2])return;
        String before=wifi();
        if(!"Açık".equals(before)&&!"Kapalı".equals(before)){report(2,"Doğrulanamadı. Wi-Fi durumu hazır değil.");return;}
        if(!QuickPhoneService.available()){report(2,"İzin gerekli. JARVIS Hızlı Kontroller bağlı değil.");return;}
        boolean turnOn="Kapalı".equals(before);
        String expected=turnOn?"Açık":"Kapalı";
        new AlertDialog.Builder(a).setTitle(turnOn?"Wi-Fi açılsın mı?":"Wi-Fi kapatılsın mı?")
            .setMessage("Bu gerçek bir ayar değişikliği; bağlantı değişebilir. Testten sonra Wi-Fi seçilen durumda kalır. Geri almak için testi yeniden çalıştır.")
            .setNegativeButton("Vazgeç",null).setPositiveButton(turnOn?"Aç ve doğrula":"Kapat ve doğrula",(d,i)->{
                if(!before.equals(wifi())){report(2,"Durum değişti. Testi yeniden başlat.");return;}
                int ticket=begin(2,"Kontrol Merkezi deneniyor…");
                QuickPhoneService.perform(a,new QuickRequest(QuickRequest.Kind.WIFI,turnOn?QuickRequest.Goal.ON:QuickRequest.Goal.OFF),message->{
                    String after=wifi();
                    boolean acknowledged=message.equals(turnOn?"Wi‑Fi açık.":"Wi‑Fi kapalı.");
                    finish(2,ticket,RedmiEvidence.wifiChanged(before,after,expected,acknowledged)?
                        "Doğrulandı. "+before+" → "+after+".":"Doğrulanamadı. "+message+" Android durumu: "+after+".");
                });
                ui.postDelayed(()->finish(2,ticket,"Doğrulanamadı. Kontrol Merkezi yanıt vermedi. Android durumu: "+wifi()+"."),9000);
            }).show();
    }
    private void testContact(){
        if(busy[3])return;
        if(!permitted(Manifest.permission.READ_CONTACTS)){report(3,"İzin gerekli. Rehber iznini aç.");return;}
        EditText field=new EditText(a);
        field.setSingleLine();field.setHint("Örn. Ahmet’i ara");
        field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(90)});
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle("Aramadan komutu dene")
            .setMessage("Yalnızca yerel rehber eşleşmesi sayılır. İsim, numara ve komut saklanmaz.")
            .setView(field).setNegativeButton("Vazgeç",null).setPositiveButton("Eşleşmeyi dene",null).create();
        dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            CallTarget target=CallTarget.parse(field.getText().toString().trim());
            if(target==null){field.setError("Rehber adıyla bir komut yaz: “Ahmet’i ara”.");return;}
            field.getText().clear();dialog.dismiss();
            int ticket=begin(3,"Komut rehberde denetleniyor…");
            ContactDial.lookup(a,target,()->alive()&&busy[3]&&run[3]==ticket,(found,error)->{
                int count=found.size();
                finish(3,ticket,error?"Doğrulanamadı. Android rehberi okunamadı.":
                    count==0?"Eşleşme yok. Rehberde kayıtlı adı dene.":
                    count==1?"Doğrulandı. Bir numara eşleşti. Arama yapılmadı.":
                    "Birden fazla numara eşleşti. Gerçek aramada seçim gerekir.");
            });
            ui.postDelayed(()->finish(3,ticket,"Doğrulanamadı. Rehber sonucu alınmadı veya ekran kapatıldı."),8000);
        }));
        dialog.show();
    }
    private void testDialer(){
        if(busy[3])return;
        try{a.startActivity(new Intent(Intent.ACTION_DIAL));report(3,"Android telefon ekranını kabul etti. Numara çevrilmedi.");}
        catch(RuntimeException e){report(3,"Doğrulanamadı. Android telefon ekranını açmadı.");}
    }
}
