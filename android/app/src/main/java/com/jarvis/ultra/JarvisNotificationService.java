package com.jarvis.ultra;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.app.Notification;
public final class JarvisNotificationService extends NotificationListenerService {
 private static volatile JarvisNotificationService active;
 @Override public void onListenerConnected(){super.onListenerConnected();active=this;}
 @Override public void onListenerDisconnected(){active=null;super.onListenerDisconnected();}
 @Override public void onDestroy(){if(active==this)active=null;super.onDestroy();}
 public static String read(){
 JarvisNotificationService service=active;
 if(service==null)return "Bildirim erişimi etkin değil";
 try{
 StatusBarNotification[] notifications=service.getActiveNotifications();
 if(notifications==null||notifications.length==0)return "Yeni bildirim yok";
 StringBuilder result=new StringBuilder();int count=0;
 for(StatusBarNotification n:notifications){
 Notification item=n.getNotification();
 if(item.visibility==Notification.VISIBILITY_SECRET)continue;
 CharSequence title=item.extras.getCharSequence(Notification.EXTRA_TITLE);
 if(title==null)continue;
 result.append(title).append(". ");
 if(++count>=10)break;
 }
 return result.length()==0?"Okunabilir bildirim yok":result.toString();
 }catch(Exception e){return "Bildirimler okunamadı";}
 }
}
