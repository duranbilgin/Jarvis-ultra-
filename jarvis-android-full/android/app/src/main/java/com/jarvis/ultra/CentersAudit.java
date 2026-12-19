package com.jarvis.ultra;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;

/** Small, encrypted local metadata log. Never stores command text, contacts, or model output. */
final class CentersAudit {
    private static final String STORE="local_audit";
    static synchronized JSONArray history(Context c)throws Exception{
        String saved=Notes.store(c,STORE,null);
        return new JSONArray(saved.isEmpty()?"[]":saved);
    }
    static synchronized void command(Context c,String command,long elapsed,boolean failure){
        String category="Cihaz komutu";
        String text=command==null?"":command.toLowerCase(java.util.Locale.forLanguageTag("tr-TR"));
        if(text.contains("mesaj")||text.contains("whatsapp"))category="Mesaj işlemi";
        else if(text.contains(" ara")||text.startsWith("ara "))category="Arama işlemi";
        else if(text.contains("not")||text.contains("hafıza"))category="Hafıza işlemi";
        else if(text.startsWith("rutin "))category="Rutin";
        append(c,category,Math.max(0,Math.min(elapsed,120_000)),failure);
    }
    static synchronized void append(Context c,String category,long elapsed,boolean failure){
        try{
            JSONArray before=history(c),after=new JSONArray();
            for(int i=Math.max(0,before.length()-39);i<before.length();i++)after.put(before.getJSONObject(i));
            after.put(new JSONObject().put("kind",category).put("when",System.currentTimeMillis())
                .put("ms",elapsed).put("failure",failure));
            Notes.store(c,STORE,after.toString());
        }catch(Exception ignored){}
    }
}
