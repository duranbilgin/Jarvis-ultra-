package com.jarvis.ultra;

import org.junit.Test;
import java.io.*;
import java.util.Base64;
import java.util.concurrent.TimeUnit;
import java.util.zip.*;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeNotNull;

public class InteropTest {
    @Test(timeout=30000) public void pythonServerAndJavaClient() throws Exception {
        String fixture=System.getenv("JARVIS_FIXTURE");
        assumeNotNull(fixture);
        Process server=new ProcessBuilder("python",fixture).redirectError(ProcessBuilder.Redirect.INHERIT).start();
        try(BufferedReader input=new BufferedReader(new InputStreamReader(server.getInputStream()))){
            String code=input.readLine();
            assertNotNull(code);
            Bridge client=new Bridge(code);
            assertTrue(client.request("pair","").has("key"));
            assertTrue(client.request("frame","").has("error"));
            Bridge video=client.channel();
            for(int i=0;i<3;i++)assertTrue(video.frame("").has("error"));
            assertTrue(video.frame("drop").getBoolean("restored"));
            video.close();
            Bridge share=client.channel();
            byte[] payload=Transfers.download(share,Transfers.offer(share));
            assertEquals(76800,payload.length);
            for(int i=0;i<payload.length;i++)assertEquals((byte)i,payload[i]);
            Transfers.upload(share,"örnek.bin","file",payload);
            share.close();
            new Bridge(code.replace("127.0.0.1","100.64.0.1"));
            assertThrows(IOException.class,()->new Bridge(code.replace("127.0.0.1","100.128.0.1")));
            assertTrue(client.request("pad","").has("error"));
            assertTrue(client.request("chat","test").has("error"));
            byte[] doc=Base64.getDecoder().decode(client.request("word","İşlem").getString("file"));
            boolean found=false;
            try(ZipInputStream zip=new ZipInputStream(new ByteArrayInputStream(doc))){
                ZipEntry entry;
                while((entry=zip.getNextEntry())!=null){
                    if("word/document.xml".equals(entry.getName())){
                        found=new String(zip.readAllBytes(),"UTF-8").contains("İşlem");
                    }
                }
            }
            assertTrue(found);
            assertThrows(Exception.class,()->new Bridge(code).request("pair",""));
            client.close();
            assertThrows(IOException.class,()->client.request("poll",""));
        }finally{
            server.getOutputStream().close();
            if(!server.waitFor(2,TimeUnit.SECONDS))server.destroyForcibly();
        }
    }
}
