package com.jarvis.ultra;

import org.junit.Test;
import static org.junit.Assert.*;

public class CallTargetTest {
    @Test public void brotherVariants(){
        for(String input:new String[]{"ahmet ağabeyimi ara","Ahmet abimi ara","Ahmet agabeyimi ara",
            "Yamaç Jarvis, Ahmet ağabeyimi arar mısın?","Ahmet abi telefon et","Ahmet abiyi ara"}){
            CallTarget target=CallTarget.parse(input);
            assertNotNull(input,target);
            assertEquals(input,4,target.score("Ahmet Abi"));
            assertTrue(input,target.score("Ahmet Yılmaz")>0);
            assertTrue(input,target.score("Ahmet Ağabey")>target.score("Ahmet"));
            assertEquals(input,0,target.score("Mehmet Abi"));
            assertEquals(input,0,target.score("Ahmetcan"));
        }
    }
    @Test public void names(){
        for(String[] sample:new String[][]{{"Ahmet’i ara","Ahmet"},{"Ahmeti ara","Ahmet İş"},
            {"Mehmedi ara","Mehmet"},{"Ayşeyi ara","Ayşe"},{"Ali'yi ara","Ali"},
            {"annemi ara","Annem"},{"babamı ara","Baba"},{"abimi ara","Ağabeyim"},
            {"kızımı ara","Kızım"},{"kişiyi ara Çağrı","Çağrı Öz"},{"Rehberden Şule'yi ara","Şule"}}){
            CallTarget target=CallTarget.parse(sample[0]);
            assertNotNull(sample[0],target);
            assertTrue(sample[0],target.score(sample[1])>0);
        }
        CallTarget target=CallTarget.parse("Ahmet ara");
        assertTrue(target.score("Ahmet Demir")>0&&target.score("Ahmet Yılmaz")>0);
    }
    @Test public void voiceChoice(){
        assertEquals(1,CallTarget.choiceIndex("İkinci",3));
        assertEquals(0,CallTarget.choiceIndex("birinci sıradaki",3));
        assertEquals(2,CallTarget.choiceIndex("3 numarayı ara",3));
        assertEquals(-1,CallTarget.choiceIndex("dört",3));
        assertEquals(-1,CallTarget.choiceIndex("iptal",3));
        assertEquals(-1,CallTarget.choiceIndex("Ahmet Demir",3));
        assertEquals(4,CallTarget.parse("Ara Ahmet Demir").score("Ahmet Demir"));
    }
    @Test public void unrelatedCommands(){
        for(String cmd:new String[]{"Ahmet'i arama","internette ara İstanbul","Google'da Ahmet ara","YouTube ara müzik",
            "WhatsApp aç","haritada ara ev","not al Ahmet ara","sohbet bir kelime ara","numarayı ara 555","7+8","ara","Ahmet'e mesaj gönder"})
            assertNull(cmd,CallTarget.parse(cmd));
        assertEquals("+905551234567",CallTarget.number("+90 (555) 123-45-67 ara"));
        assertNull(CallTarget.number("*123# ara"));
    }
}
