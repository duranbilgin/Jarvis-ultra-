package com.jarvis.ultra;

import android.content.Context;
import org.json.*;
import java.text.SimpleDateFormat;
import java.util.*;

final class Tickets {
    static String run(Context c,String text,String command)throws Exception {
        String raw=Notes.store(c,"tickets",null);
        JSONArray rows=raw.isEmpty()?new JSONArray():new JSONArray(raw);
        String now=new SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.ROOT).format(new Date());
        if(command.startsWith("arıza ekle ")){
            String[] parts=text.trim().substring(11).split(";",2);
            if(parts.length!=2||!parts[0].trim().toLowerCase(new Locale("tr","TR")).matches("elektrik|tesisat|iklimlendirme|marangozluk")
                ||parts[1].trim().isEmpty()||parts[1].length()>500)
                return "Örnek: arıza ekle elektrik;Koridor lambası. En fazla 500 karakter.";
            rows.put(new JSONObject().put("category",parts[0].trim()).put("text",parts[1].trim()).put("date",now).put("end","Açık"));
            Notes.store(c,"tickets",rows.toString());
            return "Arıza kaydı #"+rows.length();
        }
        if(command.startsWith("arıza kapat ")){
            String number=command.substring(12).trim();
            if(!number.matches("[0-9]{1,5}"))return "Geçerli kayıt numarası gerekli.";
            int index=Integer.parseInt(number)-1;
            if(index<0||index>=rows.length()||!"Açık".equals(rows.getJSONObject(index).getString("end")))return "Açık kayıt bulunamadı.";
            rows.getJSONObject(index).put("end",now);
            Notes.store(c,"tickets",rows.toString());
            return "Kayıt kapatıldı.";
        }
        if(rows.length()==0)return "Arıza kaydı yok.";
        StringBuilder result=new StringBuilder("No;Açılış;Kategori;Açıklama;Kapanış");
        for(int i=rows.length()-1;i>=0;i--){
            JSONObject row=rows.getJSONObject(i);
            result.append("\n").append(i+1);
            for(String key:new String[]{"date","category","text","end"})
                result.append(";").append(row.getString(key).replaceAll("[;|\\r\\n]"," "));
        }
        return result.toString();
    }
}
