package com.jarvis.ultra;

import java.util.Locale;
import java.util.regex.*;

final class Router {
    static final Locale TR=new Locale("tr","TR");
    private static final Pattern LAUNCH=Pattern.compile(
        "^(?:sohbet )?(?:lütfen )?(?:bana )?(?:şu )?"+
        "(whats ?app|whatsap|whatsapp business|wats ?app?|vats ?app?|vats ?ap|vats ?a[pb]|vats ?a[pb]p|watsab|instagram|ınstagram|youtube|you tube|yutub|spotify|telegram|tiktok|tik tok|facebook|kamera|ayarlar|galeri|hesap makinesi|chrome)"+
        "(?:['’]?(?:y?[ıiuüaey]|ya|ye|ni|nı))?(?: uygulamasını)? (?:aç|ac|açar|başlat|gir)(?: (?:lütfen|m[ıi]s[ıi]n))?$");

    static String canon(String raw){
        String clean=raw.trim().replaceFirst("(?iu)^(?:(?:hey|yamaç) +)?jarvis[, :!]+","").trim();
        String lower=clean.toLowerCase(TR).replaceAll("[.!?]+$","").trim().replaceAll("\\s+"," ");
        Matcher m=LAUNCH.matcher(lower);
        if(m.matches()){
            String app=m.group(1).replace(" ","");
            if(app.equals("whatsappbusiness"))return "whatsapp business aç";
            if(app.startsWith("wat")||app.startsWith("what")||app.startsWith("vat"))return "whatsapp aç";
            if(app.equals("ınstagram"))app="instagram";
            if(app.equals("yutub"))app="youtube";
            if(app.equals("kamera"))return "kamerayı aç";
            if(app.equals("ayarlar"))return "ayarları aç";
            if(app.equals("hesapmakinesi"))return "hesap makinesini aç";
            return app+" aç";
        }
        if(lower.matches("(şarj|şarjım|pil|batarya)( yüzde)? (kaç|ne kadar)"))return "pil durumunu söyle";
        if(lower.matches("(saat kaç|saati söyle|saat kaç oldu)"))return "saat kaç";
        if(lower.equals("dur"))return "jarvis dur";
        return clean;
    }

    static String reply(String text){
        String s=text.toLowerCase(TR).trim().replaceAll("[.!?]+$","");
        if(s.matches("merhaba|selam|selam jarvis|günaydın|iyi akşamlar"))return "Merhaba! Ne yapmak istersin?";
        if(s.matches("sen kimsin|adın ne"))return "Ben JARVIS. Komutları cihazında çalıştırır, sorularını yanıtlarım.";
        if(s.matches("teşekkürler|teşekkür ederim|sağ ol"))return "Rica ederim.";
        Matcher math=Pattern.compile("^(?:hesapla )?(-?[0-9]{1,9}) *([+*/×÷-]) *(-?[0-9]{1,9})(?: kaç)?$").matcher(s);
        if(math.matches()){
            long a=Long.parseLong(math.group(1)),b=Long.parseLong(math.group(3));
            switch(math.group(2)){
                case "+":return Long.toString(a+b);
                case "-":return Long.toString(a-b);
                case "*":case "×":return Long.toString(a*b);
                default:return b==0?"Sıfıra bölme tanımsız.":java.math.BigDecimal.valueOf(a)
                    .divide(java.math.BigDecimal.valueOf(b),8,java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('.',',');
            }
        }
        if(s.matches(".* (aç|başlat|gir|gönder|sil|kapat|ara|yükle|çalıştır)( m[ıi]s[ıi]n)?"))
            return "Bu işlem için hedefi tanıyamadım. ‘WhatsApp aç’ gibi bir komut yazabilir veya ‘yetenekler’ diyebilirsin.";
        return null;
    }
}
