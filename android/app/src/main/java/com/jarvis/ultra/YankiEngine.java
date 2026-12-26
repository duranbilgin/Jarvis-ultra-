package com.jarvis.ultra;

import android.content.Context;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONObject;

/** The JNI contract is UTF-8 bytes (not Android's modified UTF-8). No Android permission is exposed to C++. */
final class YankiEngine {
    private static boolean loaded;
    private static native boolean start(byte[] model);
    private static native byte[] query(byte[] payload);

    static synchronized boolean ensure(Context context) {
        if(loaded)return true;
        try(DataInputStream in=new DataInputStream(context.getAssets().open("yanki.nlp"))){
            int n=in.available();
            if(n<12 || n>8*1024*1024)return false;
            byte[] model=new byte[n];in.readFully(model);
            System.loadLibrary("yanki");
            loaded=start(model);
        }catch(LinkageError|IOException e){return false;}
        return loaded;
    }
    static JSONObject request(Context context,String op,JSONObject args)throws Exception {
        if(!ensure(context))throw new IOException("Yankı dil motoru açılamadı.");
        byte[] result=query(args.put("op",op).toString().getBytes(StandardCharsets.UTF_8));
        if(result==null || result.length==0)throw new IOException("Geçersiz sonuç");
        return new JSONObject(new String(result,StandardCharsets.UTF_8));
    }
    static JSONObject review(Context context,String text)throws Exception{
        return request(context,"shield",new JSONObject().put("text",text));
    }
    private JSONObject previous;
    private long expires;
    void forget(){previous=null;expires=0;}
    JSONObject think(Context context,String input)throws Exception {
        long now=android.os.SystemClock.elapsedRealtime();
        JSONObject args=new JSONObject().put("text",input).put("today",java.time.LocalDate.now().toString());
        JSONArray lessons=YankiLessons.read(context);
        if(lessons.length()>0)args.put("lessons",lessons);
        if(previous!=null && now<=expires)args.put("previous",previous);
        JSONObject response=request(context,"think",args);
        JSONObject last=response;
        JSONArray steps=response.optJSONArray("steps");
        java.time.Instant instant=java.time.Instant.now();
        WorldClock.fill(response,instant);
        if(steps!=null && steps.length()>0){
            for(int i=0;i<steps.length();i++)WorldClock.fill(steps.getJSONObject(i),instant);
            last=steps.getJSONObject(steps.length()-1);
        }
        forget();
        if("number".equals(last.optString("kind"))){
            previous=new JSONObject().put("value",last.getDouble("value")).put("unit",last.optString("unit"));
            expires=now+300_000;
        }
        return response;
    }
}
