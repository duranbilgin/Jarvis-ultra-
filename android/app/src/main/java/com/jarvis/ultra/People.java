package com.jarvis.ultra;

import java.io.*;
import java.net.*;
import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.*;
import org.json.*;

final class People {
    static final String MISSING="Bu kişi hakkında doğrulayabildiğim bilgi yok. Adı ve soyadını kontrol edebilirsin.";
    private static String key(String value){
        return Normalizer.normalize(value.toLowerCase(Locale.ROOT).replace('ı','i'),Normalizer.Form.NFD)
                .replaceAll("\\p{M}+","").trim().replaceAll("\\s+"," ");
    }

    static String subject(String text){
        String question=text.trim().replaceFirst("(?iu)^(?:bana )?","").replaceFirst("[ .?!]+$","");
        Matcher match=Pattern.compile("(?iu)(.+?)\\s+(?:kim(?:dir|di)?|hakkında bilgi ver|ne iş yapıyor)|kimdir\\s+(.+)").matcher(question);
        return match.matches()?(match.group(1)==null?match.group(2):match.group(1)).trim():null;
    }

    static boolean valid(String name){
        return name.length()<=90&&name.matches("\\p{L}[\\p{L}.'’\\-]*(?: \\p{L}[\\p{L}.'’\\-]*){1,5}");
    }

    static String read(InputStream input)throws IOException {
        try(InputStream in=input;ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buf=new byte[4096];
            for(int n;(n=in.read(buf))!=-1;){
                if(out.size()+n>262144)throw new IOException();
                out.write(buf,0,n);
            }
            return out.toString("UTF-8");
        }
    }

    static String offline(String name,String json)throws JSONException {
        JSONArray entries=new JSONArray(json);
        String found=null;
        for(int i=0;i<entries.length();i++){
            JSONArray row=entries.getJSONArray(i);
            String title=row.getString(0);
            if(key(name).equals(key(title))){
                if(found!=null)return null;
                found=title+", "+row.getString(1)+"\nKaynak: Türkçe Vikipedi • "+title;
            }
        }
        return found;
    }

    static String parse(String name,String json)throws JSONException {
        JSONObject page=new JSONObject(json);
        if(!"standard".equals(page.optString("type"))||!key(name).equals(key(page.optString("title")))||
            page.optString("wikibase_item","").isEmpty()||!(page.opt("extract") instanceof String))return MISSING;
        String body=page.getString("extract").trim();
        if(body.isEmpty())return MISSING;
        return body.substring(0,Math.min(700,body.length()))+"\nKaynak: Türkçe Vikipedi • "+page.getString("title")+" (CC BY-SA 4.0)";
    }

    static String lookup(String name){
        if(!valid(name))return MISSING;
        HttpURLConnection connection=null;
        try{
            StringBuilder title=new StringBuilder();
            for(String part:name.split(" ")){
                if(title.length()>0)title.append('_');
                title.append(part.substring(0,1).toUpperCase(Router.TR)).append(part.substring(1).toLowerCase(Router.TR));
            }
            URL url=new URL("https://tr.wikipedia.org/api/rest_v1/page/summary/"+URLEncoder.encode(title.toString(),"UTF-8"));
            connection=(HttpURLConnection)url.openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(5000);connection.setReadTimeout(7000);
            connection.setRequestProperty("User-Agent","JarvisUltra/0.3 (https://github.com/duranbilgin/Jarvis-ultra-)");
            if(connection.getResponseCode()!=200)return MISSING;
            return parse(name,read(connection.getInputStream()));
        }catch(Exception e){return MISSING;}
        finally{if(connection!=null)connection.disconnect();}
    }
}
