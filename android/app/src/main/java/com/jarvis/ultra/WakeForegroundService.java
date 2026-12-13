package com.jarvis.ultra;
import android.app.*;
import android.content.*;
import android.os.*;
public final class WakeForegroundService extends Service {
 private WakeListener listener;
 private static final String CHANNEL="jarvis_listening";
 @Override public int onStartCommand(Intent intent,int flags,int id){
 if(intent!=null&&"STOP".equals(intent.getAction())){stopSelf();return START_NOT_STICKY;}
 if(listener!=null)return START_NOT_STICKY;
 NotificationManager manager=getSystemService(NotificationManager.class);
 manager.createNotificationChannel(new NotificationChannel(CHANNEL,"JARVIS mikrofon",NotificationManager.IMPORTANCE_LOW));
 PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,WakeForegroundService.class).setAction("STOP"),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
 PendingIntent open=PendingIntent.getActivity(this,2,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
 Notification notification=new Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_btn_speak_now).setContentTitle("JARVIS dinleme açık").setContentText("Mikrofon etkin. İstediğiniz zaman durdurabilirsiniz.").setContentIntent(open).setOngoing(true).addAction(new Notification.Action.Builder(null,"Durdur",stop).build()).build();
 try{startForeground(81,notification);}catch(Exception e){stopSelf();return START_NOT_STICKY;}
 listener=new WakeListener(this,new WakeListener.Callback(){
 public void command(String text){
 // Background recognition never executes device commands directly.
 Intent review=new Intent(WakeForegroundService.this,MainActivity.class).putExtra("review_command",text);
 PendingIntent pending=PendingIntent.getActivity(WakeForegroundService.this,3,review,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
 manager.notify(82,new Notification.Builder(WakeForegroundService.this,CHANNEL).setSmallIcon(android.R.drawable.ic_btn_speak_now).setContentTitle("JARVIS komut algıladı").setContentText("Komutu incelemek için dokunun").setContentIntent(pending).setAutoCancel(true).build());
 stopSelf();
 }
 public void status(String text){if(text.contains("hazır değil")||text.contains("başlatılamadı")||text.contains("model gerekli"))stopSelf();}
 });
 listener.start();return START_NOT_STICKY;
 }
 @Override public void onDestroy(){if(listener!=null)listener.stop();stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();}
 @Override public IBinder onBind(Intent i){return null;}
}
