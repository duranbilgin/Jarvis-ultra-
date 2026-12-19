package com.jarvis.ultra;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class WakeMatcherTest {
    private static short[] sequence(int length,int[] hz,int amplitude){
        short[] a=new short[length];double phase=0;
        for(int i=0;i<length;i++){
            phase+=2*Math.PI*hz[Math.min(hz.length-1,i*hz.length/length)]/16000;
            a[i]=(short)(amplitude*(.78*Math.sin(phase)+.17*Math.sin(2*phase)));
        }
        return a;
    }
    private static float[][] f(short[] x){return WakeMatcher.features(x,x.length);}
    @Test public void samePatternAtDifferentGainAndRate(){
        float[][] a=f(sequence(16000,new int[]{370,620,490},7000));
        float[][] b=f(sequence(17600,new int[]{370,620,490},3300));
        assertNotNull(a);assertNotNull(b);
        assertTrue(WakeMatcher.distance(a,b)<.18f);
        assertTrue(WakeMatcher.matches(b,Arrays.asList(a,b),true));
    }
    @Test public void markedlyDifferentPatternRejected(){
        float[][] a=f(sequence(16000,new int[]{370,620,490},7000));
        float[][] b=f(sequence(16000,new int[]{1240,1680,1980},7000));
        assertFalse(WakeMatcher.matches(b,Collections.singletonList(a),false));
        assertFalse(WakeMatcher.matches(f(sequence(7000,new int[]{370,620,490},6000)),Collections.singletonList(a),false));
    }
    @Test public void noiseSilenceAndBoundsRejected(){
        assertNull(f(new short[16000]));
        assertNull(f(new short[48001]));
        assertNull(WakeMatcher.features(new short[200],10000));
        short[] noise=new short[16000];Random rng=new Random(602);
        for(int i=0;i<noise.length;i++)noise[i]=(short)(rng.nextInt(15001)-7500);
        assertNull(f(noise));
        assertFalse(WakeMatcher.matches(null,Collections.emptyList(),false));
    }
}
