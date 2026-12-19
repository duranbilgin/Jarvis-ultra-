package com.jarvis.ultra;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** Learned aliases resolve only to known local actions, never arbitrary executable content. */
final class LearningRule {
    enum Action {
        TIME("saat","Saati söyle","saat kaç"),
        DATE("tarih","Tarihi söyle","bugünün tarihi"),
        BATTERY("pil","Pil yüzdesini söyle","pil durumunu söyle"),
        TEMP("sicaklik","Pil sıcaklığını söyle","pil sıcaklığını söyle"),
        MEMORY("bellek","RAM durumunu söyle","ram durumunu söyle"),
        STORAGE("alan","Boş depolamayı söyle","depolama alanını söyle"),
        LIGHT_ON("fener_ac","Feneri aç","feneri aç"),
        LIGHT_OFF("fener_kapat","Feneri kapat","feneri kapat"),
        MUSIC_UP("ses_artir","Medya sesini yükselt","sesi yükselt"),
        MUSIC_DOWN("ses_kis","Medya sesini azalt","sesi azalt");
        final String id,label,command;
        Action(String id,String label,String command){this.id=id;this.label=label;this.command=command;}
        static Action byId(String id){for(Action value:values())if(value.id.equals(id))return value;return null;}
    }
    private static final Locale TR=Locale.forLanguageTag("tr-TR");
    private static final Pattern BASE=Pattern.compile("^[\\p{L}][\\p{L}\\p{N} '-]{2,79}$");
    private static final Pattern RESERVED=Pattern.compile("(?:^| )(?:dur|iptal|izin|sif(?:re|rem|reyi)|acil|uyandir|arda|yonetici|"
        +"gonder|gonderme|mesaj|whatsapp|sms|ara|arama|odeme|para|sil|silme|guncelle|onay|satin|kilit|api|parola)(?: |$)");
    private LearningRule(){}
    static String key(String raw){
        if(raw==null||raw.length()>110||raw.matches("(?s).*[/@#://\\p{Cntrl}].*"))return null;
        String value=Normalizer.normalize(raw,Normalizer.Form.NFKC).replace('’','\'')
            .toLowerCase(TR).trim().replaceAll("[.!?]+$","").trim().replaceAll(" +"," ");
        if(!BASE.matcher(value).matches())return null;
        String folded=Normalizer.normalize(value.replace('ı','i'),Normalizer.Form.NFD).replaceAll("\\p{M}+","")
            .replaceAll("[^a-z0-9]+"," ");
        if(RESERVED.matcher(folded).find()||folded.matches(".*\\d{5,}.*"))return null;
        return value;
    }
}
