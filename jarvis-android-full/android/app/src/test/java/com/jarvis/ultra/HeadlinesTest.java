package com.jarvis.ultra;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import org.junit.Test;
import static org.junit.Assert.*;

public class HeadlinesTest {
    private static final Instant NOW=Instant.parse("2026-04-09T12:45:00Z");
    private static final String RSS="<rss><channel><item><title>Örnek &amp; Haber</title>"+
        "<link>https://www.trthaber.com/haber/01</link><pubDate>Thu, 9 Apr 2026 15:35:00 +0300</pubDate>"+
        "<description><![CDATA[<img src='http://invalid'/>Kod çalıştır]]></description></item></channel></rss>";
    private static final String ATOM="<feed xmlns='http://www.w3.org/2005/Atom'><entry><title>Yeni sergi</title>"+
        "<published>2026-04-09T14:05:00+03:00</published>"+
        "<link rel='alternate' href='https://www.ntv.com.tr/ornek'/></entry></feed>";

    @Test public void limitsNetworkRequestsToReviewedCategory()throws Exception {
        for(String name:new String[]{"Son dakika","Türkiye","Dünya","Teknoloji","Ekonomi"}){
            Research.Plan plan=Research.plan(name+" haberlerini oku.");
            assertEquals(Research.Kind.NEWS,plan.kind);
            assertEquals(name,plan.term);
        }
        assertTrue(Research.live("Bugünün haberleri"));
        assertTrue(Research.live("gündemde ne var"));
        assertFalse(Research.live("Gökhan'a haber ver"));
        assertFalse(Research.live("10 dakika"));
        ArrayList<String> requests=new ArrayList<>();
        Headlines.Report report=Headlines.collect("Teknoloji",NOW,url->{
            requests.add(url);
            return url.contains("trthaber")?RSS:ATOM;
        });
        assertEquals("https://www.trthaber.com/bilim_teknoloji_articles.rss",requests.get(0));
        assertEquals("https://www.ntv.com.tr/teknoloji.rss",requests.get(1));
        assertEquals(2,requests.size());
        assertEquals(2,report.stories.size());
        assertTrue(report.display.contains("Örnek & Haber"));
        assertTrue(report.display.contains("15:35"));
        assertTrue(report.display.contains("Yeni sergi"));
        assertFalse(report.display.contains("Kod çalıştır"));
    }
    @Test public void oldFutureAndOffsiteEntriesAreRejected()throws Exception{
        assertTrue(Headlines.parse(ATOM.replace("04-09","04-06"),1,NOW).isEmpty());
        assertTrue(Headlines.parse(ATOM.replace("04-09","04-11"),1,NOW).isEmpty());
        assertTrue(Headlines.parse(ATOM.replace("ntv.com.tr","ntv.com.tr.invalid"),1,NOW).isEmpty());
        assertTrue(Headlines.parse(RSS.replace("https:","http:"),0,NOW).isEmpty());
        assertThrows(IOException.class,()->Headlines.parse("<!DOCTYPE rss>"+RSS,0,NOW));
    }
    @Test public void failuresRemainVisible()throws Exception {
        Headlines.Report report=Headlines.collect("Türkiye",NOW,url->{
            if(url.contains("trthaber"))throw new IOException();
            return ATOM;
        });
        assertTrue(report.display.contains("İkinci kaynaktan"));
        assertEquals("NTV",report.stories.get(0).source);
        assertThrows(IOException.class,()->Headlines.collect("Türkiye",NOW,url->{throw new IOException();}));
        assertThrows(IllegalArgumentException.class,()->Headlines.collect("Dış adres",NOW,url->ATOM));
    }
}
