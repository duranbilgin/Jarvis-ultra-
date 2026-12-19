package com.jarvis.ultra;

import org.junit.Test;
import static org.junit.Assert.*;
import org.json.JSONObject;
import java.util.ArrayList;

public class ResearchTest {
    @Test public void routing() {
        assertEquals("Güneş",Research.explicit("Çevrimiçi Güneş"));
        assertEquals("Jüpiter",Research.explicit("cevrimici Jüpiter"));
        assertEquals("Marie Curie",Research.explicit("İnternette ara Marie Curie"));
        assertEquals("",Research.explicit("Araştır"));
        for(String s:new String[]{"Ahmet ağabeyimi ara","hatırla bugün hava nasıl","çevrimiçilik","haritada ara Ankara","sohbet bana şiir yaz"})
            assertNull(Research.explicit(s));
        assertEquals("Güneş sistemi",Research.plan("Bana Güneş sistemi hakkında bilgi ver?").term);
        assertEquals("Marie Curie",Research.plan("Marie Curie kimdir?").term);
        assertEquals("Fotosentez",Research.plan("Fotosentez nedir?").term);
        for(String value:new String[]{"","Güneş|Mars","http://a.com","hava durumu","bugün hava nasıl?","###"})
            assertThrows(value,IllegalArgumentException.class,()->Research.plan(value));
    }
    @Test public void naturalTopics(){
        for(String[] example:new String[][]{
            {"bana uzayı anlat","uzay"},{"Bana uzayı kısaca anlatır mısın?","uzay"},
            {"Güneş sistemini açıkla","Güneş sistemi"},{"Lütfen dünyayı anlat","dünya"},
            {"Mars gezegeni hakkında bilgi ver","Mars"},{"İstanbul’u anlat","İstanbul"},
            {"Ankara'yı özetler misin?","Ankara"},{"yapay zekayı açıkla","yapay zeka"},
            {"fotosentezi anlat","fotosentez"},{"Marie Curie kimdir?","Marie Curie"},
            {"Uzay nedir","Uzay"},{"Aras Bulut İynemli kimdir","Aras Bulut İynemli"}
        })assertEquals(example[0],example[1],Research.plan(example[0]).term);
        assertThrows(IllegalArgumentException.class,()->Research.plan("Hava durumu nasıl?"));
    }
    @Test public void weather()throws Exception {
        for(String value:new String[]{"Niğde hava durumu","Niğde’de hava durumu nasıl?","Niğde’de hava nasıl?","Hava durumu Niğde","Yarın Niğde hava kaç derece?"}){
            Research.Plan plan=Research.plan(value);
            assertEquals(value,Research.Kind.WEATHER,plan.kind);
            assertEquals(value,"Niğde",plan.term);
        }
        ArrayList<String> requests=new ArrayList<>();
        String report=Research.lookup(Research.plan("İzmir hava nasıl?"),url->{
            requests.add(url);
            return new JSONObject(requests.size()==1?"{results:[{name:'İzmir',country:'Türkiye',latitude:38.4,longitude:27.1}]}":
                "{current:{time:'11:00',temperature_2m:18,wind_speed_10m:8},daily:{temperature_2m_min:[6,9],temperature_2m_max:[21,25],precipitation_probability_max:[10,40]}}");
        });
        assertTrue(report.contains("18.0 °C"));
        assertTrue(requests.get(0).endsWith("name=%C4%B0zmir"));
        assertTrue(requests.get(1).endsWith("&latitude=38.4&longitude=27.1"));
        assertNull(Research.lookup(Research.plan("Ankara hava durumu"),url->new JSONObject("{}")));
    }
    @Test public void noAmountSent()throws Exception {
        Research.Plan rate=Research.plan("12,50 dolar kaç TL?");
        assertEquals(Research.Kind.RATE,rate.kind);
        String answer=Research.lookup(rate,url->{
            assertEquals("https://api.frankfurter.dev/v1/latest?base=USD&symbols=TRY",url);
            return new JSONObject("{base:USD,amount:1.0,date:'2026-01-20',rates:{TRY:30.80}}");
        });
        assertTrue(answer.contains("385,00 TL"));
        assertTrue(answer.contains("20.01.2026"));
        assertEquals("EUR",Research.plan("Bugün Euro ne kadar?").term);
        assertThrows(Exception.class,()->Research.lookup(rate,url->new JSONObject("{base:EUR,amount:1,date:'2026-01-20',rates:{TRY:0}}")));
    }
    @Test public void topicSources()throws Exception {
        Research.Plan p=Research.plan("Güneş sistemi nedir?");
        String page="{query:{pages:[{pageid:123,ns:0,title:'Güneş Sistemi',extract:'Güneş çevresinde...'}]}}";
        String answer=Research.lookup(p,url->{
            assertTrue(url.endsWith("&titles=G%C3%BCne%C5%9F+sistemi"));
            return new JSONObject(page);
        });
        assertTrue(answer.contains("Vikipedi"));
        assertTrue(answer.endsWith("curid=123"));
        assertNull(Research.article(p,new JSONObject(page.replace("ns:0","ns:1")),false));
        assertNull(Research.article(p,new JSONObject(page.replace("ns:0","ns:0,pageprops:{disambiguation:''}")),false));
        assertNull(Research.article(Research.plan("Mars"),new JSONObject(page),true));
        assertNull(Research.article(Research.plan("Ahmet Yılmaz kimdir"),new JSONObject(page),false));
        assertNull(Research.lookup(p,url->new JSONObject("{}")));
    }
}
