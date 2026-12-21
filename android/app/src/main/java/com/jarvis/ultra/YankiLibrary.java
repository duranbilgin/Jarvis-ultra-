package com.jarvis.ultra;

import android.content.Context;
import java.io.IOException;
import org.json.JSONArray;
import org.json.JSONObject;

/** Each install has a separate Android Keystore and a separate encrypted store. */
final class YankiLibrary {
    static final String SLOT="yanki_library";
    static final int MAX=20, SIZE=6000, TITLE=56;
    static JSONArray decode(String text)throws Exception{
        JSONArray rows=text.isEmpty()?new JSONArray():new JSONArray(text);
        if(rows.length()>MAX || text.length()>64000)throw new IOException();
        for(int i=0;i<rows.length();i++){
            JSONObject doc=rows.getJSONObject(i);
            String title=doc.getString("title"),body=doc.getString("text");
            if(title.trim().isEmpty()||title.length()>TITLE||body.trim().isEmpty()||body.length()>SIZE)throw new IOException();
        }
        return rows;
    }
    static JSONArray read(Context app)throws Exception{
        return decode(Notes.store(app,SLOT,null));
    }
    static synchronized void replace(Context app,JSONArray snapshot,int index,JSONObject next)throws Exception{
        JSONArray rows=read(app);
        if(!snapshot.toString().equals(rows.toString()))throw new IOException("Kaynak değişti.");
        if(index<0)rows.put(next);
        else if(next==null)rows.remove(index);
        else rows.put(index,next);
        Notes.replace(app,SLOT,decode(rows.toString()).toString());
    }
    static JSONObject doc(String title,String text)throws Exception{
        return new JSONObject().put("title",title.trim()).put("text",text.trim());
    }
}
