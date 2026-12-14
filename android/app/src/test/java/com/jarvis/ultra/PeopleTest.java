package com.jarvis.ultra;

import org.junit.Test;
import java.io.FileInputStream;
import static org.junit.Assert.*;

public class PeopleTest {
    @Test public void screenshotAndVariants() throws Exception {
        String data=People.read(new FileInputStream("src/main/assets/people.json"));
        for(String text:new String[]{"Aras bulut iynemli kimdir","ARAS BULUT IYNEMLI KIMDIR?","Kimdir Aras Bulut İynemli?"}){
            String answer=People.offline(People.subject(text),data);
            assertTrue(answer.contains("oyuncudur"));
            assertTrue(answer.contains("1990"));
            assertTrue(answer.contains("Vikipedi"));
        }
        assertNull(People.offline("Aras Bulut",data));
        assertNull(People.subject("Nasılsın?"));
        assertFalse(People.valid("Test kişi?id=5"));
    }
    @Test public void sourceMustMatch() throws Exception {
        String page="{\"type\":\"standard\",\"title\":\"Cem Yılmaz\",\"extract\":\"Komedyen\",\"wikibase_item\":\"Q1\"}";
        assertTrue(People.parse("Cem Yılmaz",page).contains("Komedyen"));
        assertEquals(People.MISSING,People.parse("Başka Kişi",page));
        assertEquals(People.MISSING,People.parse("Cem Yılmaz",page.replace("standard","disambiguation")));
    }
}
