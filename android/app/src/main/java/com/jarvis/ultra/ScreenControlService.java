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
    private int interval, remaining;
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
        target=screen=null;
        getSystemService(NotificationManager.class).cancel(84);
    }

    public static String start(String app,int seconds){
        if(active==null)return "Önce JARVIS erişilebilirlik hizmetini etkinleştirin.";
        if(seconds<5||seconds>120)return "5–120 saniye seçin.";
        return active.begin(app,seconds);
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
            timer.postDelayed(this::tick,interval);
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
