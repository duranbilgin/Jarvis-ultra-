package com.jarvis.ultra;

import java.math.*;

final class Calculation {
    private final String expr;
    private int pos;
    private static final MathContext PRECISION=MathContext.DECIMAL128;
    private Calculation(String input){expr=input;}
    private boolean take(char op){
        if(pos==expr.length()||expr.charAt(pos)!=op)return false;
        pos++;return true;
    }
    private BigDecimal atom(){
        if(take('-'))return atom().negate();
        if(take('+'))return atom();
        if(take('(')){
            BigDecimal result=sum();
            if(!take(')'))throw new IllegalArgumentException();
            return result;
        }
        int start=pos;
        while(pos<expr.length()&&"0123456789.".indexOf(expr.charAt(pos))>=0)pos++;
        if(pos==start||pos-start>24)throw new IllegalArgumentException();
        return new BigDecimal(expr.substring(start,pos));
    }
    private BigDecimal product(){
        BigDecimal result=atom();
        for(;;){
            if(take('*'))result=result.multiply(atom(),PRECISION);
            else if(take('/'))result=result.divide(atom(),PRECISION);
            else return result;
        }
    }
    private BigDecimal sum(){
        BigDecimal result=product();
        for(;;){
            if(take('+'))result=result.add(product(),PRECISION);
            else if(take('-'))result=result.subtract(product(),PRECISION);
            else return result;
        }
    }
    static String evaluate(String raw){
        String s=raw.replaceFirst("^hesapla +","").replaceFirst(" +(kaç|kaçtır|eder|kaç eder)$","")
            .replace(" artı ","+").replace(" eksi ","-").replace(" çarpı ","*").replace(" bölü ","/")
            .replace('×','*').replace('÷','/').replace(',','.').replace('x','*');
        if(!s.matches("[0-9+*/(). \\-]+")||!s.matches(".*[0-9].*")||!s.matches(".*[+*/-].*"))return null;
        if(s.length()>100||s.matches(".*[0-9] +[0-9].*"))return "İşlemi daha kısa ve açık yazar mısın?";
        Calculation calc=new Calculation(s.replace(" ",""));
        try{
            BigDecimal result=calc.sum();
            if(calc.pos!=calc.expr.length())throw new IllegalArgumentException();
            return result.stripTrailingZeros().toPlainString().replace('.',',');
        }catch(ArithmeticException e){return "Sıfıra bölme tanımsız.";}
        catch(IllegalArgumentException e){return "İşlem anlaşılmadı. Sayıları ve parantezleri kontrol et.";}
    }
}
