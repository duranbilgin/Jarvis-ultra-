package com.jarvis.ultra;
import java.util.*;
import java.util.regex.*;
final class AlarmWords {
    private static final String[] HOURS={"sıfır","bir","iki","üç","dört","beş","altı","yedi","sekiz","dokuz","on","on bir","on iki","on üç","on dört","on beş","on altı","on yedi","on sekiz","on dokuz","yirmi","yirmi bir","yirmi iki","yirmi üç"};
    private static final Pattern NATURAL=Pattern.compile("^(sabah |öğleden sonra |akşam )?(?:saat )?([0-9]{1,2}|"+String.join("|",HOURS)+")(?:['’]?(?:ya|ye|a|e))?(?: (buçuk)|[:.]([0-5][0-9]))? alarm kur$");
    static String parse(String input){
        Matcher read=NATURAL.matcher(input.toLowerCase(Router.TR));
        if(!read.matches())return null;
        String token=read.group(2);
        int hour=token.matches("[0-9]+")?Integer.parseInt(token):Arrays.asList(HOURS).indexOf(token);
        if(hour<0||hour>23)return null;
        String period=read.group(1);
        if(period!=null){
            if(period.equals("sabah ")){if(hour>=12)return null;}
            else if(hour<12)hour+=12;
        }
        int min=read.group(3)!=null?30:read.group(4)==null?0:Integer.parseInt(read.group(4));
        return String.format(Locale.ROOT,"%02d:%02d",hour,min);
    }
}
