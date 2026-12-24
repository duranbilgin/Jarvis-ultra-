package com.jarvis.ultra;

import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.cert.Certificate;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class CommunityTest {
    private static final String SAMPLE=": waiting\r\n\r\n"+
        "data: {\"model\":\"koboldcpp/gemma-4-12B-it\",\"choices\":[{\"delta\":{\"reasoning_content\":\"private\"}}]}\n"+
        "data: {\"choices\":[{\"delta\":{\"content\":\"Güneş\"}}]}\n"+
        "data: {\"choices\":[{\"delta\":{\"content\":\" ışığı\"},\"finish_reason\":\"stop\"}]}\n"+
        "data: [DONE]\n\n";

    static class Connection extends HttpsURLConnection {
        final ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        int status=200;
        String reply=SAMPLE;
        boolean closed;
        Connection()throws Exception{super(new URL(Online.HORDE));}
        public void connect(){}
        public String getCipherSuite(){return "";}
        public Certificate[] getLocalCertificates(){return null;}
        public Certificate[] getServerCertificates(){return null;}
        public boolean usingProxy(){return false;}
        public void disconnect(){closed=true;}
        public int getResponseCode(){return status;}
        public OutputStream getOutputStream(){return bytes;}
        public InputStream getInputStream(){return new ByteArrayInputStream(reply.getBytes(StandardCharsets.UTF_8));}
    }

    @Test public void communitySendsOnlyApprovedTextWithoutAnyCredentials() throws Exception {
        Connection conn=new Connection();
        Online online=new Online(url->{assertEquals(Online.HORDE,url.toString());return conn;});
        JSONObject settings=Online.community().put("key","unused").put("history","unused");
        StringBuilder result=new StringBuilder();
        assertEquals("",online.stream(settings,"Bu bir soru.",result::append));
        assertEquals("Güneş ışığı",result.toString());
        assertEquals("gemma-4-12B-it",online.servedBy());
        assertNull(conn.getRequestProperty("Authorization"));
        assertNull(conn.getRequestProperty("x-api-key"));
        assertFalse(conn.getInstanceFollowRedirects());
        assertFalse(conn.getUseCaches());
        assertTrue(conn.closed);
        JSONObject body=new JSONObject(conn.bytes.toString("UTF-8"));
        assertFalse(body.toString().contains("unused"));
        assertTrue(body.getBoolean("stream"));
        assertEquals(4,body.getJSONArray("models").length());
        JSONObject opts=body.getJSONObject("horde");
        assertTrue(opts.getBoolean("trusted_workers"));
        assertTrue(opts.getBoolean("validated_backends"));
        assertFalse(opts.getBoolean("include_reasoning"));
        assertEquals("reject",opts.getString("context_fit"));
        JSONArray msgs=body.getJSONArray("messages");
        assertEquals(2,msgs.length());
        assertEquals("system",msgs.getJSONObject(0).getString("role"));
        assertEquals("Bu bir soru.",msgs.getJSONObject(1).getString("content"));
    }

    @Test public void comparisonKeepsTheFirstAnswerOut() throws Exception {
        assertTrue(Online.canCompare("Qwen4-long"));
        assertFalse(Online.canCompare("unknown"));
        assertFalse(Online.canCompare("Gemma-Qwen"));
        assertEquals("Gemma veya Llama",Online.alternatives("Qwen3.8-Flash-Next"));
        for(String previous:new String[]{"Gemma-4","Qwen3.8","Llama-3.2"}){
            JSONObject data=Online.payload(Online.community().put("avoid",previous).put("answer","PRIVATE"),"aynı soru");
            assertFalse(data.toString().contains("PRIVATE"));
            assertEquals("aynı soru",data.getJSONArray("messages").getJSONObject(1).getString("content"));
            JSONArray models=data.getJSONArray("models");
            assertEquals(previous.startsWith("Llama")?4:3,models.length());
            String family=previous.startsWith("G")?"gemma":previous.startsWith("Q")?"qwen":"llama";
            assertFalse(models.toString().toLowerCase(java.util.Locale.ROOT).contains(family));
        }
        assertEquals("Konu\n• Deneme",Online.readable("## Konu\n- **Deneme**"));
        assertEquals("`**abc**`",Online.readable("`**abc**`"));
    }

    @Test public void secondAnswerMustIdentifyAnEligibleModel() throws Exception{
        JSONObject settings=Online.community().put("avoid","Qwen4-35B-A3B");
        for(String model:new String[]{"unknown","Qwen3.8-Flash-Next",""}){
            Connection conn=new Connection();
            conn.reply=SAMPLE.replace("koboldcpp/gemma-4-12B-it",model);
            Online online=new Online(url->conn);
            assertEquals(Online.UNVERIFIED,online.stream(settings,"soru",s->fail("Unverified answer")));
        }
        Connection conn=new Connection();
        conn.reply=SAMPLE.replace("gemma-4-12B-it","Llama-3.2-3B-Instruct");
        Online online=new Online(url->conn);
        StringBuilder result=new StringBuilder();
        assertEquals("",online.stream(settings,"soru",result::append));
        assertEquals("Güneş ışığı",result.toString());
        assertEquals("Llama-3.2-3B-Instruct",online.servedBy());
    }

    @Test public void cloudPrefixDoesNotChangeWebOrDeviceCommands(){
        for(String prefix:new String[]{"ÇEVRİMİÇİ","cevrimici","çevrim içi","online sohbet","Çevrimiçi yapay zeka"})
            assertEquals("Uzayı anlat",Online.explicit(prefix+" Uzayı anlat"));
        for(String input:new String[]{"araştır Ankara","Ahmet ağabeyimi ara","pil durumu","çevrimiçinde","sohbet watsap aç"})
            assertNull(Online.explicit(input));
        assertEquals("",Online.explicit("çevrimiçi sohbet"));
    }

    @Test public void noSendingOnCancellationOrInvalidSize()throws Exception{
        Online client=new Online(url->{throw new AssertionError("unexpected request");});
        assertFalse(client.stream(Online.community(),new String(new char[4001]).replace('\0','x'),s->fail()).isEmpty());
        client.stop();
        assertEquals("Durduruldu.",client.stream(Online.community(),"soru",s->fail()));
    }

    @Test public void lostConnectionDoesNotSendTwiceOrLeakTheQuestion()throws Exception{
        for(IOException failure:new IOException[]{new java.net.UnknownHostException("private"),
                new java.net.ConnectException("private"),new java.net.SocketTimeoutException("private")}){
            int[] calls={0};
            Online online=new Online(url->{calls[0]++;throw failure;});
            String answer=online.stream(Online.community(),"private",s->fail("Unexpected token"));
            assertEquals(1,calls[0]);
            assertFalse(answer.contains("private"));
            assertTrue(answer.equals(Online.TIMEOUT)||answer.contains("bağlanılamadı"));
            assertTrue(online.servedBy().isEmpty());
        }
    }

    @Test public void noSilentRetryOnUpstreamErrorOrIncompleteStream()throws Exception{
        for(String reply:new String[]{SAMPLE.replace("stop","length"),SAMPLE.split("data: \\[DONE")[0],
             "data: {\"error\":{\"message\":\"untrusted\"}}\n\ndata: [DONE]\n",
             "data: [DONE]\n","data: {\"choices\":[]}\n","invalid\n"}){
            Connection conn=new Connection();conn.reply=reply;
            String error=new Online(url->conn).stream(Online.community(),"soru",s->{});
            assertFalse(error.isEmpty());
            assertFalse(error.contains("untrusted"));
        }
        for(int code:new int[]{301,307,401,402,429,503}){
            Connection conn=new Connection();conn.status=code;
            int[] calls={0};
            assertFalse(new Online(url->{calls[0]++;return conn;}).stream(Online.community(),"soru",s->fail()).isEmpty());
            assertEquals(1,calls[0]);
        }
    }

    @Test public void personalAccountsRemainIsolated() throws Exception {
        JSONObject cfg=new JSONObject().put("key","sample").put("model","my-model").put("url",Online.ROUTER);
        Connection conn=new Connection();
        assertEquals("",new Online(url->conn).stream(cfg,"Merhaba",s->{}));
        assertEquals("Bearer sample",conn.getRequestProperty("Authorization"));
        JSONObject data=new JSONObject(conn.bytes.toString("UTF-8"));
        assertEquals(1,data.getJSONArray("messages").length());
        assertEquals("my-model",data.getString("model"));
        assertFalse(data.has("horde"));
        Connection claude=new Connection();
        claude.reply="data: {\"type\":\"content_block_delta\",\"delta\":{\"text\":\"OK\"}}\n"+
            "data: {\"type\":\"message_stop\"}\n";
        cfg.put("url","https://api.anthropic.com/v1/messages");
        StringBuilder result=new StringBuilder();
        assertEquals("",new Online(url->claude).stream(cfg,"Merhaba",result::append));
        assertEquals("OK",result.toString());
        assertEquals("sample",claude.getRequestProperty("x-api-key"));
        assertNull(claude.getRequestProperty("Authorization"));
    }

    @Test public void badImportsNeverPassVerification() {
        for(byte[] file:new byte[][]{{},new byte[]{1,2,3},"GGUF fake".getBytes(StandardCharsets.UTF_8),new byte[]{80,75,3,4}})
            assertThrows(IOException.class,()->ModelImport.copy(new ByteArrayInputStream(file),new ByteArrayOutputStream(),()->false,p->{}));
        assertThrows(InterruptedIOException.class,()->ModelImport.copy(new ByteArrayInputStream(new byte[]{71,71,85,70}),
            new ByteArrayOutputStream(),()->true,p->{}));
    }
}
