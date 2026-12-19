package com.jarvis.ultra;

import org.junit.Test;
import static org.junit.Assert.*;

public class OrbitMotionTest {
    @Test public void pathsMoveAndCounterrotate(){
        assertTrue(OrbitMotion.turn(500,0,0)>OrbitMotion.turn(100,0,0));
        assertTrue(OrbitMotion.turn(500,1,0)<OrbitMotion.turn(100,1,0));
        assertTrue(OrbitMotion.turn(800,0,2)>OrbitMotion.turn(800,0,0));
        assertTrue(OrbitMotion.turn(800,0,6)<OrbitMotion.turn(800,0,0));
    }
    @Test public void phaseAndPulseStayBounded(){
        for(int t=0;t<360000;t+=999){
            float turn=OrbitMotion.turn(t,1,4),pulse=OrbitMotion.pulse(t);
            assertTrue(turn>=0&&turn<=360);
            assertTrue(pulse>=0&&pulse<=1);
        }
    }
    @Test public void respectsMotionAndBatteryCadence(){
        assertEquals(16,OrbitMotion.delay(false,false));
        assertTrue(OrbitMotion.delay(false,true)>OrbitMotion.delay(false,false));
        assertEquals(1000,OrbitMotion.delay(true,true));
    }
}
