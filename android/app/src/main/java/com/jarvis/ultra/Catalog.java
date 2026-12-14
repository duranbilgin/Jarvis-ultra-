package com.jarvis.ultra;

import java.util.*;
import org.json.*;

final class Catalog {
    final JSONObject units,aliases;
    final JSONArray forms;
    Catalog(String source)throws JSONException{
        JSONObject data=new JSONObject(source);
        units=data.getJSONObject("units");
        aliases=data.getJSONObject("aliases");
        forms=data.getJSONArray("formulas");
    }
    String quick(String text)throws JSONException{
        java.util.regex.Matcher m=java.util.regex.Pattern.compile("(-?[0-9]+(?:[.,][0-9]+)?) (.+?) (?:kaç|kac) (.+?)[?.!]*").matcher(text.trim().replaceAll("\\s+"," "));
        if(!m.matches())return null;
        String src=aliases.optString(m.group(2).toLowerCase(Router.TR),m.group(2));
        String dst=aliases.optString(m.group(3).toLowerCase(Router.TR),m.group(3));
        Iterator<String> it=units.keys();boolean left=false,right=false;
        while(it.hasNext()){
            JSONObject g=units.getJSONObject(it.next());
            left|=g.has(src);right|=g.has(dst);
            if(g.has(src)&&g.has(dst)){
                return m.group(1)+" "+src+" = "+format(convert(number(m.group(1)),g,src,dst))+" "+dst;
            }
        }
        return left&&right?"Birimler uyumsuz.":null;
    }
    static double number(String input){
        String value=input.trim();
        if(!value.matches("-?[0-9]{1,16}([.,][0-9]{1,14})?"))throw new IllegalArgumentException();
        return Double.parseDouble(value.replace(',','.'));
    }
    static double convert(double value,JSONObject units,String src,String dst)throws JSONException{
        JSONArray from=units.getJSONArray(src),to=units.getJSONArray(dst);
        return (value*from.getDouble(0)+(from.getDouble(1)-to.getDouble(1)))/to.getDouble(0);
    }
    static double compute(JSONObject form,String input)throws JSONException{
        String[] args=input.split(";",-1);
        if(args.length!=form.getJSONArray("fields").length())throw new IllegalArgumentException();
        double[] values=new double[args.length];
        for(int i=0;i<args.length;i++){
            values[i]=number(args[i]);
            if(values[i]<0)throw new IllegalArgumentException();
        }
        Deque<Double> stack=new ArrayDeque<>();
        JSONArray expr=form.getJSONArray("expr");
        for(int i=0;i<expr.length();i++){
            String op=expr.getString(i);
            if(op.matches("[a-f]"))stack.push(values[op.charAt(0)-'a']);
            else if(op.equals("pi"))stack.push(Math.PI);
            else if(op.equals("ceil"))stack.push(Math.ceil(stack.pop()));
            else if(op.equals("sqrt"))stack.push(Math.sqrt(stack.pop()));
            else if(op.matches("[0-9]+"))stack.push(Double.parseDouble(op));
            else{
                double b=stack.pop(),a=stack.pop();
                switch(op){
                    case "+":stack.push(a+b);break;
                    case "-":stack.push(a-b);break;
                    case "*":stack.push(a*b);break;
                    case "/":stack.push(a/b);break;
                    case "max":stack.push(Math.max(a,b));break;
                    case "pow":stack.push(Math.pow(a,b));break;
                    default:throw new IllegalArgumentException();
                }
            }
            if(!Double.isFinite(stack.peek()))throw new IllegalArgumentException();
        }
        if(stack.size()!=1)throw new IllegalArgumentException();
        return stack.pop();
    }
    static String format(double value){
        return java.math.BigDecimal.valueOf(value).round(new java.math.MathContext(12))
            .stripTrailingZeros().toPlainString().replace('.',',');
    }
}
