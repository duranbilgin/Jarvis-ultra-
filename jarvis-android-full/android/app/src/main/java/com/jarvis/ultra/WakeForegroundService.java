package com.jarvis.ultra;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.content.pm.PackageManager;
import android.os.*;
import android.speech.*;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

public final class WakeForegroundService extends Service {
    private static final String CHANNEL="jarvis_keyword_local";
    private static final String REVIEW="com.jarvis.ultra.REVIEW_WAKE";
    static final String TEST="com.jarvis.ultra.TEST_WAKE";
    private static final long TEST_WINDOW=45000;
    private static volatile long testDeadline;
    private static String testEvidence="Henüz denenmedi.";
    private static boolean activeService;
    static boolean isRunning(){return activeService;}
    static boolean testing(){return testDeadline>SystemClock.elapsedRealtime();}
    static String testResult(){
        if(testDeadline!=0&&!testing())return "Doğrulanamadı. Ekran tamamen kapalıyken eşleşme görülmedi.";
        return testEvidence;
    }
    static void requestTest(){testDeadline=SystemClock.elapsedRealtime()+TEST_WINDOW;testEvidence="Mikrofon hazırlanıyor…";}
    static void preflight(String reason){testDeadline=0;testEvidence=reason;}
    static void cancelTest(){preflight("Test kullanıcı tarafından durduruldu.");}
    private static final String TOKEN="wake_token";
    private static final int SERVICE_NOTICE=81, COMMAND_NOTICE=82;
    private static String token, draft;
    private static long draftUntil;
    private List<float[][]> templates;
    private KeywordMic keyword;
    private SpeechRecognizer command;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private boolean running,strict,testMode;
    private NotificationManager manager;

