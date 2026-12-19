package com.jarvis.ultra;
import org.junit.Test;
import static org.junit.Assert.*;

public class QualityTest {
    @Test public void adaptive(){
        StreamQuality q=new StreamQuality();
        assertEquals(720,q.height());
        for(int i=0;i<6;i++)q.sample(50,60);
        assertEquals(480,q.height());
        assertEquals(30,q.rate(60));
        for(int i=0;i<120;i++)q.sample(5,60);
        assertEquals(1080,q.height());
        q.select(4);
        for(int i=0;i<50;i++)q.sample(100,60);
        assertEquals(2160,q.height());
        assertEquals(60,q.rate(60));
    }
}
