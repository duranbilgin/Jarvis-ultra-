package com.jarvis.ultra;
import org.junit.Test;
import static org.junit.Assert.*;

public class RedmiEvidenceTest {
    @Test public void wifiNeedsObservedTransitionAndAcknowledgement(){
        assertTrue(RedmiEvidence.wifiChanged("Kapalı","Açık","Açık",true));
        assertTrue(RedmiEvidence.wifiChanged("Açık","Kapalı","Kapalı",true));
        assertFalse(RedmiEvidence.wifiChanged("Açık","Açık","Açık",true));
        assertFalse(RedmiEvidence.wifiChanged("Kapalı","Açık","Açık",false));
        assertFalse(RedmiEvidence.wifiChanged("Kapalı","Değişiyor","Açık",true));
        assertFalse(RedmiEvidence.wifiChanged("Durum yok","Açık","Açık",true));
    }
    @Test public void onlyAnOffScreenMatchBeforeDeadlinePasses(){
        assertTrue(RedmiEvidence.wakePassed(true,100,200));
        assertFalse(RedmiEvidence.wakePassed(false,100,200));
        assertFalse(RedmiEvidence.wakePassed(true,200,200));
        assertFalse(RedmiEvidence.wakePassed(true,201,200));
        assertFalse(RedmiEvidence.wakePassed(true,100,0));
    }
    @Test public void silenceAndConstantBiasAreNotAnAudioSignal(){
        short[] frame=new short[320];
        assertFalse(RedmiEvidence.voiceFrame(frame,320));
        java.util.Arrays.fill(frame,(short)500);
        assertFalse(RedmiEvidence.voiceFrame(frame,320));
        for(int i=0;i<frame.length;i++)frame[i]=(short)(i%2==0?-300:300);
        assertTrue(RedmiEvidence.voiceFrame(frame,320));
        assertFalse(RedmiEvidence.voiceFrame(frame,50));
        assertFalse(RedmiEvidence.voiceFrame(frame,321));
    }
}
