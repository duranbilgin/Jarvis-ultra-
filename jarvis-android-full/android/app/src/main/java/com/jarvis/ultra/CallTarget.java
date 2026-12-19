package com.jarvis.ultra;

import java.text.Normalizer;
import java.util.regex.*;

final class CallTarget {
    private static final Pattern CALL=Pattern.compile("^(.+?) (?:ara(?:r misin)?|telefon et|arayabilir misin)(?: lutfen)?$");
    private static final Pattern RELATIVE=Pattern.compile("\\b(?:agabey|agbi|abey|abi|abla|anne|baba|kardes|es|amca|dayi|teyze|hala|dede|kuzen|oglu|kiz|yenge|eniste)(?:im|m|um)?(?:yi|yu|i|u)?$");
    private static final Pattern BROTHER=Pattern.compile("\\b(?:agabey|agbi|abey|abi)(?:im|m)?(?:yi|i)?\\b");
    private static final Pattern EXCLUDE=Pattern.compile("^(?:internette|haritada|youtube|google|webde|sohbet|cevrimici|numarayi|whatsapp|sms|not al|hatirlat|cevir|kaynak|mesaj|stok gir|gorev ata|ariza ekle|rutin)(?: |$).*");
    private final String query;
    private final String base;
    private final String alternate;

    private CallTarget(String query){
        String normalized=canonical(query);
        this.query=normalized;
        String shortName=normalized;
        int split=normalized.lastIndexOf(' ');
        if(split>0&&RELATIVE.matcher(normalized.substring(split+1)).matches())
            shortName=normalized.substring(0,split);
        base=shortName;
        String variant=base.replaceFirst("(?<=[aeiou])y[iu]$|(?<=[bcdfghjklmnprstvyz])[iu]$","");
        alternate=variant.length()>=3&&!variant.equals(base)?variant:"";
    }

    private static String fold(String input){
        String text=input.toLowerCase(Router.TR).replace('ı','i');
        return Normalizer.normalize(text,Normalizer.Form.NFD).replaceAll("\\p{M}+","")
            .replaceAll("\\s+"," ").trim();
    }

    private static String canonical(String name){
        String text=fold(name).replaceAll("['’]y?[iu]\\b","").replaceAll("[^a-z0-9]+"," ").trim();
        text=BROTHER.matcher(text).replaceAll("abi");
        text=text.replaceAll("\\bogl(?:um|umu)\\b","oglu").replaceAll("\\bkardes(?:im|imi)\\b","kardes");
        return text.replaceAll("\\b(anne|baba|abla|teyze|hala|amca|dede|dayi|yenge)(?:m[iu]?|yi)\\b","$1")
                .replaceAll("\\b(kardes|es|kuzen|kiz|eniste)(?:im[iu]?|i)\\b","$1");
    }

    static String number(String command){
        String s=fold(command).replaceFirst("[.!?]+$","").trim();
        Matcher m=CALL.matcher(s);
        if(!m.matches())return null;
        String value=m.group(1).replaceAll("[ ().-]","");
        return value.matches("[+]?[0-9]{3,18}")?value:null;
    }

    static CallTarget parse(String command){
        String s=fold(Router.canon(command)).replaceFirst("[.!?]+$","").trim().replaceFirst("^lutfen ","");
        if(EXCLUDE.matcher(s).matches())return null;
        Matcher match=CALL.matcher(s);
        String name;
        if(s.startsWith("kisiyi ara "))name=s.substring(11);
        else if(s.startsWith("ara "))name=s.substring(4);
        else if(match.matches())name=match.group(1);
        else return null;
        name=name.replaceFirst("^rehber(?:den|imden) ","").trim();
        if(!name.matches("[a-z][a-z .’'-]{0,79}")||name.matches(".*(?:internette|google|youtube|haritada|whatsapp|webde|rehberde).*"))return null;
        return new CallTarget(name);
    }

    static int choiceIndex(String spoken,int count){
        String val=fold(spoken).replaceFirst("[.!?]+$","").trim()
            .replaceFirst("^(?:sira|numara) ","")
            .replaceFirst(" (?:numara|numarayi|siradaki)(?: ara)?$| ara$","");
        String[] words={"bir","iki","uc","dort","bes","alti","yedi","sekiz","dokuz","on"};
        String[] ord={"birinci","ikinci","ucuncu","dorduncu","besinci","altinci","yedinci","sekizinci","dokuzuncu","onuncu"};
        int num=0;
        if(val.matches("[0-9]{1,3}"))num=Integer.parseInt(val);
        else for(int i=0;i<words.length;i++)if(val.equals(words[i])||val.equals(ord[i])){num=i+1;break;}
        return num>=1&&num<=count?num-1:-1;
    }

    private static boolean phrase(String contact,String part){
        return !part.isEmpty()&&(" "+contact+" ").contains(" "+part+" ");
    }

    String key(){return query;}

    int score(String display){
        if(display==null)return 0;
        String contact=canonical(display);
        if(contact.equals(query))return 4;
        if(phrase(contact,query))return 3;
        if(phrase(contact,base))return 2;
        if(phrase(contact,alternate))return 1;
        if(alternate.endsWith("d")&&phrase(contact,alternate.substring(0,alternate.length()-1)+"t"))return 1;
        return 0;
    }
}
