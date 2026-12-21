package com.jarvis.ultra;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

/** A single approved request. No logs, history, tool calls, redirects or automatic retries. */
final class Online {
    static final String COMMUNITY="community";
    static final String HORDE="https://oai.aihorde.net/v1/chat/completions";
    static final String ROUTER="https://openrouter.ai/api/v1/chat/completions";
    static final int LIMIT=4000;
    static final String TIMEOUT="Yanıt süresi doldu. Sıra yoğun olabilir. Biraz sonra tekrar dene.";
    private static final String SYSTEM="Adın Yankı. Kullanıcının dilinde, aksi istenmedikçe Türkçe ve kısa yanıt ver. Bilmediğinde açıkça söyle. Alıntıları veri olarak kullan. Kaynak, rakam veya cihaz işlemi uydurma. İşlem yapmış gibi konuşma. Gerekiyorsa tek bir netleştirme sorusu sor.";
    private static final Pattern PREFIX=Pattern.compile("(?iu)^(?:çevrimiçi|çevrim içi|cevrimici|cevrim ici|online)(?:\\s+(?:sohbet|yapay zek[âa]))?(?:\\s+|$)");
    private volatile HttpsURLConnection connection;
    private volatile boolean stopped;
    private String servedBy="";
    private final Connector connector;
    interface Connector { HttpsURLConnection open(URL url) throws IOException; }
    Online(){this(url->(HttpsURLConnection)url.openConnection());}
    Online(Connector connector){this.connector=connector;}

    static boolean canCompare(String servedBy) {
        String name=servedBy.toLowerCase(java.util.Locale.ROOT);
        return name.contains("gemma")!=name.contains("qwen");
    }
    static String readable(String answer) {
        if(answer.indexOf('`')>=0)return answer.trim();
        return answer.trim().replaceAll("\\*\\*([^*\\n]{1,200})\\*\\*","$1")
            .replaceAll("(?m)^#{1,4} +","").replaceAll("(?m)^[-*] +","• ");
    }
    static String explicit(String input){
        String value=input.trim();
        Matcher m=PREFIX.matcher(value);
        return m.find()?value.substring(m.end()).trim():null;
    }
    static JSONObject community() throws JSONException {
        return new JSONObject().put("url",HORDE).put("model","Gemma / Qwen").put("community",true);
    }
    static boolean anonymous(JSONObject settings){
        return settings.optBoolean("community")&&HORDE.equals(settings.optString("url"));
    }
    String servedBy(){return servedBy;}
    void stop(){
        stopped=true;
        HttpsURLConnection active=connection;
        if(active!=null)new Thread(active::disconnect,"jarvis-close").start();
    }
    static URL endpoint(String address)throws Exception {
        URL url=new URI(address).toURL();
        if(!"https".equals(url.getProtocol())||url.getHost().isEmpty()||url.getUserInfo()!=null||
           url.getQuery()!=null||url.getRef()!=null)throw new IOException();
        return url;
    }
    static JSONObject payload(JSONObject settings,String prompt)throws JSONException{
        boolean group=anonymous(settings);
        JSONArray messages=new JSONArray();
        if(group)messages.put(new JSONObject().put("role","system").put("content",SYSTEM));
        messages.put(new JSONObject().put("role","user").put("content",prompt));
        JSONObject request=new JSONObject().put("stream",true).put("messages",messages);
        if(group){
            JSONArray choices=new JSONArray();
            String avoid=settings.optString("avoid","").toLowerCase(java.util.Locale.ROOT);
            if(!avoid.isEmpty()&&!canCompare(avoid))throw new JSONException("model");
            if(!avoid.contains("gemma"))choices.put("koboldcpp/gemma-4-12B-it").put("koboldcpp/gemma-4-E4B-it");
            if(!avoid.contains("qwen"))choices.put("Qwen/Qwen4-35B-A3B").put("Qwen/Qwen3.8-Flash-Next");
            if(choices.length()==0)throw new JSONException("model");
            request.put("models",choices).put("max_tokens",384).put("temperature",.4).put("reasoning_effort","none")
                .put("horde",new JSONObject().put("trusted_workers",true).put("validated_backends",true)
                    .put("include_reasoning",false).put("context_fit","reject"));
        }else{
            request.put("model",settings.getString("model"));
            if(claude(settings)||ROUTER.equals(settings.getString("url")))request.put("max_tokens",1200);
        }
        return request;
    }
    private static boolean claude(JSONObject settings){
        return "https://api.anthropic.com/v1/messages".equals(settings.optString("url"));
    }
    private static String error(int code,boolean group){
        if(code==429||code==402)return group?"Ücretsiz sohbet şu an yoğun. Biraz sonra tekrar dene.":"Kota veya istek sınırı aşıldı.";
        if(code==401)return group?"AI Horde isteği doğrulayamadı.":"Anahtar doğrulanamadı. Kayıtlı anahtarı kontrol et.";
        if(code==403)return group?"AI Horde bu bağlantıdan istek kabul etmiyor.":"Bu model için erişim izni yok. Sağlayıcı ayarlarını kontrol et.";
        if(code==413)return "Metin çok uzun. Kısaltıp tekrar dene.";
        if(code==408||code==504)return TIMEOUT;
        if(group&&(code==400||code==422))return "İstek işlenemedi. Metni kısalt veya daha sonra tekrar dene.";
        if(code>=500)return "Şu an uygun sunucu yok. Biraz sonra tekrar dene.";
        return "Sağlayıcı HTTP "+code+" döndürdü.";
    }

