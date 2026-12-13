package com.jarvis.ultra;

import org.junit.Test;
import static org.junit.Assert.*;

public class OnlineTest {
    @Test public void providerRequiresHttps() throws Exception {
        assertEquals("example.org",Online.endpoint("https://example.org/v1/chat/completions").getHost());
        for(String url:new String[]{"http://example.org","https://example.org/?key=test",
                "https://user@example.org","file:///etc","https://example.org/#key"}){
            assertThrows(Exception.class,()->Online.endpoint(url));
        }
    }

    @Test public void nonPrivateBridgeRejected(){
        for(String code:new String[]{"example.org/abc","8.8.8.8/abc","192.168.0.4/AA==",""}){
            assertThrows(Exception.class,()->new Bridge(code));
        }
    }
}
