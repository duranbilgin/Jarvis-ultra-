package com.jarvis.ultra;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;

public class PictureTest {
    static final String TAG="abcdef0123456789abcdef0123456789abcdef0123456789abcdef0123456789";
    static final byte[] JPEG={(byte)255,(byte)216,10,0,10,10,(byte)255,(byte)217};

    private static byte[] packet(boolean unchanged,byte[] data)throws Exception{
        JSONObject header=new JSONObject().put("tag",TAG).put("unchanged",unchanged).put("control",false);
        ByteArrayOutputStream packet=new ByteArrayOutputStream();
        packet.write(("YF2\n"+header+"\n").getBytes(StandardCharsets.UTF_8));
        packet.write(data);
        return packet.toByteArray();
    }
    @Test public void preservesBinaryAndReadsLegacyServer()throws Exception {
        Picture pic=new Picture();
        byte[] response=packet(false,JPEG);
        JSONObject header=pic.decode(response,null,720);
        assertSame(response,pic.data);
        assertEquals(TAG,header.getString("tag"));
        assertArrayEquals(JPEG,Arrays.copyOfRange(pic.data,pic.offset,pic.offset+pic.length));
        assertFalse(pic.unchanged);
        byte[] json=new JSONObject().put("jpeg",Base64.getEncoder().encodeToString(JPEG)).toString().getBytes(StandardCharsets.UTF_8);
        assertFalse(pic.decode(json,null,720).has("jpeg"));
        assertArrayEquals(JPEG,pic.data);
        assertEquals(0,pic.offset);
    }
    @Test public void stillRequiresPreviousImage()throws Exception {
        Picture pic=new Picture();
        byte[] response=packet(true,new byte[0]);
        assertThrows(IOException.class,()->pic.decode(response,null,720));
        assertThrows(IOException.class,()->pic.decode(response,"unknown",720));
        assertThrows(IOException.class,()->pic.decode(packet(true,JPEG),TAG,720));
        pic.decode(response,TAG,720);
        assertTrue(pic.unchanged);
        assertNull(pic.data);
        assertEquals(0,pic.length);
    }
    @Test public void enforcesSizeAndType()throws Exception{
        Picture pic=new Picture();
        assertThrows(IOException.class,()->pic.decode(packet(false,new byte[0]),null,720));
        assertThrows(IOException.class,()->pic.decode(packet(false,new byte[95]),null,720));
        assertThrows(IOException.class,()->pic.decode(packet(false,Arrays.copyOf(JPEG,270001)),null,720));
        assertThrows(IOException.class,()->pic.decode(packet(false,Arrays.copyOf(JPEG,2050001)),null,2160));
        assertThrows(IOException.class,()->pic.decode("YF2\ntruncated".getBytes(StandardCharsets.UTF_8),null,720));
        JSONObject denied=pic.decode("{\"error\":\"permission\"}".getBytes(StandardCharsets.UTF_8),TAG,720);
        assertTrue(denied.has("error"));
        assertNull(pic.data);
        assertFalse(pic.unchanged);
    }
}
