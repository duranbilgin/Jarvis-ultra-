package com.jarvis.ultra;

import android.content.Context;
import org.json.*;
import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.regex.Pattern;

/** Encrypted on-device fault register. IDs are the original, stable 1-based positions. */
final class Tickets {
    private static final String OPEN="Açık";
    static final String[] CATEGORIES={"Elektrik","Tesisat","İklimlendirme","Marangozluk","Diğer"};
    static final String[] PRIORITIES={"Normal","Acil"};
    static final String ACTIVE="Devam ediyor", MATERIAL="Malzeme bekliyor",
        SERVICE="Dış servis bekliyor", REVIEW="Tamamlandı, teyit bekliyor",
        VERIFIED="Teyit edildi", CLOSED="Kapalı";
    static final String[] STAGES={ACTIVE,MATERIAL,SERVICE,REVIEW};
    private static final Pattern SPOKEN=Pattern.compile("(?iu)^(elektrik|tesisat|iklimlendirme|marangozluk|marangoz|diğer)\\b(?:\\s*[:;,–-]\\s*|\\s+)([^\\s:;,–-].*)$");
    static final class Row {
        final int id;
        final String category,text,date,end,place,priority,stage,role,next;
        Row(int id,JSONObject o) throws JSONException {
            this.id=id;category=o.getString("category");text=o.getString("text");
            date=o.getString("date");end=o.getString("end");place=o.optString("place","");
            priority=o.optString("priority","Normal");
            String recorded=o.optString("stage","");
            stage=open()?(Arrays.asList(STAGES).contains(recorded)?recorded:ACTIVE):
                (VERIFIED.equals(recorded)?VERIFIED:CLOSED);
            role=o.optString("role","");next=o.optString("next","");
        }
        boolean open(){return OPEN.equals(end);}
        boolean matches(String query){
            String k=fold(query);
            if(k.matches("#?[0-9]{1,5}"))return id==Integer.parseInt(k.startsWith("#")?k.substring(1):k);
            return k.isEmpty()||fold("#"+id+" "+category+" "+text+" "+place+" "+priority+" "+date+" "+stage+" "+role+" "+next).contains(k);
        }
    }
    static String fold(String value){
        return Normalizer.normalize(value.toLowerCase(Router.TR),Normalizer.Form.NFD)
            .replaceAll("\\p{M}+","").replace('ı','i').trim();
    }
    private static String trim(String text,int max){
        String value=text.trim();
        if(value.length()>max)throw new IllegalArgumentException("Alan en fazla "+max+" karakter olabilir.");
        return value;
    }
    private static String category(String value){
        String k=fold(value);
        if(k.equals("marangoz"))return "Marangozluk";
        for(String c:CATEGORIES)if(fold(c).equals(k))return c;
        throw new IllegalArgumentException("Bir arıza kategorisi seç.");
    }
    static String[] parseCreate(String text){
        if(text==null||!text.toLowerCase(Router.TR).startsWith("arıza ekle "))return null;
        java.util.regex.Matcher m=SPOKEN.matcher(text.substring(11).trim());
        if(!m.matches()||m.group(2).trim().isEmpty())return null;
        return new String[]{category(m.group(1)),m.group(2).trim()};
    }
    private static String now(){
        return new SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.ROOT).format(new Date());
    }
    static JSONObject row(String category,String text,String place,String priority,String date)throws JSONException{
        String description=trim(text,500),location=trim(place,90);
        if(description.isEmpty())throw new IllegalArgumentException("Arıza açıklaması gerekli.");
        if(!Arrays.asList(PRIORITIES).contains(priority))throw new IllegalArgumentException("Öncelik geçerli değil.");
        return new JSONObject().put("category",category(category)).put("text",description)
            .put("date",date).put("end",OPEN).put("place",location).put("priority",priority);
    }
    private static JSONArray read(Context c)throws Exception{
        String raw=Notes.store(c,"tickets",null);
        return raw.isEmpty()?new JSONArray():new JSONArray(raw);
    }
    static List<Row> rows(JSONArray entries)throws JSONException{
        List<Row> result=new ArrayList<>();
        for(int i=entries.length()-1;i>=0;i--)result.add(new Row(i+1,entries.getJSONObject(i)));
        return result;
    }
    static synchronized List<Row> list(Context c)throws Exception{return rows(read(c));}
    static synchronized int add(Context c,String category,String text,String place,String priority)throws Exception{
        JSONArray rows=read(c);
        rows.put(row(category,text,place,priority,now()));
        Notes.store(c,"tickets",rows.toString());
        return rows.length();
    }
    static boolean closeRow(JSONArray rows,int number,String end)throws JSONException{
        int index=number-1;
        if(index<0||index>=rows.length()||!OPEN.equals(rows.getJSONObject(index).getString("end")))return false;
        rows.getJSONObject(index).put("end",end);
        return true;
    }
    static boolean updateFieldRow(JSONArray rows,int id,String stage,String role,String next)throws JSONException{
        if(!Arrays.asList(STAGES).contains(stage))throw new IllegalArgumentException("Durum geçerli değil.");
        String r=trim(role,70), n=trim(next,240);
        if(id<1||id>rows.length())return false;
        JSONObject o=rows.getJSONObject(id-1);
        if(!OPEN.equals(o.getString("end")))return false;
        o.put("stage",stage).put("role",r).put("next",n);
        return true;
    }
    static boolean verifyFieldRow(JSONArray rows,int id,String end)throws JSONException{
        if(id<1||id>rows.length())return false;
        JSONObject o=rows.getJSONObject(id-1);
        if(!OPEN.equals(o.getString("end"))||!REVIEW.equals(o.optString("stage")))return false;
        o.put("stage",VERIFIED).put("end",end);
        return true;
    }
    static synchronized boolean updateField(Context c,int id,String stage,String role,String next)throws Exception{
        JSONArray entries=read(c);
        if(!updateFieldRow(entries,id,stage,role,next))return false;
        Notes.store(c,"tickets",entries.toString());return true;
    }
    static synchronized boolean verifyField(Context c,int id)throws Exception{
        JSONArray entries=read(c);
        if(!verifyFieldRow(entries,id,now()))return false;
        Notes.store(c,"tickets",entries.toString());return true;
    }
    static List<Row> handoff(List<Row> rows,String date){
        List<Row> result=new ArrayList<>();
        for(Row r:rows)if(r.open()&&"Acil".equals(r.priority))result.add(r);
        for(Row r:rows)if(r.open()&&!"Acil".equals(r.priority))result.add(r);
        for(Row r:rows)if(!r.open()&&r.end.startsWith(date+" "))result.add(r);
        return result;
    }
    static String today(){return now().substring(0,10);}
    static synchronized boolean close(Context c,int number)throws Exception{
        JSONArray rows=read(c);
        if(!closeRow(rows,number,now()))return false;
        Notes.store(c,"tickets",rows.toString());return true;
    }
    static String run(Context c,String text,String command)throws Exception {
        if(command.startsWith("arıza ekle ")){
            String[] parts=parseCreate(text.trim());
            if(parts==null||parts[1].length()>500)
                return "Örnek: arıza ekle elektrik koridor lambası yanmıyor. En fazla 500 karakter.";
            return "Arıza kaydı #"+add(c,parts[0],parts[1],"","Normal");
        }
        if(command.startsWith("arıza kapat ")){
            String number=command.substring(12).trim().replaceFirst("^#","");
            if(!number.matches("[0-9]{1,5}"))return "Geçerli kayıt numarası gerekli.";
            return close(c,Integer.parseInt(number))?"Kayıt kapatıldı.":"Açık kayıt bulunamadı.";
        }
        List<Row> rows=list(c);
        if(rows.isEmpty())return "Arıza kaydı yok.";
        StringBuilder result=new StringBuilder("No;Açılış;Kategori;Açıklama;Kapanış");
        for(Row row:rows)result.append("\n").append(row.id).append(";").append(flat(row.date))
            .append(";").append(flat(row.category)).append(";").append(flat(row.text)).append(";").append(flat(row.end));
        return result.toString();
    }
    private static String flat(String value){return value.replaceAll("[;|\\r\\n]"," ");}
}
