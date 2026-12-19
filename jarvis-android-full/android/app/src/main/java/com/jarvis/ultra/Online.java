package com.jarvis.ultra;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

final class Online {
    private volatile HttpsURLConnection connection;
    private volatile boolean stopped;

    void stop(){
        stopped=true;
        HttpsURLConnection active=connection;
        if(active!=null)new Thread(active::disconnect).start();
    }

    static URL endpoint(String address)throws Exception {
        URL url=new URI(address).toURL();
        if(!"https".equals(url.getProtocol())||url.getHost().isEmpty()||url.getUserInfo()!=null||
           url.getQuery()!=null||url.getRef()!=null)throw new IOException();
        return url;
    }

    String stream(JSONObject settings,String prompt,Consumer<String> emit){
        int length=0;
        try{
            HttpsURLConnection c=(HttpsURLConnection)endpoint(settings.getString("url")).openConnection();
            connection=c;
            if(stopped)return "Durduruldu.";
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(10000);
            c.setReadTimeout(45000);
            c.setDoOutput(true);
            c.setRequestMethod("POST");
            boolean claude=settings.getString("url").equals("https://api.anthropic.com/v1/messages");
            if(claude){
                c.setRequestProperty("x-api-key",settings.getString("key"));
                c.setRequestProperty("anthropic-version","2023-06-01");
            }else c.setRequestProperty("Authorization","Bearer "+settings.getString("key"));
            c.setRequestProperty("Content-Type","application/json");
            c.setRequestProperty("Accept","text/event-stream");
            String language="Varsayılan yanıt dilin Türkçe. Kullanıcı başka dilde çeviri isterse o dili kullan.";
            JSONArray messages=new JSONArray();
            if(!claude)messages.put(new JSONObject().put("role","system").put("content",language));
            messages.put(new JSONObject().put("role","user").put("content",prompt));
            JSONObject request=new JSONObject().put("model",settings.getString("model")).put("stream",true).put("messages",messages);
            if(claude)request.put("max_tokens",1200).put("system",language);
            try(OutputStream out=c.getOutputStream()){out.write(request.toString().getBytes(StandardCharsets.UTF_8));}
            int status=c.getResponseCode();
            if(status==401)return "401 • API anahtarı geçersiz.";
            if(status==403)return "403 • Model erişimi reddedildi.";
            if(status==429)return "429 • Kota veya istek sınırı aşıldı.";
            if(status!=200)return "Sağlayıcı HTTP "+status+" döndürdü.";
            try(BufferedReader reader=new BufferedReader(new InputStreamReader(c.getInputStream(),StandardCharsets.UTF_8))){
                String line;
                int total=0;
                while(!stopped&&(line=reader.readLine())!=null){
                    total+=line.length()+1;
                    if(total>2000000)return "Yanıt sınırı aşıldı.";
                    if(!line.startsWith("data:"))continue;
                    String value=line.substring(5).trim();
                    if(value.equals("[DONE]"))return length==0?"Boş yanıt.":"";
                    JSONObject item=new JSONObject(value);
                    if(claude){
                        String type=item.optString("type");
                        if(type.equals("message_stop"))return length>0?"":"Boş yanıt.";
                        if(type.equals("error"))return "Sağlayıcı yanıtı kesildi.";
                        if(!type.equals("content_block_delta"))continue;
                        String text=item.getJSONObject("delta").optString("text","");
                        length+=text.length();
                        if(length>32000)return "Yanıt sınırı aşıldı.";
                        if(!text.isEmpty())emit.accept(text);
                        continue;
                    }
                    JSONArray choices=item.getJSONArray("choices");
                    if(choices.length()==0)continue;
                    JSONObject delta=choices.getJSONObject(0).getJSONObject("delta");
                    if(delta.isNull("content"))continue;
                    String part=delta.getString("content");
                    length+=part.length();
                    if(length>32000)return "Yanıt sınırı aşıldı.";
                    if(!part.isEmpty())emit.accept(part);
                }
            }
            return length==0?"Boş yanıt.":"Akış tamamlanmadan kesildi.";
        }catch(SocketTimeoutException e){return "Sağlayıcı zaman aşımına uğradı.";}
        catch(Exception e){return "Bağlantı veya yanıt biçimi hatası.";}
        finally{if(connection!=null)connection.disconnect();connection=null;}
    }
}
