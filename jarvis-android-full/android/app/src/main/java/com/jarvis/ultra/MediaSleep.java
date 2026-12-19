package com.jarvis.ultra;
import android.app.*;
import android.content.*;
import android.media.AudioManager;
import android.os.SystemClock;
import android.view.KeyEvent;
final public class MediaSleep extends BroadcastReceiver {
    private static final int ID=1912;
    private static PendingIntent pending(Context c){
        return PendingIntent.getBroadcast(c,ID,new Intent(c,MediaSleep.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
    }
    static void set(Context c,int minutes){
        if(minutes<1||minutes>240)throw new IllegalArgumentException();
        c.getSystemService(AlarmManager.class).setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,
            SystemClock.elapsedRealtime()+60000L*minutes,pending(c));
    }
    static void clear(Context c){c.getSystemService(AlarmManager.class).cancel(pending(c));}
    @Override public void onReceive(Context c,Intent message){
        AudioManager media=c.getSystemService(AudioManager.class);
        if(media!=null&&media.isMusicActive()){
            media.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_MEDIA_PAUSE));
            media.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP,KeyEvent.KEYCODE_MEDIA_PAUSE));
        }
    }
}
