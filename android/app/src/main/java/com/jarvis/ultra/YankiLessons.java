package com.jarvis.ultra;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;

/** The only mutable format is a list of nickname + read-only target pairs. */
final class YankiLessons {
    static final String SLOT="yanki_lessons";
    static final String[] IDS={"saat","tarih","pil","bellek","disk","durum"};
    static final String[] TITLES={"Saat","Tarih","Pil","RAM","Depolama","Cihaz özeti"};
    private static String cached;

    static String label(String id) {
        for(int i=0;i<IDS.length;i++)if(id.equals(IDS[i]))return TITLES[i];
        return "";
    }
    static synchronized void invalidate(){cached=null;}
    static synchronized JSONArray read(Context context)throws Exception{
        if(cached==null){
            String value=context.getSharedPreferences(SLOT,0).contains("encrypted")?Notes.store(context,SLOT,null):"";
            if(value.isEmpty())value="[]";
            validate(context,value);
            cached=value;
        }
        return new JSONArray(cached);
    }
    static void validate(Context context,String data)throws Exception{
        JSONObject check=YankiEngine.request(context,"lessons",new JSONObject().put("lessons",new JSONArray(data)));
        if(!check.getBoolean("ok"))throw new IllegalArgumentException(check.getString("answer"));
    }
    static synchronized void change(Context context,JSONArray snapshot,JSONObject append,int remove)throws Exception {
        JSONArray fresh=read(context);
        if(!snapshot.toString().equals(fresh.toString()))throw new IOException("Kayıt değişti.");
        if(append!=null)fresh.put(append);
        else if(remove>=0&&remove<fresh.length())fresh.remove(remove);
        else throw new IOException();
        String data=fresh.toString();
        validate(context,data);
        Notes.replace(context,SLOT,data);
        cached=data;
    }
}
