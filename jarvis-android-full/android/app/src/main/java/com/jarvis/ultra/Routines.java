package com.jarvis.ultra;

import android.content.*;
import java.util.*;

final class Routines {
    private static final Set<String> allowed=new HashSet<>(Arrays.asList(
        "saat kaç","pil durumunu söyle","depolama alanını söyle","ram durumunu söyle",
        "sesi azalt","sesi yükselt","müziği duraklat","müziği devam ettir",
        "feneri aç","feneri kapat","bugünün tarihi"));

    static boolean failed(String result){return result.contains("gerçekleştirilemedi")||result.startsWith("İzinli işlemler")||result.startsWith("Rutin adı geçersiz")||result.startsWith("Rutin bulunamadı");}

    static String run(Context context,String command){
        SharedPreferences prefs=context.getSharedPreferences("routines",0);
        if(command.equals("rutinleri listele"))return prefs.getAll().toString();
        String[] parts=command.substring(6).split("=",2);
        String name=parts[0].trim();
        if(!name.matches("[\\p{L}0-9 ]{1,40}"))return "Rutin adı geçersiz.";
        if(parts.length==1&&!prefs.contains(name))return "Rutin bulunamadı.";
        String body=parts.length==2?parts[1]:prefs.getString(name,"");
        String[] steps=body.split(";",-1);
        if(steps.length>8)return "En fazla 8 adım seçin.";
        for(String step:steps)if(!allowed.contains(step.trim()))return "İzinli işlemler: "+allowed;
        if(parts.length==2)return prefs.edit().putString(name,body).commit()?"Rutin kaydedildi.":"Kayıt başarısız.";
        StringBuilder result=new StringBuilder();
        for(String step:steps){
            String answer=DeviceCommands.execute(context,step.trim());
            result.append(answer).append("\n");
            if(answer.contains("gerçekleştirilemedi"))break;
        }
        return result.toString();
    }
}
