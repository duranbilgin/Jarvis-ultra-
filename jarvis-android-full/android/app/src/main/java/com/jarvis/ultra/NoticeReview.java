package com.jarvis.ultra;

import android.app.*;
import android.content.*;
import android.widget.*;
import android.service.notification.StatusBarNotification;
import java.util.*;

final class NoticeReview {
    static void show(Activity a,String filter,java.util.function.Consumer<String> speak){
        List<StatusBarNotification> list=JarvisNotificationService.visible(filter);
        if(list.isEmpty()){
            Toast.makeText(a,"Eşleşen bildirim yok veya bildirim erişimi kapalı.",Toast.LENGTH_LONG).show();return;
        }
        String[] rows=new String[list.size()];
        for(int i=0;i<rows.length;i++){StatusBarNotification n=list.get(i);
            rows[i]=JarvisNotificationService.appLabel(a,n.getPackageName())+" • "+title(n);}
        new AlertDialog.Builder(a).setTitle("Etkin bildirimler").setItems(rows,(d,i)->details(a,list.get(i),speak))
            .setPositiveButton("Kapat",null).show();
    }
    private static String title(StatusBarNotification n){
        CharSequence title=n.getNotification().extras.getCharSequence(Notification.EXTRA_TITLE);
        return title==null?"Başlıksız":title.toString();
    }
    private static String body(StatusBarNotification n){
        CharSequence text=n.getNotification().extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
        if(text==null)text=n.getNotification().extras.getCharSequence(Notification.EXTRA_TEXT);
        return text==null?"Mesaj içeriği görünmüyor.":DocumentText.preview(text.toString());
    }
    private static void details(Activity a,StatusBarNotification snapshot,java.util.function.Consumer<String> speak){
        StatusBarNotification n=JarvisNotificationService.current(snapshot.getKey());
        if(n==null){Toast.makeText(a,"Bu bildirim artık etkin değil.",0).show();return;}
        String who=JarvisNotificationService.appLabel(a,n.getPackageName())+" • "+title(n);
        String details=body(n);
        AlertDialog.Builder card=new AlertDialog.Builder(a).setTitle(who).setMessage(details)
            .setNeutralButton("Sesli oku",(d,i)->speak.accept(details))
            .setNegativeButton("Kapat",null);
        if(JarvisNotificationService.replyAction(n)!=null)card.setPositiveButton("Yanıt yaz",(d,i)->draft(a,n,who,speak));
        card.show();
    }
    private static void draft(Activity a,StatusBarNotification n,String who,java.util.function.Consumer<String> speak){
        EditText message=new EditText(a);
        message.setHint("Sesle yazmak için klavyenin mikrofonunu kullanabilirsin.");
        message.setMaxLines(5);
        LinearLayout row=new LinearLayout(a);row.setPadding(26,8,26,8);row.addView(message,new LinearLayout.LayoutParams(-1,-2));
        new AlertDialog.Builder(a).setTitle(who).setView(row).setNegativeButton("İptal",null)
            .setPositiveButton("Önizle",(d,i)->{
                String value=message.getText().toString().trim();
                if(value.isEmpty()||value.length()>1800){Toast.makeText(a,"1–1800 karakterlik bir yanıt yaz.",0).show();return;}
                AlertDialog confirm=new AlertDialog.Builder(a).setTitle("Yanıt gönderilsin mi?")
                    .setMessage(who+"\n\n"+value).setNegativeButton("Vazgeç",null)
                    .setNeutralButton("Sesli oku",null).setPositiveButton("Gönder",(x,y)->{
                        String sent=JarvisNotificationService.reply(n,value);
                        Toast.makeText(a,sent,Toast.LENGTH_LONG).show();
                    }).create();
                confirm.setOnShowListener(x->confirm.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->speak.accept(value)));
                confirm.show();
            }).show();
    }
}
