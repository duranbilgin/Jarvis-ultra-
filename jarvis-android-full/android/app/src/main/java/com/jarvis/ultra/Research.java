package com.jarvis.ultra;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URL;
import java.net.URLEncoder;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONArray;
import org.json.JSONObject;

/** One explicitly reviewed lookup. No chat history, credentials or device location. */
final class Research {
    enum Kind { TOPIC, WEATHER, RATE, NEWS }
    interface Fetch { JSONObject get(String address) throws Exception; }

    static final class Plan {
        final Kind kind;
        final String term;
        final boolean person;
        final BigDecimal amount;
        Plan(Kind kind,String term,boolean person,BigDecimal amount){
            this.kind=kind;
            this.term=term;
            this.person=person;
            this.amount=amount;
        }
        String source(){
            switch(kind){
                case WEATHER:return "Open-Meteo";
                case RATE:return "Frankfurter";
                case NEWS:return "TRT Haber ve NTV";
                default:return "Türkçe Vikipedi";
            }
        }
        String disclosure(){
            switch(kind){
                case WEATHER:return "Şehir adı ve şehrin koordinatları Open-Meteo’ya gönderilir. Telefonun konumu kullanılmaz.";
                case NEWS:return "TRT Haber ve NTV’den bu bölümün başlıkları alınır. Yazdığın metin ve sohbetin gönderilmez.";
                case RATE:return "Frankfurter’a yalnızca "+term+" ve TRY kodları gönderilir. Tutar cihazında hesaplanır.";
                default:return "Yalnızca bu başlık Türkçe Vikipedi’ye gönderilir. Sohbetin ve fotoğrafların cihazında kalır.";
            }
        }
    }
    private static final Pattern RATE=Pattern.compile("^(?:bugun )?(?:([0-9]{1,10}(?:[.,][0-9]{1,4})?) )?"+
        "(dolar|abd dolari|usd|euro|avro|eur|sterlin|ingiliz sterlini|gbp|isvicre frangi|chf|japon yeni|jpy)"+
        "(?: (?:kuru|fiyati))?(?: (?:bugun )?(?:kac|ne kadar)(?: (?:tl|turk lirasi|lira))?(?: eder)?)?$");
    private static final Pattern WEATHER=Pattern.compile("(?iu)^(?:(?:bugün|yarın) )?(.+?)(?:['’](?:da|de|ta|te))? (?:bugün |yarın )?hava(?:sı)? (?:durumu(?: nasıl(?: olacak)?)?|nasıl(?: olacak)?|kaç derece(?: olacak)?)$");
    private static final Pattern CITY=Pattern.compile("(?iu)^(?:bugün |yarın )?hava(?: durumu| nasıl)?(?: için)? (.+)$");
    private static final Pattern PREFIX=Pattern.compile("(?iu)^(?:çevrimiçi|çevrim içi|cevrimici|internette ara|internetten araştır|araştır|arastir|webde ara|vikipedi)(?:\\s+|$)");
    private static String fold(String text){
        return Normalizer.normalize(text.toLowerCase(Router.TR).replace('ı','i'),Normalizer.Form.NFD)
            .replaceAll("\\p{M}+","");
    }
    static String explicit(String input){
        Matcher prefix=PREFIX.matcher(input.trim());
        return prefix.find()?input.trim().substring(prefix.end()).trim():null;
    }
    private static final Pattern EXPLAIN=Pattern.compile("(?iu)^(.+?) (?:kısaca |basitçe |detaylı |ayrıntılı olarak )?"+
        "(?:anlat(?:ır mısın)?|açıkla(?:r mısın)?|özetle(?:r misin)?|araştır(?:ır mısın)?)$");
    /** Remove the object ending only in a request to explain something. Never stem names in 'kimdir'. */
    static String topic(String value){
        String subject=value.replaceFirst("(?iu)^(?:bana |lütfen |kısaca )+","").trim();
        Matcher explain=EXPLAIN.matcher(subject);
        if(explain.matches()){
            subject=explain.group(1).trim();
            if(subject.matches("(?iu).+['’]y?[ıiuü]$")){
                subject=subject.replaceFirst("(?iu)['’]y?[ıiuü]$","");
            }else if(subject.matches("(?iu)(?:.* )?(?:ay|uzay|olay|saray|çay|kuzey|güney|köy|yüzey|birey|deney)[ıiuü]$")){
                subject=subject.substring(0,subject.length()-1);
            }else if(subject.matches("(?iu).+[aeıioöuü][yn][ıiuü]$")){
                subject=subject.substring(0,subject.length()-2);
            }else if(subject.matches("(?iu).{2,}[^aeıioöuü ][ıiuü]$")){
                subject=subject.substring(0,subject.length()-1);
            }
        }else subject=subject.replaceFirst("(?iu)^(?:kimdir|nedir) ","")
            .replaceFirst("(?iu) (?:kimdir|kim|kimdi|nedir|ne demek|nasıl çalışır|ne işe yarar|hakkında(?: (?:kısaca )?bilgi ver(?:ir misin)?)?)$","").trim();
        return subject.replaceFirst("(?iu) gezegeni$","").trim();
    }
    static Plan plan(String raw){
        String value=raw.trim().replaceAll("\\s+"," ").replaceFirst("[.?!]+$","").trim();
        if(value.isEmpty()||value.length()>180)throw new IllegalArgumentException("1–180 karakterlik bir konu, şehir veya kur sorusu yaz.");
        String normalized=fold(value);
        String section=Headlines.category(normalized);
        if(section!=null)return new Plan(Kind.NEWS,section,false,null);
        Matcher rate=RATE.matcher(normalized);
        if(rate.matches()){
            String code;
            switch(rate.group(2)){
                case "dolar":case "abd dolari":case "usd":code="USD";break;
                case "euro":case "avro":case "eur":code="EUR";break;
                case "sterlin":case "ingiliz sterlini":case "gbp":code="GBP";break;
                case "chf":case "isvicre frangi":code="CHF";break;
                default:code="JPY";
            }
            return new Plan(Kind.RATE,code,false,new BigDecimal(rate.group(1)==null?"1":rate.group(1).replace(',','.')));
        }
        if(normalized.matches("(?:(?:bugun|yarin) )?hava(?: durumu(?: nasil(?: olacak)?)?| nasil(?: olacak)?| kac derece(?: olacak)?)?"))
            throw new IllegalArgumentException("Şehir de yaz. Örneğin “Ankara hava durumu”.");
        Matcher first=WEATHER.matcher(value),last=CITY.matcher(value);
        String city=null;
        if(first.matches())city=first.group(1);
        else if(last.matches())city=last.group(1);
        if(city!=null){
            if(!city.matches("[\\p{L} .’'-]{2,80}"))throw new IllegalArgumentException("Bir şehir adı yaz.");
            return new Plan(Kind.WEATHER,city.trim(),false,null);
        }
        String term=topic(value);
        if(term.isEmpty()||term.matches(".*[|#<>\\p{Cntrl}].*")||term.contains(":")||!term.matches(".*[\\p{L}\\p{N}].*"))
            throw new IllegalArgumentException("Tek bir konu başlığı yaz. Örneğin “Güneş sistemi”.");
        boolean person=normalized.matches(".* (?:kim|kimdir|kimdi)$|kimdir .*");
        return new Plan(Kind.TOPIC,term,person,null);
    }
    static boolean live(String input){
        try{return plan(input).kind!=Kind.TOPIC;}catch(IllegalArgumentException e){return false;}
    }
    private volatile HttpsURLConnection active;
    private volatile boolean stopped;
    void stop(){
        stopped=true;
        HttpsURLConnection c=active;
        if(c!=null)new Thread(c::disconnect).start();
    }
    private Headlines.Report headlines;
    Headlines.Report headlines(){return headlines;}
    JSONObject fetch(String address)throws Exception {return new JSONObject(request(address,"application/json"));}
    private String request(String address,String accept)throws Exception {
        HttpsURLConnection c=(HttpsURLConnection)new URL(address).openConnection();
        active=c;
        try{
            if(stopped)throw new IOException();
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(6500);
            c.setReadTimeout(9000);
            c.setRequestProperty("User-Agent","JarvisUltra/0.6 (https://github.com/duranbilgin/Jarvis-ultra-)");
            c.setRequestProperty("Accept",accept);
            if(c.getResponseCode()!=200)throw new IOException();
            return People.read(c.getInputStream());
        }finally{active=null;c.disconnect();}
    }
    String lookup(Plan plan)throws Exception {
        if(plan.kind==Kind.NEWS){
            headlines=Headlines.collect(plan.term,java.time.Instant.now(),
                url->request(url,"application/rss+xml, application/atom+xml, application/xml, text/xml"));
            return headlines==null?null:headlines.display;
        }
        return lookup(plan,this::fetch);
    }
    static String lookup(Plan plan,Fetch fetch)throws Exception {
        if(plan.kind==Kind.NEWS)throw new IllegalArgumentException();
        if(plan.kind==Kind.WEATHER)return Forecast.current(plan.term,fetch);
        if(plan.kind==Kind.RATE){
            JSONObject data=fetch.get("https://api.frankfurter.dev/v1/latest?base="+plan.term+"&symbols=TRY");
            if(!plan.term.equals(data.getString("base"))||data.getDouble("amount")!=1)throw new IOException();
            LocalDate date=LocalDate.parse(data.getString("date"));
            BigDecimal rate=new BigDecimal(data.getJSONObject("rates").get("TRY").toString());
            if(rate.signum()<=0||rate.scale()>15||rate.scale() < -10||rate.precision()>20)throw new IOException();
            String amount=plan.amount.multiply(rate).setScale(2,RoundingMode.HALF_UP).toPlainString().replace('.',',');
            return plan.amount.toPlainString().replace('.',',')+" "+plan.term+" = "+amount+" TL\n"+
                date.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"))+" tarihli referans kur. Banka fiyatı değişebilir.\nKaynak: Frankfurter • Avrupa Merkez Bankası";
        }
        String base="https://tr.wikipedia.org/w/api.php?action=query&format=json&formatversion=2"+
            "&prop=extracts%7Cpageprops&ppprop=disambiguation&exintro=1&explaintext=1&exchars=1080&redirects=1";
        String query=URLEncoder.encode(plan.term,"UTF-8");
        String match=article(plan,fetch.get(base+"&titles="+query),false);
        if(match!=null)return match;
        return article(plan,fetch.get(base+"&generator=search&gsrnamespace=0&gsrlimit=1&gsrsearch="+query),true);
    }
    static String article(Plan plan,JSONObject data,boolean search)throws Exception {
        JSONObject result=data.optJSONObject("query");
        JSONArray pages=result==null?null:result.optJSONArray("pages");
        if(pages==null||pages.length()!=1)return null;
        JSONObject page=pages.getJSONObject(0),props=page.optJSONObject("pageprops");
        if(page.optInt("ns",-1)!=0||page.optLong("pageid",0)<=0||page.has("missing")||page.has("invalid")||
            (props!=null&&props.has("disambiguation"))||!(page.opt("extract") instanceof String))return null;
        String text=page.getString("extract").trim(),title=page.getString("title").trim();
        if(title.isEmpty()||text.isEmpty())return null;
        String expected=fold(plan.term),actual=fold(title);
        if(plan.person&&!expected.equals(actual))return null;
        if(search&&!expected.equals(actual)&&!actual.startsWith(expected+" ("))return null;
        return text.substring(0,Math.min(text.length(),1200))+"\nKaynak: Türkçe Vikipedi • "+title+
            " (CC BY-SA 4.0)\nhttps://tr.wikipedia.org/?curid="+page.getLong("pageid");
    }
}
