package com.jarvis.ultra;
import org.junit.Test;
import static org.junit.Assert.*;

public class RouterTest {
    @Test public void whatsappWithoutModel(){
        for(String input:new String[]{"watsap aç","sohbet watsap aç","WhatsApp’ı aç","WhatsApp'ı aç",
            "Hey Jarvis, vatsap aç","Whats App aç","whatsappı aç","WhatsApp açar mısın?"}){
            assertEquals(input,"whatsapp aç", Router.canon(input));
        }
    }
    @Test public void leaveMessageAlone(){
        assertEquals("whatsapp mesaj 90555 Test", Router.canon("whatsapp mesaj 90555 Test"));
        assertEquals("WhatsApp açma",Router.canon("WhatsApp açma"));
        assertNotNull(Router.reply("x uygulamasını aç"));
    }
    @Test public void localMath(){
        assertEquals("14",Router.reply("2+3*4"));
        assertEquals("20",Router.reply("(2+3) çarpı 4 kaç eder?"));
        assertEquals("2,75",Router.reply("1,25 artı 1,5"));
        assertTrue(Router.reply("8/(2-2)").contains("tanımsız"));
        assertEquals("56",Router.reply("7 × 8"));
        assertEquals("0,5",Router.reply("1/2"));
        assertEquals("pil durumunu söyle",Router.canon("Şarjım kaç?"));
    }
}
