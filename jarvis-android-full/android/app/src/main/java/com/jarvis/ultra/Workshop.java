package com.jarvis.ultra;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.Locale;
import org.json.*;

final class Workshop {
    static boolean accepts(String c){
        return c.startsWith("stok gir ")||c.startsWith("görev ata ")||c.startsWith("görev tamamla ")||
            c.matches("stok listesi|görevleri listele|günlük plan|haftalık plan|aylık plan");
    }

    static String run(android.content.Context context,String text,String cmd)throws Exception{
        String raw=Notes.store(context,"workshop",null);
        JSONObject state=raw.isEmpty()?new JSONObject().put("items",new JSONObject()).put("jobs",new JSONArray()):new JSONObject(raw);
        String result=update(state,text,cmd);
        if(cmd.startsWith("stok gir ")||cmd.startsWith("görev ata ")||cmd.startsWith("görev tamamla "))
            Notes.store(context,"workshop",state.toString());
        return result;
    }

    static String update(JSONObject state,String text,String cmd)throws Exception{
        JSONObject items=state.getJSONObject("items");
        JSONArray jobs=state.getJSONArray("jobs");
        if(cmd.startsWith("stok gir ")){
            String[] f=text.substring(9).split(";",-1);
            if(f.length!=3||!f[0].matches("[\\p{L}0-9 ._-]{1,70}")||f[0].trim().isEmpty()||
                !f[1].matches("[0-9]{1,7}")||!f[2].matches("[0-9]{1,7}([.,][0-9]{1,2})?"))
                return "Örnek: stok gir ampul;12;25,50";
            String name=f[0].trim();
            int count=Integer.parseInt(f[1]);
            String price=new BigDecimal(f[2].replace(',','.')).setScale(2).toPlainString();
            items.put(name.toLowerCase(Router.TR),new JSONArray().put(name).put(count).put(price));
            return name+" • "+count+" adet • "+new BigDecimal(price).multiply(BigDecimal.valueOf(count))+" TL";
        }
        if(cmd.startsWith("görev ata ")){
            String[] f=text.substring(10).split(";",-1);
            if(f.length!=3||text.contains("|")||f[0].trim().isEmpty()||f[1].trim().isEmpty()||text.length()>250)
                return "Örnek: görev ata Ayşe;Filtre bakımı;2027-01-20";
            try{LocalDate.parse(f[2]);}catch(Exception e){return "Tarih YYYY-AA-GG biçiminde olmalı.";}
            jobs.put(new JSONArray().put(f[0]).put(f[1]).put(f[2]).put("Açık"));
            return "Görev #"+jobs.length();
        }
        if(cmd.startsWith("görev tamamla ")){
            String ref=cmd.substring(14).trim();
            if(!ref.matches("[0-9]{1,6}")||Integer.parseInt(ref)<1||Integer.parseInt(ref)>jobs.length())return "Görev bulunamadı.";
            jobs.getJSONArray(Integer.parseInt(ref)-1).put(3,LocalDate.now().toString());
            return "Görev tamamlandı.";
        }
        if(cmd.equals("stok listesi")){
            StringBuilder s=new StringBuilder("Malzeme;Adet;Birim TL;Toplam TL");
            BigDecimal sum=BigDecimal.ZERO;
            java.util.Iterator<String> keys=items.keys();
            while(keys.hasNext()){
                JSONArray row=items.getJSONArray(keys.next());
                BigDecimal value=new BigDecimal(row.getString(2)).multiply(BigDecimal.valueOf(row.getInt(1)));
                sum=sum.add(value);
                s.append("\n").append(row.getString(0)).append(";").append(row.getInt(1)).append(";").append(row.getString(2)).append(";").append(value);
            }
            return s+"\nToplam;;;"+sum;
        }
        int days=cmd.equals("yarınki işlerim")?1:cmd.equals("günlük plan")?0:cmd.equals("haftalık plan")?6:29;
        StringBuilder out=new StringBuilder();
        for(int i=0;i<jobs.length();i++){
            JSONArray row=jobs.getJSONArray(i);
            if(!cmd.equals("görevleri listele")&&(!row.getString(3).equals("Açık")||
                LocalDate.parse(row.getString(2)).isAfter(LocalDate.now().plusDays(days))))continue;
            out.append(i+1).append(";").append(row.getString(0)).append(";").append(row.getString(1))
                .append(";").append(row.getString(2)).append(";").append(row.getString(3)).append("\n");
        }
        return out.length()==0?"Görev yok.":"No;Personel;Görev;Son tarih;Durum\n"+out;
    }
}
