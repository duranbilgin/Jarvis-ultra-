package com.jarvis.ultra;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Pattern;

/** Deterministic local planner. Never delegates execution to an AI model. */
final class CommandPlan {
    private static final Pattern SEPARATOR=Pattern.compile("(?iu)\\s*(?:;|,?\\s+(?:sonra|ardından|ve))\\s+|\\s*;\\s*");
    private static final Pattern LAUNCH=Pattern.compile("(?:whatsapp(?: business)?|instagram|youtube|spotify|telegram|tiktok|facebook|chrome|gmail|haritalar|galeri) aç|hesap makinesini aç|takvimi aç");
    private static final Pattern LOCAL=Pattern.compile("saat kaç|pil durumunu söyle|ram durumunu söyle|depolama alanını söyle|bugünün tarihi|telefon bilgilerini söyle|pil sıcaklığını söyle|feneri (?:aç|kapat)|sesi (?:yükselt|azalt|kapat)");
    final List<String> steps;
    final String problem;

    private CommandPlan(List<String> steps,String problem){
        this.steps=Collections.unmodifiableList(new ArrayList<>(steps));
        this.problem=problem;
    }

    private static CommandPlan reject(String problem){return new CommandPlan(Collections.emptyList(),problem);}
    static boolean launch(String action){return LAUNCH.matcher(action).matches();}
    static boolean supported(String action){return launch(action)||LOCAL.matcher(action).matches();}

    static CommandPlan parse(String input){
        String text=input.trim().replaceFirst("(?iu)^(?:(?:hey|yamaç) +)?jarvis[, :!]+","").trim()
            .replaceAll("\\s+"," ").toLowerCase(Router.TR);
        boolean explicit=text.equals("planla")||text.startsWith("planla ");
        if(explicit)text=text.length()==6?"":text.substring(7).trim();
        String[] parts=SEPARATOR.split(text,-1);
        if(!explicit&&(parts.length<2||!supported(Router.canon(parts[0]))))return null;
        if(parts.length<2||parts.length>5||text.length()>500)
            return reject("Bir planda 2–5 işlem olmalı. Örnek: Feneri aç, sonra pil durumunu söyle ve YouTube'u aç.");
        List<String> steps=new ArrayList<>();
        for(int i=0;i<parts.length;i++){
            String part=Router.canon(parts[i]).toLowerCase(Router.TR).replaceAll("[.!?]+$","").trim();
            if(!supported(part))
                return reject((i+1)+". işlem desteklenmiyor. Hiçbir adım çalıştırılmadı.");
            if(launch(part)&&i!=parts.length-1)
                return reject("Başka bir uygulama yalnızca son adımda açılabilir. Hiçbir adım çalıştırılmadı.");
            steps.add(part);
        }
        return new CommandPlan(steps,null);
    }

    boolean requiresCamera(){
        for(String step:steps)if(step.startsWith("feneri "))return true;
        return false;
    }

    String execute(Function<String,String> runner){
        if(problem!=null)return problem;
        StringBuilder summary=new StringBuilder();
        for(int i=0;i<steps.size();i++){
            final String step=steps.get(i);
            String response;
            try{response=runner.apply(step);}catch(RuntimeException e){response=null;}
            if(response==null||response.trim().isEmpty())response="Komut gerçekleştirilemedi.";
            summary.append(i+1).append(". ").append(response).append('\n');
            if(failed(step,response)){
                if(i+1<steps.size())summary.append("Kalan işlemler çalıştırılmadı.");
                break;
            }
        }
        return summary.toString().trim();
    }

    private static boolean failed(String step,String response){
        if(step.equals("feneri aç"))return !response.equals("Fener açıldı");
        if(step.equals("feneri kapat"))return !response.equals("Fener kapatıldı");
        if(launch(step))return !response.equals("Başlatma isteği gönderildi.")&&!response.equals("Takvim açıldı");
        String lower=response.toLowerCase(Router.TR);
        return lower.contains("okunamadı")||lower.contains("gerçekleştirilemedi")||lower.contains("desteklenmiyor");
    }
}
