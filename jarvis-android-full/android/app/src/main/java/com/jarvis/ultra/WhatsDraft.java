package com.jarvis.ultra;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.net.Uri;
import android.telephony.PhoneNumberUtils;
import android.database.Cursor;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import android.widget.*;
import java.util.regex.*;

final class WhatsDraft {
    private static final Pattern COMMAND=Pattern.compile("(?iu)^whatsapp(?:’ta|'ta|tan|’tan|'tan)?\\s+(.+?)\\s+(?:mesaj|yaz|mesaj yaz)(?:\\s*[:：]\\s*|\\s+)(.+)$");
    private static final Pattern SPOKEN=Pattern.compile("(?iu)^(?:whatsapp(?:['’]?(?:ta|tan))?\\s+)?([\\p{L}][\\p{L} .-]{1,55})['’](?:a|e|ya|ye)\\s+(.{2,1800}?)\\s+(?:mesaj\\s+)?yaz[.!]?$");
    static String[] parse(String input){
        Matcher m=COMMAND.matcher(input);
        if(m.matches()&&m.group(2).trim().length()<=1800)return new String[]{m.group(1).trim(),m.group(2).trim()};
        Matcher natural=SPOKEN.matcher(input);
        if(natural.matches())return new String[]{natural.group(1).trim(),natural.group(2).trim()};
        return null;
    }
    static Intent select(){return new Intent(Intent.ACTION_PICK,Phone.CONTENT_URI);}
    static void review(Activity a,Uri person,String message,java.util.function.Consumer<String> read){
        if(person==null||!"content".equals(person.getScheme()))return;
        String name,rawNumber;
        try(Cursor c=a.getContentResolver().query(person,new String[]{Phone.DISPLAY_NAME,Phone.NUMBER},null,null,null)){
            if(c==null||!c.moveToFirst())throw new IllegalArgumentException();
            name=c.getString(0);
            rawNumber=c.getString(1);
        }catch(Exception e){Toast.makeText(a,"Numara uluslararası biçime çevrilemedi. Rehberde ülke kodunu kontrol et.",Toast.LENGTH_LONG).show();return;}
        reviewNumber(a,name,rawNumber,message,read);
    }
    static void reviewNumber(Activity a,String name,String rawNumber,String message,java.util.function.Consumer<String> read){
        String number;
        try{number=PhoneNumberUtils.formatNumberToE164(rawNumber,region(a));if(number==null)throw new IllegalArgumentException();}
        catch(RuntimeException e){Toast.makeText(a,"Numarayı ülke koduyla kaydet.",Toast.LENGTH_LONG).show();return;}
        EditText draft=new EditText(a);draft.setHint("Mesaj taslağı");draft.setText(message);draft.setMaxLines(6);
        LinearLayout layout=new LinearLayout(a);layout.setPadding(28,6,28,10);
        layout.addView(draft,new LinearLayout.LayoutParams(-1,-2));
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle("WhatsApp • "+name).setMessage(
            "Taslağı kontrol et. WhatsApp’ta Gönder’e sen basacaksın; JARVIS teslim edildiğini varsaymaz.")
            .setView(layout).setNegativeButton("İptal",null)
            .setNeutralButton("Sesli oku",null)
            .setPositiveButton("Sohbeti aç",(d,i)->open(a,number,draft.getText().toString().trim())).create();
        dialog.setOnShowListener(b->dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->read.accept(draft.getText().toString())));
        dialog.show();
    }
    private static String region(Activity a){
        try{
            String code=a.getSystemService(android.telephony.TelephonyManager.class).getSimCountryIso();
            if(code!=null&&code.matches("[a-zA-Z]{2}"))return code.toUpperCase(java.util.Locale.ROOT);
        }catch(RuntimeException ignored){}
        return "TR";
    }
    private static void open(Activity a,String number,String text){
        if(text.length()>1800){Toast.makeText(a,"Taslak en fazla 1800 karakter olabilir.",0).show();return;}
        Uri.Builder uri=new Uri.Builder().scheme("https").authority("wa.me").appendPath(number.substring(1));
        if(!text.isEmpty())uri.appendQueryParameter("text",text);
        for(String pkg:new String[]{"com.whatsapp","com.whatsapp.w4b"})try{
            a.startActivity(new Intent(Intent.ACTION_VIEW,uri.build()).setPackage(pkg));return;
        }catch(ActivityNotFoundException ignored){}
        Toast.makeText(a,"WhatsApp veya WhatsApp Business açılamadı. Mesaj gönderilmedi.",Toast.LENGTH_LONG).show();
    }
}
