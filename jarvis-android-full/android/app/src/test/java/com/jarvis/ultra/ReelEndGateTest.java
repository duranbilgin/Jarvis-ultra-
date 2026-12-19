package com.jarvis.ultra;
import org.junit.Test;
import static org.junit.Assert.*;

public class ReelEndGateTest {
    @Test public void realWrapOnce(){
        ReelEndGate gate=new ReelEndGate();
        assertFalse(gate.update("id-1",10000,9030,8410,3,8500));
        assertFalse(gate.update("id-1",10000,9700,9100,3,9100));
        assertTrue(gate.update("id-1",10000,90,9600,3,9800));
        assertFalse(gate.update("id-1",10000,9900,18700,3,18800));
        assertFalse(gate.update("id-1",10000,40,19100,3,19200));
    }
    @Test public void timerOrPauseCannotTrigger(){
        ReelEndGate gate=new ReelEndGate();
        assertFalse(gate.update("id-1",10000,9700,9100,3,9100));
        assertFalse(gate.update("id-1",10000,9700,9100,3,12000));
        assertFalse(gate.update("id-1",10000,9760,9300,2,13200));
        assertFalse(gate.update(null,10000,20,13400,3,13400));
        assertFalse(gate.update("id-2",10000,150,13500,3,13500));
    }
    @Test public void actualEndNeedsPlayerPosition(){
        ReelEndGate gate=new ReelEndGate();
        assertFalse(gate.update("a",9000,8400,8440,3,8530));
        assertFalse(gate.update("a",9000,8750,8800,3,9100));
        assertTrue(gate.update("a",9000,9000,9200,1,9500));
    }
}
