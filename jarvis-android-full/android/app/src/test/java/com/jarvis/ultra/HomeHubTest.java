package com.jarvis.ultra;
import org.junit.Test;
import static org.junit.Assert.*;
public class HomeHubTest {
    @Test public void services(){
        assertEquals("/api/states/light.salon",HomeHub.route("light.salon",0));
        assertEquals("/api/services/switch/turn_on",HomeHub.route("switch.tv",1));
        assertEquals("/api/services/climate/turn_off",HomeHub.route("climate.ev",2));
        assertThrows(IllegalArgumentException.class,()->HomeHub.route("light.abc/xyz",2));
        assertThrows(IllegalArgumentException.class,()->HomeHub.route("lock.door",1));
    }
}
