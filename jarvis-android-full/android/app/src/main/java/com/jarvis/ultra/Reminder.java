package com.jarvis.ultra;

import android.app.*;
import android.content.*;
import android.os.SystemClock;

public final class Reminder extends BroadcastReceiver {
    private static final String CHANNEL="jarvis_tasks";
    public static String set(Context context,int minutes,String text){
        NotificationManager manager=context.getSystemService(NotificationManager.class);
        manager.createNotificationChannel(new NotificationChannel(CHANNEL,"Görev hatırlatmaları",NotificationManager.IMPORTANCE_DEFAULT));
        if(!manager.areNotificationsEnabled()||manager.getNotificationChannel(CHANNEL).getImportance()==0)
            return "Hatırlatmalar için bildirim izni gerekli.";
        int id=new java.security.SecureRandom().nextInt(Integer.MAX_VALUE);
        Intent reminder=new Intent(context,Reminder.class).putExtra("text",text).putExtra("id",id);
        PendingIntent alarm=PendingIntent.getBroadcast(context,id,reminder,PendingIntent.FLAG_IMMUTABLE);
        context.getSystemService(AlarmManager.class).setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,
                SystemClock.elapsedRealtime()+minutes*60000L,alarm);
        return "Hatırlatma planlandı. Pil tasarrufu gecikmeye neden olabilir.";
    }

    @Override public void onReceive(Context context,Intent intent){
        NotificationManager manager=context.getSystemService(NotificationManager.class);
        if(!manager.areNotificationsEnabled())return;
        PendingIntent open=PendingIntent.getActivity(context,90,new Intent(context,MainActivity.class),PendingIntent.FLAG_IMMUTABLE);
        Notification note=new Notification.Builder(context,CHANNEL).setContentTitle("JARVIS • Hatırlatma")
            .setSmallIcon(android.R.drawable.ic_popup_reminder).setContentText(intent.getStringExtra("text"))
            .setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(open).setAutoCancel(true).build();
        manager.notify("reminder",intent.getIntExtra("id",0),note);
    }
}