    static String takeReview(Intent intent){
        if(intent==null||!REVIEW.equals(intent.getAction()))return null;
        String chosen=intent.getStringExtra(TOKEN);
        if(chosen==null||!chosen.equals(token)||SystemClock.elapsedRealtime()>draftUntil)return null;
        String result=draft;clearReview();return result;
    }
    static void clearReview(){draft=null;token=null;draftUntil=0;}
    @Override public int onStartCommand(Intent request,int flags,int id){
        if(request!=null&&"STOP".equals(request.getAction())){
            if(testMode)cancelTest();
            clearReview();getSystemService(NotificationManager.class).cancel(COMMAND_NOTICE);
            stopSelf();return START_NOT_STICKY;
        }
        boolean requestedTest=request!=null&&TEST.equals(request.getAction());
        if(running){
            if(requestedTest&&!testMode)preflight("Önce normal arka plan dinleme oturumunu durdur.");
            return START_NOT_STICKY;
        }
        if(requestedTest&&!testing()){stopSelf();return START_NOT_STICKY;}
        testMode=requestedTest;
        activeService=true;
        manager=getSystemService(NotificationManager.class);
        NotificationChannel channel=new NotificationChannel(CHANNEL,"JARVIS yerel uyandırma",NotificationManager.IMPORTANCE_LOW);
        channel.enableVibration(false);channel.setSound(null,null);
        channel.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
        manager.createNotificationChannel(channel);
        if(!manager.areNotificationsEnabled()||manager.getNotificationChannel(CHANNEL).getImportance()==NotificationManager.IMPORTANCE_NONE){
            fail("Bildirim izni veya yerel uyandırma bildirim kanalı kapalı.");return START_NOT_STICKY;
        }
        try{
            Notification note=notification(testMode?"45 saniyelik yerel uyandırma testi hazırlanıyor.":"Yalnızca uyandırma sözü bekleniyor.");
            if(Build.VERSION.SDK_INT>=29)startForeground(SERVICE_NOTICE,note,ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
            else startForeground(SERVICE_NOTICE,note);
        }catch(RuntimeException exception){fail("Android arka plan mikrofon servisini reddetti.");return START_NOT_STICKY;}
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){fail("Mikrofon izni gerekli.");return START_NOT_STICKY;}
        if(!testMode&&(Build.VERSION.SDK_INT<31||!SpeechRecognizer.isOnDeviceRecognitionAvailable(this))){
            fail("Yerel komut tanıma hazır değil. Türkçe çevrimdışı konuşma paketini kontrol et.");
            return START_NOT_STICKY;
        }
        templates=WakeEnrollment.load(this);
        if(templates==null||templates.size()<2){fail("Önce Ayarlar’dan uyandırma sözünü tanıt.");return START_NOT_STICKY;}
        strict=getSharedPreferences("appearance",0).getBoolean("wakeStrict",false);
        running=true;
        if(testMode)ui.postDelayed(this::expireTest,Math.max(1,testDeadline-SystemClock.elapsedRealtime()));
        else ui.postDelayed(()->fail("Dinleme oturumu sona erdi."),60L*60L*1000L);
        arm();
        return START_NOT_STICKY;
    }
    private Notification notification(String details){
        PendingIntent end=PendingIntent.getService(this,1,new Intent(this,WakeForegroundService.class).setAction("STOP"),
            PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent open=PendingIntent.getActivity(this,2,new Intent(this,MainActivity.class),
            PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle(testMode?"JARVIS uyandırma testi":"JARVIS dinleme açık").setContentText(details).setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(open).setOngoing(true)
            .addAction(new Notification.Action.Builder(null,"Durdur",end).build()).build();
    }
    private void expireTest(){
        if(!testMode||!running)return;
        if(testDeadline!=0)preflight("Doğrulanamadı. 45 saniyede ekran tamamen kapalıyken eşleşme görülmedi.");
        stopSelf();
    }
    private boolean displayOff(){
        android.hardware.display.DisplayManager dm=getSystemService(android.hardware.display.DisplayManager.class);
        android.view.Display display=dm==null?null:dm.getDisplay(android.view.Display.DEFAULT_DISPLAY);
        return display!=null&&display.getState()==android.view.Display.STATE_OFF;
    }
    private void arm(){
        if(!running||keyword!=null)return;
        if(testMode){
            if(!testing()){expireTest();return;}
            keyword=new KeywordMic(templates,strict,
                ()->{
                    final long detected=SystemClock.elapsedRealtime();
                    final boolean off=displayOff();
                    ui.post(()->{
                        if(!running)return;
                        keyword=null;
                        if(RedmiEvidence.wakePassed(off,detected,testDeadline)){
                            preflight("Doğrulandı. Uyandırma sözü ekran tamamen kapalıyken algılandı. Komut çalıştırılmadı.");
                            stopSelf();
                        }else if(!testing())expireTest();
                        else{
                            testEvidence="Söz algılandı ama ekran tamamen kapalı değildi. Ekranı kapatıp tekrar söyle.";
                            arm();
                        }
                    });
                },error->ui.post(()->fail(error)),
                ()->SystemClock.elapsedRealtime()<testDeadline,
                ()->ui.post(()->{
                    if(!running||!testing())return;
                    if(!testEvidence.startsWith("Söz algılandı"))
                        testEvidence="Dinleniyor. Ekranı tamamen kapat ve tanıttığın sözü söyle.";
                    manager.notify(SERVICE_NOTICE,notification("Ekranı tamamen kapat ve uyandırma sözünü söyle."));
                }),()->ui.post(this::expireTest));
            return;
        }
        manager.notify(SERVICE_NOTICE,notification("Uyandırma sözü bekleniyor. Komut tanıma kapalı."));
        keyword=new KeywordMic(templates,strict,()->ui.post(()->{
            if(!running)return;
            keyword=null;
            manager.notify(SERVICE_NOTICE,notification("Söz algılandı. Şimdi komutu söyle."));
            ui.postDelayed(this::listenCommand,180);
        }),error->ui.post(()->fail(error)));
    }
    private final Runnable timedOut=()->next(null);
    private void listenCommand(){
        if(!running)return;
        try{
            command=SpeechRecognizer.createOnDeviceSpeechRecognizer(this);
            final SpeechRecognizer instance=command;
            instance.setRecognitionListener(new RecognitionListener(){
                public void onReadyForSpeech(Bundle b){}
                public void onBeginningOfSpeech(){}
                public void onRmsChanged(float value){}
                public void onBufferReceived(byte[] data){}
                public void onEndOfSpeech(){}
                public void onPartialResults(Bundle b){}
                public void onEvent(int event,Bundle b){}
                public void onError(int error){
                    if(instance!=command)return;
                    if(error==SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED||error==SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE||
                       error==SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS){
                        fail("Türkçe yerel tanıma hazır değil veya mikrofon izni kapalı.");
                    }else next(null);
                }
                public void onResults(Bundle b){
                    if(instance!=command)return;
                    ArrayList<String> list=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    next(list==null||list.isEmpty()?null:list.get(0));
                }
            });
            Intent recognize=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE,"tr-TR")
                .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true);
            ui.postDelayed(timedOut,9500);
            instance.startListening(recognize);
        }catch(RuntimeException e){fail("Yerel komut tanıma başlatılamadı.");}
    }
    private void next(String value){
        if(!running)return;
        ui.removeCallbacks(timedOut);closeCommand();
        if(value!=null){
            String text=value.replaceAll("[\\p{Cntrl}&&[^\\n]]","").trim();
            if(!text.isEmpty()&&text.length()<=800){
                if(text.matches("(?iu)^(?:jarvis[ ,]+)?(?:dur|dinlemeyi durdur)[.!]?$")){clearReview();stopSelf();return;}
                showDraft(text);
            }
        }
        ui.postDelayed(this::arm,600);
    }
    private void showDraft(String text){
        draft=text;token=java.util.UUID.randomUUID().toString();
        draftUntil=SystemClock.elapsedRealtime()+120000;
        String chosen=token;
        Intent review=new Intent(this,MainActivity.class).setAction(REVIEW).putExtra(TOKEN,chosen)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent open=PendingIntent.getActivity(this,3,review,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        manager.notify(COMMAND_NOTICE,new Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("JARVIS komutu hazır").setContentText("İncelemek için dokun. Komut otomatik çalıştırılmadı.")
            .setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(open).setAutoCancel(true)
            .setOnlyAlertOnce(true).setTimeoutAfter(120000).build());
        ui.postDelayed(()->{if(chosen.equals(token))clearReview();},120000);
    }
    private void fail(String reason){
        if(testMode){
            if(testDeadline!=0)preflight("Doğrulanamadı. "+reason);
            stopSelf();return;
        }
        if(manager!=null&&manager.areNotificationsEnabled()) manager.notify(COMMAND_NOTICE,
            new Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_btn_speak_now)
              .setContentTitle("JARVIS dinleme kapalı").setContentText(reason).setTimeoutAfter(12000)
              .setVisibility(Notification.VISIBILITY_PRIVATE).setAutoCancel(true).build());
        Toast.makeText(this,reason,Toast.LENGTH_SHORT).show();
        stopSelf();
    }
    private void closeCommand(){
        SpeechRecognizer old=command;command=null;
        if(old!=null){try{old.cancel();}catch(RuntimeException ignored){}old.destroy();}
    }
    @Override public void onDestroy(){
        if(testMode&&testDeadline!=0)preflight("Doğrulanamadı. Dinleme test tamamlanmadan durdu.");
        activeService=false;
        running=false;ui.removeCallbacksAndMessages(null);
        if(keyword!=null){keyword.stop();keyword=null;}
        closeCommand();clearReview();
        if(manager!=null)manager.cancel(SERVICE_NOTICE);
        stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();
    }
    @Override public IBinder onBind(Intent i){return null;}
}
