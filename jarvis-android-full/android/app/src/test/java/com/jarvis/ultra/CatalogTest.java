package com.jarvis.ultra;

import java.nio.file.*;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class CatalogTest {
    private Catalog read()throws Exception{
        return new Catalog(new String(Files.readAllBytes(Paths.get("src/main/assets/catalog.json")),"UTF-8"));
    }
    private java.util.List<String> names(JSONObject object){
        java.util.List<String> names=new java.util.ArrayList<>();
        java.util.Iterator<String> it=object.keys();
        while(it.hasNext())names.add(it.next());
        return names;
    }
    @Test public void conversions()throws Exception{
        Catalog cat=read();int count=0;
        for(String category:names(cat.units)){
            JSONObject g=cat.units.getJSONObject(category);
            for(String a:names(g))for(String b:names(g))if(!a.equals(b)){
                double n=Catalog.convert(123.4,g,a,b);
                assertEquals(123.4,Catalog.convert(n,g,b,a),.0000001);
                count++;
            }
        }
        assertEquals(3606,count);
        assertEquals(0,Catalog.convert(32,cat.units.getJSONObject("Sıcaklık"),"°F","°C"),.00001);
        assertEquals(1024,Catalog.convert(1,cat.units.getJSONObject("Veri"),"GiB","MiB"),.00001);
    }
    @Test public void formulas()throws Exception{
        Catalog cat=read();
        assertEquals(50,cat.forms.length());
        for(int i=0;i<cat.forms.length();i++){
            JSONObject f=cat.forms.getJSONObject(i);
            String input=f.getJSONArray("example").join(";").replace("\"","");
            assertTrue(Double.isFinite(Catalog.compute(f,input)));
        }
        assertEquals(120,Catalog.compute(cat.forms.getJSONObject(0),"100;20"),.00001);
        assertEquals(831.25,Catalog.compute(cat.forms.getJSONObject(16),"250;6,5;45;100"),.00001);
    }
    @Test public void quick()throws Exception{
        Catalog cat=read();
        assertEquals("2,5 km = 2500 m",cat.quick("2,5 kilometre kaç metre?"));
        assertNull(cat.quick("saat kaç"));
        assertEquals("Birimler uyumsuz.",cat.quick("2 m kaç kg"));
    }
    @Test public void familyAliases(){
        assertEquals(CallTarget.parse("abim ara").key(),CallTarget.parse("ağabeyimi ara").key());
        assertEquals(CallTarget.parse("annem ara").key(),CallTarget.parse("annemi ara").key());
    }
}
