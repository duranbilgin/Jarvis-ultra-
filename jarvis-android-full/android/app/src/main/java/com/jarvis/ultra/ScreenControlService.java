package com.jarvis.ultra;

import android.accessibilityservice.*;
import android.app.*;
import android.content.*;
import android.graphics.Path;
import android.os.*;
import android.view.accessibility.AccessibilityEvent;

public final class ScreenControlService extends AccessibilityService {
    private static ScreenControlService active;
    private final Handler timer = new Handler(Looper.getMainLooper());
    private String target, screen;
    private int interval, remaining, reelDirection;
    private ReelEndGate endGate;
    private long endStarted;
    private boolean sawAdvance;
    private android.media.session.MediaSession.Token endToken;
    private long deadline;
    private static final String CHANNEL="jarvis_scroll";

    @Override protected void onServiceConnected(){super.onServiceConnected();active=this;}
    @Override public void onInterrupt(){cancel();}
    @Override public void onDestroy(){cancel();if(active==this)active=null;super.onDestroy();}
    public static boolean available(){return active!=null;}
    public static boolean action(int action){return active!=null&&active.performGlobalAction(action);}
    public static void stopScrolling(){if(active!=null)active.cancel();}

    private void cancel(){
        timer.removeCallbacksAndMessages(null);
        target=screen=null;reelDirection=0;endGate=null;endToken=null;
        getSystemService(NotificationManager.class).cancel(84);
    }

    public static String start(String app,int seconds){
        if(active==null)return "Önce JARVIS erişilebilirlik hizmetini etkinleştirin.";
        if(seconds<5||seconds>120)return "5–120 saniye seçin.";
        return active.begin(app,seconds);
    }

    static String reel(int direction){
        if(active==null)return "JARVIS ekran kontrolünü Android erişilebilirlik ayarından etkinleştir.";
        ScreenControlService service=active;
        service.cancel();
        if(service.getSystemService(KeyguardManager.class).isKeyguardLocked())return "Ekran kilidini aç.";
        service.reelDirection=direction<0?-1:1;
        service.target="com.instagram.android";
        service.deadline=SystemClock.elapsedRealtime()+6500;
        service.timer.postDelayed(service::cancel,6500);
        try{
            service.startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://www.instagram.com/reels/"))
                .setPackage(service.target).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return "Instagram açılıyor; tek kaydırma denenir. Video değişimini Instagram bildirimi olmadan doğrulayamam.";
        }catch(RuntimeException e){service.cancel();return "Instagram Reels açılamadı.";}
    }
    private void reelTick(){
        if(reelDirection==0||target==null||screen==null||SystemClock.elapsedRealtime()>deadline||
            getSystemService(KeyguardManager.class).isKeyguardLocked()||
            !getSystemService(PowerManager.class).isInteractive()){cancel();return;}
        android.util.DisplayMetrics dm=getResources().getDisplayMetrics();
        float x=dm.widthPixels*.5f;
        float start=dm.heightPixels*(reelDirection==1?.71f:.31f),end=dm.heightPixels*(reelDirection==1?.29f:.72f);
        Path path=new Path();path.moveTo(x,start);path.lineTo(x,end);
        dispatchGesture(new GestureDescription.Builder()
            .addStroke(new GestureDescription.StrokeDescription(path,0,430)).build(),null,null);
        cancel();
    }

