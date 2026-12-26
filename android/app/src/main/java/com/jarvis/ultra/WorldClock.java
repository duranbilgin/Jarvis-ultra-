package com.jarvis.ultra;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Offline projection of one instant across the requested IANA zones. */
final class WorldClock {
    private WorldClock() {}
    private static final DateTimeFormatter FORMAT=DateTimeFormatter.ofPattern("HH:mm · dd.MM.uuuu", Locale.ROOT);
    private static String offset(int minutes) {
        return String.format(Locale.ROOT,"%s%02d:%02d",minutes<0?"−":"+",Math.abs(minutes)/60,Math.abs(minutes)%60);
    }
    static String resolve(JSONObject request,Instant now)throws JSONException {
        JSONArray locations=request.getJSONArray("zones");
        int minutes=request.optInt("minutes",-1);
        if(locations.length()<1||locations.length()>5||minutes < -1||minutes>=1440)
            throw new IllegalArgumentException("Saat isteği geçersiz.");
        try {
            Instant instant=now;
            if(minutes>=0){
                ZoneId origin=ZoneId.of(locations.getJSONObject(0).getString("zone"));
                LocalDate day=now.atZone(origin).toLocalDate().plusDays(request.getInt("shift"));
                LocalDateTime wall=day.atTime(minutes/60,minutes%60);
                List<ZoneOffset> valid=origin.getRules().getValidOffsets(wall);
                if(valid.isEmpty())return "Yaz saati geçişi nedeniyle ilk şehirde bu saat yok. Başka bir saat seç.";
                if(valid.size()>1)return "Saatler geri alındığı için ilk şehirde bu saat iki kez yaşanıyor. Başka bir saat seç.";
                instant=wall.toInstant(valid.get(0));
            }
            StringBuilder lines=new StringBuilder();
            int base=0;
            for(int i=0;i<locations.length();i++){
                JSONObject place=locations.getJSONObject(i);
                ZonedDateTime local=instant.atZone(ZoneId.of(place.getString("zone")));
                int current=local.getOffset().getTotalSeconds()/60;
                if(i>0)lines.append("\n");
                lines.append(place.getString("city")).append(" · ").append(local.format(FORMAT))
                     .append(" · UTC").append(offset(current));
                if(i==0)base=current;
                else lines.append(" · ").append(base==current?"aynı saat":offset(current-base));
            }
            if(locations.length()>1)lines.append("\nFarklar ilk şehre göredir.");
            return lines.toString();
        }catch(DateTimeException e){
            return "Bu saat dilimi cihazda bulunamadı. Saat dilimi verisini güncelle.";
        }
    }
    static void fill(JSONObject part,Instant instant)throws JSONException {
        if("world".equals(part.optString("kind"))){
            part.put("answer",resolve(part,instant));
            part.put("kind","reply");
            part.put("title","Dünya saati");
        }
    }
}
