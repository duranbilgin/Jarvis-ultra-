package com.jarvis.ultra;

import org.junit.Test;
import static org.junit.Assert.*;

public class WakeSegmenterTest {
    private static short[] level(int amplitude){
        short[] out=new short[WakeSegmenter.FRAME];
        for(int i=0;i<out.length;i++)out[i]=(short)(i%2==0?amplitude:-amplitude);
        return out;
    }
    private static void feed(WakeSegmenter detector,short[] sample,int count,WakeSegmenter.Segment listener){
        for(int i=0;i<count;i++)detector.feed(sample,sample.length,listener);
    }
    @Test public void quietNeverStartsRecognition(){
        WakeSegmenter gate=new WakeSegmenter();
        feed(gate,level(40),120,(pcm,n)->fail("quiet produced speech"));
        gate.close();
    }
    @Test public void acceptsOneBoundedPhraseAfterPause(){
        WakeSegmenter gate=new WakeSegmenter();
        int[] seen={0};
        WakeSegmenter.Segment handle=(pcm,n)->{seen[0]++;assertTrue(n>=6000);assertTrue(n<WakeSegmenter.MAX);};
        feed(gate,level(18),30,handle);
        feed(gate,level(1700),48,handle);
        assertEquals(0,seen[0]);
        feed(gate,level(19),24,handle);
        assertEquals(1,seen[0]);
        gate.close();
    }
    @Test public void extendedSoundIsNotSlicedIntoWakeCandidates(){
        WakeSegmenter gate=new WakeSegmenter();
        WakeSegmenter.Segment handle=(pcm,n)->fail("extended sound produced a candidate");
        feed(gate,level(1700),240,handle);
        feed(gate,level(0),24,handle);
        gate.close();
    }
}
