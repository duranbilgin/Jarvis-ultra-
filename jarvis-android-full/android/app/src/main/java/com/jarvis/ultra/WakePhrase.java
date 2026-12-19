package com.jarvis.ultra;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Match a whole leading wake phrase, not a prefix of an unrelated word. */
final class WakePhrase {
    static boolean valid(String phrase){
        return phrase!=null&&phrase.trim().matches("[\\p{L}]{2,17}(?: [\\p{L}]{2,17}){0,2}")&&phrase.trim().length()<=36;
    }
    static String command(String utterance,String custom){
        if(utterance==null)return null;
        String raw=utterance.trim();
        String low=raw.toLowerCase(Router.TR).replace('ı','i');
        String[] choices=valid(custom)
            ?(custom.trim().length()>12?new String[]{custom.trim(),"YAMAÇ JARVIS","JARVIS"}:new String[]{"YAMAÇ JARVIS",custom.trim(),"JARVIS"})
            :new String[]{"YAMAÇ JARVIS","JARVIS"};
        for(String chosen:choices){
            String phrase=chosen.toLowerCase(Router.TR).replace('ı','i');
            if(low.equals(phrase))return "";
            Matcher m=Pattern.compile("^"+Pattern.quote(phrase)+"[\\s,.:;!?]+").matcher(low);
            if(m.find())return raw.substring(m.end()).trim();
        }
        return null;
    }
}