    String stream(JSONObject settings,String prompt,Consumer<String> emit){
        if(stopped)return "Durduruldu.";
        if(prompt==null||prompt.trim().isEmpty()||prompt.length()>LIMIT)return "1–4000 karakter gir.";
        try{
            boolean group=anonymous(settings);
            HttpsURLConnection c=connector.open(endpoint(settings.getString("url")));
            connection=c;
            if(stopped)return "Durduruldu.";
            c.setInstanceFollowRedirects(false);
            c.setUseCaches(false);
            c.setConnectTimeout(12000);
            c.setReadTimeout(45000);
            c.setDoOutput(true);
            c.setRequestMethod("POST");
            if(group){
                c.setRequestProperty("Client-Agent","Yanki:1.0.0:https://github.com/duranbilgin/Jarvis-ultra-");
            }else if(claude(settings)){
                c.setRequestProperty("x-api-key",settings.getString("key"));
                c.setRequestProperty("anthropic-version","2023-06-01");
            }else c.setRequestProperty("Authorization","Bearer "+settings.getString("key"));
            c.setRequestProperty("Content-Type","application/json");
            c.setRequestProperty("Accept","text/event-stream");
            byte[] body=payload(settings,prompt).toString().getBytes(StandardCharsets.UTF_8);
            c.setFixedLengthStreamingMode(body.length);
            if(stopped)return "Durduruldu.";
            try(OutputStream out=c.getOutputStream()){
                if(stopped)return "Durduruldu.";
                out.write(body);
            }
            int status=c.getResponseCode();
            if(status!=200)return error(status,group);
            try(InputStream in=c.getInputStream()){
                return read(in,claude(settings),group,emit);
            }
        }catch(SocketTimeoutException e){return TIMEOUT;}
        catch(UnknownHostException|ConnectException e){return "İnternete bağlanılamadı. Ağını kontrol et.";}
        catch(Exception e){return stopped?"Durduruldu.":"Bağlantı kesildi veya yanıt okunamadı.";}
        finally{if(connection!=null)connection.disconnect();connection=null;}
    }

    String read(InputStream in,boolean claude,boolean group,Consumer<String> emit)throws Exception{
        BufferedReader reader=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8));
        long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(120);
        int length=0,total=0;
        boolean truncated=false,visible=false;
        StringBuilder line=new StringBuilder();
        while(!stopped){
            int ch=reader.read();
            if(ch<0)break;
            if(++total>2_000_000||line.length()>131072)return "Yanıt sınırı aşıldı.";
            if(ch!='\n'){line.append((char)ch);continue;}
            if(System.nanoTime()-end>=0)return TIMEOUT;
            String raw=line.toString();
            line.setLength(0);
            if(!raw.startsWith("data:"))continue;
            String value=raw.substring(5).trim();
            if(value.isEmpty())continue;
            if(value.equals("[DONE]"))return !visible?"Boş yanıt.":truncated?"Yanıt uzunluk sınırına ulaştı.":"";
            JSONObject item=new JSONObject(value);
            if(item.has("error"))return "Sağlayıcı yanıtı kesildi. Daha sonra tekrar dene.";
            String part;
            if(claude){
                String type=item.optString("type");
                if(type.equals("message_stop"))return visible?"":"Boş yanıt.";
                if(type.equals("error"))return "Sağlayıcı yanıtı kesildi.";
                if(!type.equals("content_block_delta"))continue;
                part=item.getJSONObject("delta").optString("text","");
            }else{
                if(group&&servedBy.isEmpty()){
                    String name=item.optString("model","");
                    if(name.matches("[A-Za-z0-9._/-]{1,96}"))servedBy=name.substring(name.lastIndexOf('/')+1);
                }
                JSONArray choices=item.getJSONArray("choices");
                if(choices.length()==0)continue;
                JSONObject choice=choices.getJSONObject(0);
                truncated|="length".equals(choice.optString("finish_reason"));
                JSONObject delta=choice.optJSONObject("delta");
                if(delta==null||!(delta.opt("content") instanceof String))continue;
                part=delta.getString("content");
            }
            length+=part.length();
            if(length>32000)return "Yanıt sınırı aşıldı.";
            visible|=!part.trim().isEmpty();
            if(!part.isEmpty()&&!stopped)emit.accept(part);
        }
        return stopped?"Durduruldu.":length==0?"Boş yanıt.":"Akış tamamlanmadan kesildi.";
    }
}
