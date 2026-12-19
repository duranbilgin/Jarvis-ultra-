package com.jarvis.ultra;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import android.telephony.PhoneNumberUtils;
import android.telephony.TelephonyManager;
import android.app.KeyguardManager;
import android.content.pm.PackageManager;
import android.widget.Toast;
import java.util.*;
import java.util.function.BooleanSupplier;

final class ContactDial {
    static final class Choice {
        final String name,number;
        final int rank;
        Choice(String display,String value,int score){name=display;number=value;rank=score;}
    }

    static void open(Activity a,String number){
        if(number==null||!number.matches("[+0-9 ().-]{3,40}")){
            Toast.makeText(a,"Geçerli bir telefon numarası seçin.",Toast.LENGTH_LONG).show();return;
        }
        String clean=PhoneNumberUtils.normalizeNumber(number);
        if(!clean.matches("\\+?[0-9]{3,18}"))return;
        try{a.startActivity(new Intent(Intent.ACTION_DIAL,Uri.fromParts("tel",clean,null)));}
        catch(Exception e){Toast.makeText(a,"Telefon uygulaması açılamadı.",Toast.LENGTH_LONG).show();}
    }

    static String direct(Activity a,String number){
        if(number==null||!number.matches("[+0-9 ().-]{3,40}"))return "Geçerli bir telefon numarası bulunamadı.";
        String clean=PhoneNumberUtils.normalizeNumber(number);
        if(!clean.matches("\\+?[0-9]{7,15}")){
            open(a,number);
            return "Kısa veya özel numara için arama ekranı açıldı.";
        }
        if(a.checkSelfPermission(android.Manifest.permission.CALL_PHONE)!=PackageManager.PERMISSION_GRANTED)
            return "Doğrudan arama için telefon izni gerekli.";
        KeyguardManager lock=a.getSystemService(KeyguardManager.class);
        if(lock!=null&&lock.isKeyguardLocked())return "Aramak için önce ekran kilidini aç.";
        try{
            TelephonyManager phone=a.getSystemService(TelephonyManager.class);
            if(android.os.Build.VERSION.SDK_INT>=29&&phone!=null&&phone.isEmergencyNumber(clean)){
                open(a,number);
                return "Acil numara için arama ekranı açıldı.";
            }
        }catch(RuntimeException ignored){}
        try{
            a.startActivity(new Intent(Intent.ACTION_CALL,Uri.fromParts("tel",clean,null)));
            return null;
        }catch(SecurityException | android.content.ActivityNotFoundException e){
            return "Doğrudan arama başlatılamadı. Telefon iznini ve arama uygulamasını kontrol et.";
        }
    }

    static void pick(Activity a){
        try{a.startActivityForResult(new Intent(Intent.ACTION_PICK,Phone.CONTENT_URI),101);}
        catch(Exception e){Toast.makeText(a,"Kişi seçici açılamadı.",Toast.LENGTH_LONG).show();}
    }

    static void picked(Activity a,Uri uri){
        try(Cursor c=a.getContentResolver().query(uri,new String[]{Phone.NUMBER},null,null,null)){
            if(c!=null&&c.moveToFirst())open(a,c.getString(0));
        }catch(Exception e){Toast.makeText(a,"Seçilen numara okunamadı.",Toast.LENGTH_LONG).show();}
    }

    static void lookup(Activity a,CallTarget target,BooleanSupplier valid,java.util.function.BiConsumer<List<Choice>,Boolean> result){
        new Thread(()->{
            Map<String,Choice> found=new LinkedHashMap<>();
            boolean failed=false;
            try(Cursor c=a.getContentResolver().query(Phone.CONTENT_URI,
                    new String[]{Phone.CONTACT_ID,Phone.DISPLAY_NAME,Phone.NUMBER},null,null,Phone.DISPLAY_NAME+" ASC")){
                if(c==null)throw new IllegalStateException();
                while(c.moveToNext()){
                    String name=c.getString(1),number=c.getString(2);
                    int score=target.score(name);
                    if(score==0||number==null||!number.matches("[+0-9 ().-]{3,40}"))continue;
                    String normalized=PhoneNumberUtils.normalizeNumber(number);
                    if(normalized.matches("\\+?[0-9]{3,18}"))
                        found.put(c.getLong(0)+"/"+normalized,new Choice(name,number,score));
                }
            }catch(Exception e){failed=true;}
            List<Choice> matches=new ArrayList<>(found.values());
            matches.sort((l,r)->Integer.compare(r.rank,l.rank));
            final boolean error=failed;
            a.runOnUiThread(()->{
                if(a.isFinishing()||a.isDestroyed()||!valid.getAsBoolean())return;
                result.accept(matches,error);
            });
        },"contact-search").start();
    }
}
