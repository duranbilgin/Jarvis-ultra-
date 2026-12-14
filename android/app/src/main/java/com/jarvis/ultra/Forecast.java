package com.jarvis.ultra;

import java.io.*;
import java.net.*;
import org.json.*;
import javax.net.ssl.HttpsURLConnection;

final class Forecast {
    private static JSONObject fetch(String url)throws Exception{
        HttpsURLConnection c=(HttpsURLConnection)new URL(url).openConnection();
        c.setInstanceFollowRedirects(false);
        c.setConnectTimeout(7000);c.setReadTimeout(9000);
        try(InputStream in=c.getInputStream()){
            ByteArrayOutputStream out=new ByteArrayOutputStream();
            byte[] bytes=new byte[8192];int n;
            while((n=in.read(bytes))!=-1){
                if(out.size()+n>256000)throw new IOException();
                out.write(bytes,0,n);
            }
            return new JSONObject(out.toString("UTF-8"));
        }finally{c.disconnect();}
    }
    static String current(String city)throws Exception{
        JSONObject found=fetch("https://geocoding-api.open-meteo.com/v1/search?count=1&language=tr&name="+URLEncoder.encode(city,"UTF-8"));
        JSONObject place=found.getJSONArray("results").getJSONObject(0);
        JSONObject data=fetch("https://api.open-meteo.com/v1/forecast?timezone=auto&forecast_days=2&current=temperature_2m,wind_speed_10m&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max&latitude="+place.getDouble("latitude")+"&longitude="+place.getDouble("longitude"));
        return format(place.getString("name")+", "+place.optString("country",""),data);
    }
    static String format(String name,JSONObject data)throws Exception{
        JSONObject now=data.getJSONObject("current"),daily=data.getJSONObject("daily");
        return name+" • "+now.getString("time")+"\n"+now.getDouble("temperature_2m")+" °C • rüzgâr "+
            now.getDouble("wind_speed_10m")+" km/sa\nYarın "+daily.getJSONArray("temperature_2m_min").getDouble(1)+
            "–"+daily.getJSONArray("temperature_2m_max").getDouble(1)+" °C • yağış olasılığı %"+
            daily.getJSONArray("precipitation_probability_max").getInt(1)+"\nKaynak • Open-Meteo";
    }
}
