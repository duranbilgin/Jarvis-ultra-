package com.jarvis.ultra;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.json.*;
public final class LocalAssistant {
 public static String models(){
    HttpURLConnection c=null;
    try{
        c=(HttpURLConnection)new URL("http://127.0.0.1:11434/api/tags").openConnection(Proxy.NO_PROXY);
        c.setInstanceFollowRedirects(false);c.setConnectTimeout(4000);c.setReadTimeout(4000);
        ByteArrayOutputStream output=new ByteArrayOutputStream();
        try(InputStream in=c.getInputStream()){
            byte[] buf=new byte[4096];int n;
            while((n=in.read(buf))!=-1){if(output.size()+n>1048576)return "Liste çok büyük.";output.write(buf,0,n);}
        }
        JSONArray items=new JSONObject(output.toString("UTF-8")).getJSONArray("models");
        StringBuilder result=new StringBuilder();
        for(int i=0;i<items.length();i++){
            JSONObject model=items.getJSONObject(i);
            result.append(model.getString("name")).append(" • ").append(model.getLong("size")/1048576)
                  .append(" MiB • ").append(model.getString("digest")).append("\n");
        }
        return result.length()==0?"Kurulu model yok.":result.toString();
    }catch(Exception e){return "Yerel model listesi alınamadı.";}
    finally{if(c!=null)c.disconnect();}
 }
 public static String chat(String text){return ask(text,null);}
 public static String ask(String text,String image){
 HttpURLConnection c=null;
 try{
 c=(HttpURLConnection)new URL("http://127.0.0.1:11434/api/chat").openConnection(Proxy.NO_PROXY);
 c.setInstanceFollowRedirects(false);c.setConnectTimeout(5000);c.setReadTimeout(90000);c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");
 JSONArray messages=new JSONArray().put(new JSONObject().put("role","system").put("content","Türkçe yanıt ver. Cihaz işlemi yaptığını iddia etme.")).put(new JSONObject().put("role","user").put("content",text));
 if(image!=null)messages.getJSONObject(1).put("images",new JSONArray().put(image));
 byte[] body=new JSONObject().put("model",image==null?"qwen2.5:3b":"gemma3:4b").put("messages",messages).put("stream",false).toString().getBytes(StandardCharsets.UTF_8);
 try(OutputStream out=c.getOutputStream()){out.write(body);}
 if(c.getResponseCode()!=200)return "Yerel model yanıt vermedi";
 ByteArrayOutputStream out=new ByteArrayOutputStream();try(InputStream in=c.getInputStream()){byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1){if(out.size()+n>1048576)return "Yanıt çok büyük";out.write(buf,0,n);}}
 return new JSONObject(out.toString("UTF-8")).getJSONObject("message").getString("content");
 }catch(Exception e){return "Telefondaki yerel model sunucusu hazır değil.";}finally{if(c!=null)c.disconnect();}
 }
}