    static String startReelEnding(){
        if(active==null)return "Önce JARVIS ekran kontrolünü Android erişilebilirlik ayarından etkinleştir.";
        return active.beginReelEnding();
    }
    private String beginReelEnding(){
        cancel();
        NotificationManager manager=getSystemService(NotificationManager.class);
        manager.createNotificationChannel(new NotificationChannel(CHANNEL,"JARVIS kaydırma",NotificationManager.IMPORTANCE_LOW));
        if(!manager.areNotificationsEnabled()||manager.getNotificationChannel(CHANNEL).getImportance()==0)
            return "Durdurma bildirimi için bildirim izni gerekli.";
        if(Build.VERSION.SDK_INT<27||
            !manager.isNotificationListenerAccessGranted(new ComponentName(this,JarvisNotificationService.class)))
            return "Instagram’ın medya bilgisini okumak için JARVIS bildirim erişimi gerekli.";
        target="com.instagram.android";endGate=new ReelEndGate();remaining=30;sawAdvance=false;
        endStarted=SystemClock.elapsedRealtime();deadline=endStarted+600000;
        try{
            PendingIntent stop=PendingIntent.getBroadcast(this,84,new Intent(this,ScrollStop.class),PendingIntent.FLAG_IMMUTABLE);
            manager.notify(84,new Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_media_pause)
                .setContentTitle("Reels • Video bitişi bekleniyor")
                .setContentText("Bitiş sinyali yoksa kaydırılmaz. Durdurmak için dokun.")
                .setContentIntent(stop).setDeleteIntent(stop).setOngoing(true).build());
            timer.postDelayed(()->stopEnd("Instagram Reels ekranı açılmadı."),13000);
            startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://www.instagram.com/reels/"))
                .setPackage(target).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return "Video bitişi modu açıldı. Instagram oynatma bilgisini vermezse geçiş yapılmaz.";
        }catch(RuntimeException e){cancel();return "Instagram Reels açılmadı.";}
    }
    private void stopEnd(String reason){
        cancel();
        if(reason==null)return;
        android.widget.Toast.makeText(this,reason,android.widget.Toast.LENGTH_LONG).show();
    }
    private void endTick(){
        if(endGate==null||target==null||screen==null)return;
        long now=SystemClock.elapsedRealtime();
        NotificationManager notice=getSystemService(NotificationManager.class);
        if(now>=deadline||!getSystemService(PowerManager.class).isInteractive()||
           getSystemService(KeyguardManager.class).isKeyguardLocked()||
           !notice.areNotificationsEnabled()){stopEnd(null);return;}
        try{
            android.media.session.MediaController picked=null;
            for(android.media.session.MediaController c:getSystemService(android.media.session.MediaSessionManager.class)
                   .getActiveSessions(new ComponentName(this,JarvisNotificationService.class))){
                if(!target.equals(c.getPackageName()))continue;
                if(picked!=null){picked=null;break;} // Unclear which player: never act.
                picked=c;
            }
            if(picked!=null){
                if(!picked.getSessionToken().equals(endToken)){endToken=picked.getSessionToken();endGate=new ReelEndGate();}
                android.media.MediaMetadata m=picked.getMetadata();
                android.media.session.PlaybackState p=picked.getPlaybackState();
                if(m!=null&&p!=null){
                    String key=m.getString(android.media.MediaMetadata.METADATA_KEY_MEDIA_ID);
                    if(key==null||key.isEmpty())key=m.getString(android.media.MediaMetadata.METADATA_KEY_MEDIA_URI);
                    long duration=m.getLong(android.media.MediaMetadata.METADATA_KEY_DURATION);
                    String source=m.getString(android.media.MediaMetadata.METADATA_KEY_MEDIA_URI);
                    String window=screen==null?"":screen.toLowerCase(java.util.Locale.ROOT);
                    boolean isReel=window.contains("reel")||window.contains("clips")||
                        (source!=null&&source.matches("https://(?:www\\.)?instagram\\.com/reels?/[^ .#?]+.*"));
                    if(isReel&&endGate.update(key,duration,p.getPosition(),p.getLastPositionUpdateTime(),p.getState(),now)){
                        android.util.DisplayMetrics dm=getResources().getDisplayMetrics();
                        Path path=new Path();path.moveTo(dm.widthPixels*.5f,dm.heightPixels*.71f);path.lineTo(dm.widthPixels*.5f,dm.heightPixels*.29f);
                        boolean sent=dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path,0,430)).build(),null,null);
                        if(!sent||--remaining<=0){stopEnd(null);return;}
                        sawAdvance=true;
                    }
                }
            }
        }catch(RuntimeException e){stopEnd("Medya bilgisi okunamadı. Kaydırma durduruldu.");return;}
        long last=Math.max(endStarted,endGate.lastMovement());
        if(now-last>(sawAdvance?30000L:22000L)){
            stopEnd("Instagram doğrulanabilir Reels sinyali vermedi. Otomatik geçiş kapatıldı.");return;
        }
        timer.postDelayed(this::endTick,500);
    }

    private String begin(String app,int seconds){
        cancel();
        String url;
        switch(app){
            case "shorts":target="com.google.android.youtube";url="https://www.youtube.com/shorts/";break;
            case "reels":target="com.instagram.android";url="https://www.instagram.com/reels/";break;
            case "tiktok":target="com.zhiliaoapp.musically";url="https://www.tiktok.com/";break;
            case "facebook":target="com.facebook.katana";url="https://www.facebook.com/reel/";break;
            default:return "Uygulama desteklenmiyor.";
        }
        NotificationManager manager=getSystemService(NotificationManager.class);
        manager.createNotificationChannel(new NotificationChannel(CHANNEL,"Zamanlı kaydırma",NotificationManager.IMPORTANCE_LOW));
        if(!manager.areNotificationsEnabled()||manager.getNotificationChannel(CHANNEL).getImportance()==0){
            cancel();return "Durdurma bildirimi için bildirim izni gerekli.";
        }
        interval=seconds*1000;
        remaining=30;
        deadline=SystemClock.elapsedRealtime()+600000;
        try{
            PendingIntent stop=PendingIntent.getBroadcast(this,84,new Intent(this,ScrollStop.class),PendingIntent.FLAG_IMMUTABLE);
            manager.notify(84,new Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_media_pause)
                .setContentTitle("Kaydırmayı durdurmak için dokunun")
                .setContentText(app+" • "+seconds+" saniye • en fazla 10 dakika")
                .setContentIntent(stop).setDeleteIntent(stop).setOngoing(true).build());
            timer.postDelayed(this::cancel,15000);
            startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(url)).setPackage(target)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return "Zamanlı kaydırma istendi. Video sonu algılanmaz.";
        }catch(Exception e){cancel();return "Uygulama veya bildirim kullanılamadı.";}
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e){
        if(target==null||e.getEventType()!=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED)return;
        String pkg=String.valueOf(e.getPackageName());
        String name=String.valueOf(e.getClassName());
        if(screen==null){
            if(!target.equals(pkg))return;
            screen=name;
            timer.removeCallbacksAndMessages(null);
            if(reelDirection!=0)timer.postDelayed(this::reelTick,650);
            else if(endGate!=null)timer.post(this::endTick);
            else timer.postDelayed(this::tick,interval);
        }else if(!target.equals(pkg)||!screen.equals(name))cancel();
    }

    private void tick(){
        if(target==null||screen==null||SystemClock.elapsedRealtime()>=deadline||
           !getSystemService(PowerManager.class).isInteractive()||
           getSystemService(KeyguardManager.class).isKeyguardLocked()||
           !getSystemService(NotificationManager.class).areNotificationsEnabled()){
            cancel();return;
        }
        android.util.DisplayMetrics dm=getResources().getDisplayMetrics();
        float x=dm.widthPixels*.5f;
        Path path=new Path();
        path.moveTo(x,dm.heightPixels*.75f);
        path.lineTo(x,dm.heightPixels*.25f);
        GestureDescription gesture=new GestureDescription.Builder()
            .addStroke(new GestureDescription.StrokeDescription(path,0,350)).build();
        if(!dispatchGesture(gesture,null,null)||--remaining<=0){cancel();return;}
        timer.postDelayed(this::tick,interval);
    }
}
