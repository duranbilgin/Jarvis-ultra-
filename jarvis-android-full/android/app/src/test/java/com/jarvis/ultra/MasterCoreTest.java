package com.jarvis.ultra;

import org.junit.Test;
import static org.junit.Assert.*;

public class MasterCoreTest {
    @Test public void emergencyStopInvalidatesPendingApproval() {
        MasterCore core=new MasterCore();
        long ticket=core.offer();
        core.stopped();
        assertFalse(core.current(ticket));
        core.result(ticket,true);
        assertTrue(core.summary().contains("Tamamlanan: 0"));
        assertTrue(core.summary().contains("İptal: 1"));
        assertTrue(core.summary().contains("Durdurma uygulandı"));
    }

    @Test public void changingPolicyInvalidatesPendingApproval() {
        MasterCore core=new MasterCore();
        long ticket=core.offer();
        core.setLocalOnly(true);
        assertTrue(core.localOnly());
        assertFalse(core.current(ticket));
        assertTrue(CommandPlan.parse("saat kaç ve YouTube'u aç").hasExternalStep());
        assertFalse(CommandPlan.parse("saat kaç ve pil durumunu söyle").hasExternalStep());
    }

    @Test public void successfulOrFailedPlansAreCountedExactlyOnce() {
        MasterCore core=new MasterCore();
        long done=core.offer();
        core.result(done,true);
        core.result(done,true);
        long failed=core.offer();
        core.result(failed,false);
        assertTrue(core.summary().contains("Tamamlanan: 1"));
        assertTrue(core.summary().contains("Kesilen: 1"));
        assertFalse(core.current(failed));
    }

    @Test public void failedStepDoesNotRunLaterSteps() {
        int[] calls={0};
        boolean[] ok={true};
        CommandPlan.parse("feneri aç ve saat kaç").execute(step->{
            calls[0]++;return null;
        },done->ok[0]=done);
        assertEquals(1,calls[0]);
        assertFalse(ok[0]);
    }
}
