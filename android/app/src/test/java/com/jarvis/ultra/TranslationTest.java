package com.jarvis.ultra;

import org.junit.Test;
import static org.junit.Assert.*;

public class TranslationTest {
    @Test public void directionAndText(){
        for(String s:new String[]{"Çevir Türkçeye Hello","cevir turkceye Hello","Türkçeye çevir: Hello","Şunu Türkçeye çevir: Hello"}){
            Translation request=Translation.parse(s);
            assertNotNull(s,request);
            assertEquals("Hello",request.input);
            assertEquals("entr",request.pair());
        }
        Translation other=Translation.parse("İngilizceye çevir: \nGünaydın.\nAhmet'i ara");
        assertEquals("Günaydın.\nAhmet'i ara",other.input);
        assertEquals("tren",other.pair());
        assertEquals("tren",Translation.parse("CEVIR INGILIZCEYE selam").pair());
        assertNull(Translation.parse("çevir Fransızcaya Test"));
        assertNull(Translation.parse("not al Türkçeye çevir"));
        assertEquals("",Translation.parse("İngilizceye çevir").input);
    }
}
