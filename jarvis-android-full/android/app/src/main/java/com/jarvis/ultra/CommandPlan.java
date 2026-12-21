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
    private static final Pattern ALARM=Pattern.compile("alarm kur (?:[01]?[0-9]|2[0-3]):[0-5][0-9]");
    private static final Pattern TIMER=Pattern.compile("zamanlayıcı kur ([0-9]{1,4})");
    private static final Pattern TIMER_WORDS=Pattern.compile("(?:([0-9]{1,4}) dakikaya? zamanlayıcı kur|zamanlayıcı kur ([0-9]{1,4}) dakika)");
    private static final Pattern SMS=Pattern.compile("(?isu)(?:^|\\s*;\\s*|,?\\s+(?:sonra|ardından|ve)\\s+)sms tasla[ğg][ıi] +([+]?[0-9]{8,15}) *: *([^\\r\\n]{1,160})$");
    final List<String> steps;
    final String problem;

    private CommandPlan(List<String> steps,String problem){
        this.steps=Collections.unmodifiableList(new ArrayList<>(steps));
        this.problem=problem;
    }

    private static CommandPlan reject(String problem){return new CommandPlan(Collections.emptyList(),problem);}
    static boolean launch(String action){return LAUNCH.matcher(action).matches();}
    private static boolean terminal(String action){
        return launch(action)||action.equals("kamerayı aç")||ALARM.matcher(action).matches()
            ||TIMER.matcher(action).matches()||action.startsWith("sms yaz ");
    }

    static boolean supported(String action){
        java.util.regex.Matcher t=TIMER.matcher(action);
        if(t.matches()){int n=Integer.parseInt(t.group(1));return n>=1&&n<=1440;}
        return terminal(action)||LOCAL.matcher(action).matches()||
            (action.startsWith("hesapla ")&&calculation(action)!=null);
    }

    private static String canonicalStep(String raw){
        String action=Router.canon(raw).toLowerCase(Router.TR).replaceAll("[.!?]+$","").trim();
        if(action.equals("sesi kıs"))return "sesi azalt";
        java.util.regex.Matcher timer=TIMER_WORDS.matcher(action);
        if(timer.matches())return "zamanlayıcı kur "+(timer.group(1)!=null?timer.group(1):timer.group(2));
        return action;
    }

    static String calculation(String step){
        if(!step.startsWith("hesapla "))return null;
        String response=Calculation.evaluate(step);
        return response!=null&&response.matches("-?[0-9]+(?:,[0-9]+)?")?response:null;
    }

    String label(String step){
        if(step.startsWith("sms yaz ")){
            int i=step.indexOf(' ',8);
            return "SMS taslağı: "+step.substring(8,i)+" · "+step.substring(i+1)+" (gönderilmez)";
        }
        if(step.startsWith("alarm kur "))return "Alarm ekranı: "+step.substring(10);
        if(step.startsWith("zamanlayıcı kur "))return "Zamanlayıcı ekranı: "+step.substring(16)+" dk";
        return step;
    }

    static CommandPlan parse(String input){
        String raw=input.trim().replaceFirst("(?iu)^(?:(?:hey|yamaç) +)?jarvis[, :!]+","").trim()
            .replaceAll("\\s+"," ");
        String lower=raw.toLowerCase(Router.TR);
        boolean explicit=lower.equals("planla")||lower.startsWith("planla ");
        if(explicit)raw=raw.length()==6?"":raw.substring(7).trim();
        String tail=null;
        java.util.regex.Matcher sms=SMS.matcher(raw);
        if(sms.find()&&sms.start()>0){
            tail="sms yaz "+sms.group(1)+" "+sms.group(2).trim();
            raw=raw.substring(0,sms.start()).trim();
        }
        String[] parts=SEPARATOR.split(raw,-1);
        int count=parts.length+(tail==null?0:1);
        String first=canonicalStep(parts[0]);
        if(!explicit&&(count<2||first.startsWith("sms yaz ")||!supported(first)))return null;
        if(count<2||count>5||input.length()>500)
            return reject("Bir planda 2–5 işlem olmalı. Örnek: Feneri aç, sonra pil durumunu söyle ve YouTube'u aç.");
        List<String> steps=new ArrayList<>();
        for(int i=0;i<count;i++){
            String part=i==parts.length?tail:canonicalStep(parts[i]);
            if((part.startsWith("sms yaz ")&&i<parts.length)||!supported(part))
                return reject((i+1)+". işlem desteklenmiyor. Hiçbir adım çalıştırılmadı.");
            if(terminal(part)&&i!=count-1)
                return reject("Bir uygulama veya taslak yalnızca son adımda açılabilir. Hiçbir adım çalıştırılmadı.");
            steps.add(part);
        }
        return new CommandPlan(steps,null);
    }

    boolean hasExternalStep(){
        for(String step:steps)if(terminal(step))return true;
        return false;
    }

    boolean requiresCamera(){
        for(String step:steps)if(step.startsWith("feneri "))return true;
        return false;
    }

    String execute(Function<String,String> runner){
        return execute(runner,ok->{});
    }

    String execute(Function<String,String> runner,java.util.function.Consumer<Boolean> completed){
        if(problem!=null){completed.accept(false);return problem;}
        boolean all=true;
        StringBuilder summary=new StringBuilder();
        for(int i=0;i<steps.size();i++){
            final String step=steps.get(i);
            String response;
            try{response=runner.apply(step);}catch(RuntimeException e){response=null;}
            if(response==null||response.trim().isEmpty())response="Komut gerçekleştirilemedi.";
            summary.append(i+1).append(". ").append(response).append('\n');
            if(failed(step,response)){
                all=false;
                if(i+1<steps.size())summary.append("Kalan işlemler çalıştırılmadı.");
                break;
            }
        }
        completed.accept(all);
        return summary.toString().trim();
    }

    private static boolean failed(String step,String response){
        if(step.equals("feneri aç"))return !response.equals("Fener açıldı");
        if(step.equals("feneri kapat"))return !response.equals("Fener kapatıldı");
        if(step.equals("kamerayı aç"))return !response.equals("Kamera açıldı");
        if(step.startsWith("alarm kur "))return !response.contains("alarm taslağı açıldı");
        if(step.startsWith("zamanlayıcı kur "))return !response.equals("Zamanlayıcı ayarlama ekranı açıldı");
        if(step.startsWith("sms yaz "))return !response.startsWith("SMS taslağı açıldı.");
        if(launch(step))return !response.equals("Başlatma isteği gönderildi.")&&!response.equals("Takvim açıldı");
        String lower=response.toLowerCase(Router.TR);
        return lower.contains("okunamadı")||lower.contains("gerçekleştirilemedi")||lower.contains("desteklenmiyor");
    }
}
