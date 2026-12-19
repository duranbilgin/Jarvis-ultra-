package com.jarvis.ultra;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.app.Notification;
public final class JarvisNotificationService extends NotificationListenerService {
 private static volatile JarvisNotificationService active;
 @Override public void onListenerConnected(){super.onListenerConnected();active=this;}
 @Override public void onListenerDisconnected(){active=null;super.onListenerDisconnected();}
 @Override public void onDestroy(){if(active==this)active=null;super.onDestroy();}
 static String appLabel(android.content.Context c,String pkg){
    try{return c.getPackageManager().getApplicationLabel(c.getPackageManager().getApplicationInfo(pkg,0)).toString();}
    catch(android.content.pm.PackageManager.NameNotFoundException e){return pkg;}
 }
 static java.util.List<StatusBarNotification> visible(String filter){
    java.util.List<StatusBarNotification> out=new java.util.ArrayList<>();
    JarvisNotificationService service=active;
    if(service==null||service.getSystemService(android.app.KeyguardManager.class).isKeyguardLocked())return out;
    try{
        StatusBarNotification[] rows=service.getActiveNotifications();
        if(rows==null)return out;
        java.util.Arrays.sort(rows,(l,r)->Long.compare(r.getPostTime(),l.getPostTime()));
        for(StatusBarNotification n:rows){
            if(out.size()>=30)break;
            Notification meta=n.getNotification();
            if(meta.visibility==Notification.VISIBILITY_SECRET||(meta.flags&Notification.FLAG_GROUP_SUMMARY)!=0||
               n.getPackageName().equals(service.getPackageName()))continue;
            if(filter!=null&&!filter.isEmpty()&&!appLabel(service,n.getPackageName()).toLowerCase(Router.TR).contains(filter.toLowerCase(Router.TR))
                &&!n.getPackageName().toLowerCase(Router.TR).contains(filter.toLowerCase(Router.TR)))continue;
            out.add(n);
        }
    }catch(RuntimeException ignored){}
    return out;
 }
 static StatusBarNotification current(String key){
    JarvisNotificationService service=active;
    if(service==null||service.getSystemService(android.app.KeyguardManager.class).isKeyguardLocked())return null;
    try{
        StatusBarNotification[] rows=service.getActiveNotifications(new String[]{key});
        if(rows==null||rows.length!=1)return null;
        StatusBarNotification row=rows[0];
        return key.equals(row.getKey())&&row.getNotification().visibility!=Notification.VISIBILITY_SECRET?row:null;
    }catch(RuntimeException ignored){return null;}
 }
 static Notification.Action replyAction(StatusBarNotification n){
    if(!java.util.Arrays.asList("com.whatsapp","com.whatsapp.w4b","org.telegram.messenger","com.google.android.apps.messaging").contains(n.getPackageName()))return null;
    Notification.Action[] actions=n.getNotification().actions;
    if(actions==null)return null;
    for(Notification.Action action:actions){
        if(action.actionIntent==null||!n.getPackageName().equals(action.actionIntent.getCreatorPackage()))continue;
        android.app.RemoteInput[] inputs=action.getRemoteInputs();
        if(inputs==null||inputs.length!=1||!inputs[0].getAllowFreeFormInput()||inputs[0].isDataOnly())continue;
        if(android.os.Build.VERSION.SDK_INT>=28&&action.getSemanticAction()!=Notification.Action.SEMANTIC_ACTION_REPLY)continue;
        return action;
    }
    return null;
 }
 static String reply(StatusBarNotification original,String text){
    JarvisNotificationService service=active;
    StatusBarNotification n=current(original.getKey());
    if(service==null||n==null||n.getPostTime()!=original.getPostTime()||
        !n.getPackageName().equals(original.getPackageName()))return "Bildirim değişti. Yanıt gönderilmedi.";
    Notification.Action action=replyAction(n);
    if(action==null)return "Bu uygulama bildirimden yanıta izin vermiyor.";
    android.os.Bundle reply=new android.os.Bundle();
    android.app.RemoteInput[] inputs=action.getRemoteInputs();
    reply.putCharSequence(inputs[0].getResultKey(),text);
    android.content.Intent fill=new android.content.Intent();
    android.app.RemoteInput.addResultsToIntent(inputs,fill,reply);
    try{action.actionIntent.send(service,0,fill);return "Yanıt uygulamaya aktarıldı; teslim durumu doğrulanmadı.";}
    catch(android.app.PendingIntent.CanceledException e){return "Bildirim geçersiz. Yanıt gönderilmedi.";}
    catch(RuntimeException e){return "Uygulama yanıtı kabul etmedi.";}
 }
 public static String read(){
 JarvisNotificationService service=active;
 if(service==null)return "Bildirim erişimi etkin değil";
 if(service.getSystemService(android.app.KeyguardManager.class).isKeyguardLocked())return "Bildirimleri okumak için ekran kilidini aç.";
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
