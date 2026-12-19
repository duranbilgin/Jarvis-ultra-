package com.jarvis.ultra;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.regex.Matcher;

final class QuickRequest {
    enum Kind {
        WIFI("Wi‑Fi","wifi"), BT("Bluetooth","bluetooth"),
        DATA("Mobil veri","mobil veri"), LOCATION("Konum","konum");
        final String title,voice;
        Kind(String title,String voice){this.title=title;this.voice=voice;}
    }
    enum Goal { ON, OFF, STATE }
    private static final Pattern COMMAND=Pattern.compile(
        "^(wifi|bluetooth|mobil veri|konum|gps)(?: ?(?:yi|yu|i|u|ni|nu))? (ac|kapat|etkinlestir|devre disi birak|durumu|durumunu soyle|acik mi|kapali mi)$");
    final Kind kind;final Goal goal;
    QuickRequest(Kind k,Goal g){kind=k;goal=g;}
    static String fold(CharSequence text){
        if(text==null)return "";
        return Normalizer.normalize(text.toString().toLowerCase(Locale.ROOT).replace('ı','i'),Normalizer.Form.NFD)
            .replaceAll("\\p{M}+","").replaceAll("[^a-z0-9]+"," ").trim().replaceAll("\\bwi fi\\b","wifi");
    }
    static QuickRequest parse(String raw){
        Matcher m=COMMAND.matcher(fold(raw).replaceFirst("^(?:lutfen |jarvis )",""));
        if(!m.matches())return null;
        Kind kind=m.group(1).equals("wifi")?Kind.WIFI:m.group(1).equals("bluetooth")?Kind.BT:
            m.group(1).equals("mobil veri")?Kind.DATA:Kind.LOCATION;
        String v=m.group(2);
        Goal goal=v.equals("ac")||v.equals("etkinlestir")?Goal.ON:
            v.equals("kapat")||v.equals("devre disi birak")?Goal.OFF:Goal.STATE;
        return new QuickRequest(kind,goal);
    }
    static boolean matches(Kind k,CharSequence title){
        String value=fold(title);
        String expected;
        switch(k){
            case WIFI:expected="wifi|wlan";break;
            case BT:expected="bluetooth";break;
            case DATA:expected="mobil veri|mobile data|cellular data|mobil veriler";break;
            default:expected="konum|location|gps";
        }
        return value.matches("(?:"+expected+")(?: (?:acik|kapali|on|off|etkin|devre disi|bagli|bagli degil|connected|not connected))?");
    }
    static boolean internet(CharSequence s){return fold(s).matches("(?:internet|ag ve internet)(?: acik| kapali| on| off)?");}
}
