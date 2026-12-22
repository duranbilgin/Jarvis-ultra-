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

    private static final String[] MODELS={"koboldcpp/gemma-4-12B-it","koboldcpp/gemma-4-E4B-it",
        "Qwen/Qwen4-35B-A3B","Qwen/Qwen3.8-Flash-Next"};
    private static final String SECONDARY="koboldcpp/Llama-3.2-3B-Instruct";
    static final String UNVERIFIED="Farklı bir modelden yanıt geldiği doğrulanamadı.";
    private static String shortName(String name){return name.substring(name.lastIndexOf('/')+1);}
    private static String family(String model){
        String label=shortName(model).toLowerCase(java.util.Locale.ROOT);
        String selected="";
        for(String name:new String[]{"Gemma","Qwen","Llama"}){
            String prefix=name.toLowerCase(java.util.Locale.ROOT);
            if(!label.contains(prefix))continue;
            if(!selected.isEmpty()||!label.startsWith(prefix))return "";
            selected=name;
        }
        return selected;
    }
    static boolean canCompare(String servedBy){return !family(servedBy).isEmpty();}
    private static JSONArray choicesFor(String avoid)throws JSONException{
        String previous=family(avoid);
        if(!avoid.isEmpty()&&previous.isEmpty())throw new JSONException("model");
        JSONArray models=new JSONArray();
        for(String name:MODELS)if(!family(name).equals(previous))models.put(name);
        if(!avoid.isEmpty()&&!family(SECONDARY).equals(previous))models.put(SECONDARY);
        return models;
    }
    static String alternatives(String avoid)throws JSONException{
        java.util.LinkedHashSet<String> names=new java.util.LinkedHashSet<>();
        JSONArray choices=choicesFor(avoid);
        for(int i=0;i<choices.length();i++)names.add(family(choices.getString(i)));
        return String.join(" veya ",names);
    }
    private static boolean allowed(JSONArray choices,String reported)throws JSONException{
        for(int i=0;i<choices.length();i++)if(shortName(choices.getString(i)).equals(reported))return true;
        return false;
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
            JSONArray choices=choicesFor(settings.optString("avoid",""));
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
                c.setRequestProperty("Client-Agent","Yanki:1.1.1:https://github.com/duranbilgin/Jarvis-ultra-");
            }else if(claude(settings)){
                c.setRequestProperty("x-api-key",settings.getString("key"));
                c.setRequestProperty("anthropic-version","2023-06-01");
            }else c.setRequestProperty("Authorization","Bearer "+settings.getString("key"));
            c.setRequestProperty("Content-Type","application/json");
            c.setRequestProperty("Accept","text/event-stream");
            JSONObject content=payload(settings,prompt);
            JSONArray expected=group&&!settings.optString("avoid").isEmpty()?content.getJSONArray("models"):null;
            byte[] body=content.toString().getBytes(StandardCharsets.UTF_8);
            c.setFixedLengthStreamingMode(body.length);
            if(stopped)return "Durduruldu.";
            try(OutputStream out=c.getOutputStream()){
                if(stopped)return "Durduruldu.";
                out.write(body);
            }
            int status=c.getResponseCode();
            if(status!=200)return error(status,group);
            try(InputStream in=c.getInputStream()){
                return read(in,claude(settings),group,expected,emit);
            }
        }catch(SocketTimeoutException e){return TIMEOUT;}
        catch(UnknownHostException|ConnectException e){return "İnternete bağlanılamadı. Ağını kontrol et.";}
        catch(Exception e){return stopped?"Durduruldu.":"Bağlantı kesildi veya yanıt okunamadı.";}
        finally{if(connection!=null)connection.disconnect();connection=null;}
    }

    String read(InputStream in,boolean claude,boolean group,JSONArray expected,Consumer<String> emit)throws Exception{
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
                if(group){
                    String name=item.optString("model","");
                    if(name.matches("[A-Za-z0-9._/-]{1,96}")){
                        String reported=shortName(name);
                        if(expected!=null&&!servedBy.isEmpty()&&!servedBy.equals(reported))return UNVERIFIED;
                        if(servedBy.isEmpty())servedBy=reported;
                    }
                }
                JSONArray choices=item.getJSONArray("choices");
                if(choices.length()==0)continue;
                JSONObject choice=choices.getJSONObject(0);
                truncated|="length".equals(choice.optString("finish_reason"));
                JSONObject delta=choice.optJSONObject("delta");
                if(delta==null||!(delta.opt("content") instanceof String))continue;
                part=delta.getString("content");
                if(expected!=null&&!part.isEmpty()&&!allowed(expected,servedBy))return UNVERIFIED;
            }
            length+=part.length();
            if(length>32000)return "Yanıt sınırı aşıldı.";
            visible|=!part.trim().isEmpty();
            if(!part.isEmpty()&&!stopped)emit.accept(part);
        }
        return stopped?"Durduruldu.":length==0?"Boş yanıt.":"Akış tamamlanmadan kesildi.";
    }
}
