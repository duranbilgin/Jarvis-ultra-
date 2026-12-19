package com.jarvis.ultra;

import org.junit.Test;
import static org.junit.Assert.*;

public class LearningRuleTest {
    @Test public void comparesTurkishPhrasingWithoutFuzzyGuessing(){
        assertEquals(LearningRule.key("ORTAMI  AYDINLAT!"),LearningRule.key("Ortamı aydınlat"));
        assertNotEquals(LearningRule.key("Ortamı aydınlat"),LearningRule.key("Odayı aydınlat"));
        assertEquals("öğleyi göster",LearningRule.key("Öğleyi göster?"));
    }
    @Test public void neverAcceptsPrivilegedOrExternalFlows(){
        assertNull(LearningRule.key("Ahmet ara"));
        assertNull(LearningRule.key("şifre gir"));
        assertNull(LearningRule.key("her şeyi sil"));
        assertNull(LearningRule.key("https://example.test"));
        assertNull(LearningRule.key("deneme\nkomutu"));
        assertNull(LearningRule.key("Mesaj gönder"));
        assertNull(LearningRule.key("0 555 1234567"));
    }
    @Test public void aTaughtPhraseChangesTheActualRoute() throws Exception {
        org.json.JSONObject map=new org.json.JSONObject();
        assertNull(LearnedCommands.match(map,"Ortamı aydınlat"));
        LearnedCommands.record(map,"Ortamı aydınlat",LearningRule.Action.LIGHT_ON);
        assertEquals(LearningRule.Action.LIGHT_ON,LearnedCommands.match(new org.json.JSONObject(map.toString()),"ortamı aydınlat!"));
        LearnedCommands.record(map,"ORTAMI AYDINLAT",LearningRule.Action.LIGHT_OFF);
        assertEquals(LearningRule.Action.LIGHT_OFF,LearnedCommands.match(map,"ortamı aydınlat"));
        assertTrue(LearnedCommands.revert(map));
        assertEquals(LearningRule.Action.LIGHT_ON,LearnedCommands.match(map,"ortamı aydınlat"));
        assertTrue(LearnedCommands.drop(map,"ortamı aydınlat"));
        assertNull(LearnedCommands.match(map,"ortamı aydınlat"));
        assertTrue(LearnedCommands.revert(map));
        assertEquals(LearningRule.Action.LIGHT_ON,LearnedCommands.match(map,"ortamı aydınlat"));
    }
    @Test public void learnedQuestionMatchesExactly(){
        assertEquals(LearnedAnswers.key("İŞ SAATİ  KAÇ?"),LearnedAnswers.key("iş saati kaç?"));
        assertNotEquals(LearnedAnswers.key("iş saati kaç?"),LearnedAnswers.key("iş saati kaç"));
        assertEquals("",LearnedAnswers.key(null));
    }
    @Test public void actionIdsStayInsideTheLocalAllowlist(){
        assertEquals("feneri aç",LearningRule.Action.byId("fener_ac").command);
        assertNull(LearningRule.Action.byId("shell"));
        assertNull(LearningRule.Action.byId("sms"));
        assertNull(LearningRule.Action.byId("whatsapp"));
        assertNull(LearningRule.Action.byId("sil"));
    }
}
