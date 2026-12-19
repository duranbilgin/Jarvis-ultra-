package com.jarvis.ultra;

import org.junit.Test;
import static org.junit.Assert.*;

public class QuickRequestTest {
    @Test public void acceptsExplicitTurkishCommands(){
        QuickRequest wifi=QuickRequest.parse("Wi‑Fi’yi aç");
        assertEquals(QuickRequest.Kind.WIFI,wifi.kind);
        assertEquals(QuickRequest.Goal.ON,wifi.goal);
        assertEquals(QuickRequest.Goal.OFF,QuickRequest.parse("Bluetooth'u kapat!").goal);
        assertEquals(QuickRequest.Kind.DATA,QuickRequest.parse("Mobil veriyi aç").kind);
        assertEquals(QuickRequest.Goal.STATE,QuickRequest.parse("Konum açık mı?").goal);
    }
    @Test public void avoidsAmbiguousAndSettingsCommands(){
        assertNull(QuickRequest.parse("Wi-Fi ayarlarını aç"));
        assertNull(QuickRequest.parse("Ayarları aç"));
        assertNull(QuickRequest.parse("wifi açma"));
        assertNull(QuickRequest.parse("Wi-Fi ve Bluetooth aç"));
        assertNull(QuickRequest.parse("Ağ: Wi-Fi açık mı diye sordu"));
    }
    @Test public void onlyNamesSupportedControls(){
        assertTrue(QuickRequest.matches(QuickRequest.Kind.WIFI,"Wi‑Fi, Açık"));
        assertTrue(QuickRequest.matches(QuickRequest.Kind.DATA,"Mobile data, Off"));
        assertFalse(QuickRequest.matches(QuickRequest.Kind.WIFI,"Wi‑Fi şifresini paylaş"));
        assertFalse(QuickRequest.matches(QuickRequest.Kind.DATA,"Veri dolaşımı"));
        assertFalse(QuickRequest.internet("İnternet ayarları"));
    }
}
