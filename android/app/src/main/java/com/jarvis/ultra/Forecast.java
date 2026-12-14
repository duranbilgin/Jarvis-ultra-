package com.jarvis.ultra;

import java.io.IOException;
import java.net.URLEncoder;
import org.json.JSONObject;

final class Forecast {
    static String current(String city)throws Exception {
        return current(city,new Research()::fetch);
    }
    static String current(String city,Research.Fetch fetch)throws Exception{
        JSONObject found=fetch.get("https://geocoding-api.open-meteo.com/v1/search?count=1&language=tr&name="+URLEncoder.encode(city,"UTF-8"));
        if(!found.has("results")||found.getJSONArray("results").length()==0)return null;
        JSONObject place=found.getJSONArray("results").getJSONObject(0);
        double lat=place.getDouble("latitude"),lon=place.getDouble("longitude");
        if(!(Math.abs(lat)<=90&&Math.abs(lon)<=180))throw new IOException();
        JSONObject data=fetch.get("https://api.open-meteo.com/v1/forecast?timezone=auto&forecast_days=2&current=temperature_2m,wind_speed_10m&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max&latitude="+lat+"&longitude="+lon);
        return format(place.getString("name")+", "+place.optString("country",""),data);
    }
    static String format(String name,JSONObject data)throws Exception{
        JSONObject now=data.getJSONObject("current"),daily=data.getJSONObject("daily");
        return name+" • "+now.getString("time").replace('T',' ')+"\n"+now.getDouble("temperature_2m")+" °C • rüzgâr "+
            now.getDouble("wind_speed_10m")+" km/sa\nYarın "+daily.getJSONArray("temperature_2m_min").getDouble(1)+
            "–"+daily.getJSONArray("temperature_2m_max").getDouble(1)+" °C • yağış olasılığı %"+
            daily.getJSONArray("precipitation_probability_max").getInt(1)+"\nKaynak: Open-Meteo";
    }
}
