package com.jarvis.ultra;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Translation {
    static final int LIMIT=4000;
    private static final Pattern REQUEST=Pattern.compile(
        "(?isu)^(?:(?:[çc]evir\\s+(t[üu]rk[çc]eye|[iİ]ngilizceye))|"+
        "(?:[şs]unu\\s+)?(t[üu]rk[çc]eye|[iİ]ngilizceye)\\s+[çc]evir)(?:\\s*[:：]\\s*|\\s+|$)(.*)$");
    final String input;
    final boolean intoTurkish;
    Translation(String input,boolean intoTurkish){this.input=input.trim();this.intoTurkish=intoTurkish;}
    String direction(){return intoTurkish?"İngilizce → Türkçe":"Türkçe → İngilizce";}
    String pair(){return intoTurkish?"entr":"tren";}
    static Translation parse(String command){
        Matcher m=REQUEST.matcher(command.trim());
        if(!m.matches())return null;
        String language=m.group(1)==null?m.group(2):m.group(1);
        return new Translation(m.group(3),language.toLowerCase(Router.TR).startsWith("t"));
    }
}
