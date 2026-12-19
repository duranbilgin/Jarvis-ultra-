package com.jarvis.ultra;

import org.junit.Test;
import org.json.JSONObject;
import java.net.URI;
import java.util.Collections;
import static org.junit.Assert.*;

public class ReleaseSpecTest {
    private final URI channel=ReleaseSpec.https("https://updates.example.org/android/version.json");
    private static JSONObject sample()throws Exception{
        return new JSONObject().put("package","com.jarvis.ultra.preview")
            .put("versionCode",25).put("sizeBytes",94000000).put("versionName","0.7.8")
            .put("apk","https://updates.example.org/android/JARVIS.apk")
            .put("sha256","0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef").put("notes","Düzeltmeler");
    }
    @Test public void parsesVersionAndNotes()throws Exception{
        ReleaseSpec r=ReleaseSpec.parse(channel,sample().toString(),"com.jarvis.ultra.preview");
        assertEquals(25,r.versionCode);assertEquals("0.7.8",r.version);assertEquals("Düzeltmeler",r.notes);
    }
    @Test public void refusesWrongSiteOrPackage()throws Exception{
        try{ReleaseSpec.parse(channel,sample().put("apk","https://other.example.org/a.apk").toString(),"com.jarvis.ultra.preview");fail();}
        catch(IllegalArgumentException correct){}
        try{ReleaseSpec.parse(channel,sample().toString(),"com.jarvis.ultra.release");fail();}
        catch(IllegalArgumentException correct){}
    }
    @Test public void rejectsUntrustedSourceFormats() {
        for(String value:new String[]{"http://example.org/a.json","file:///tmp/a","https://192.168.1.1/a",
            "https://example.org:7777/a","https://user@example.org/a","https://example.org/a?x=y"})
            try{ReleaseSpec.https(value);fail(value);}catch(IllegalArgumentException correct){}
    }
    @Test public void newerVersionAndSameSignerAndPackageAreRequired(){
        java.util.Set<String> old=Collections.singleton("local");
        assertTrue(UpdateCenter.isUpgrade("same","same",21,22,old,old));
        assertFalse(UpdateCenter.isUpgrade("same","different",21,22,old,old));
        assertFalse(UpdateCenter.isUpgrade("same","same",21,21,old,old));
        assertFalse(UpdateCenter.isUpgrade("same","same",21,20,old,old));
        assertFalse(UpdateCenter.isUpgrade("same","same",21,22,old,Collections.singleton("other")));
    }
}
