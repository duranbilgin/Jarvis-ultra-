package com.jarvis.ultra;

import org.junit.Test;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import static org.junit.Assert.*;

public class CommandPlanTest {
    @Test public void naturalTurkishWithWakeAndApplicationLast(){
        CommandPlan p=CommandPlan.parse("Yamaç JARVIS: Feneri aç, sonra şarj kaç ve YouTube'u aç.");
        assertNotNull(p); assertNull(p.problem);
        assertEquals(Arrays.asList("feneri aç","pil durumunu söyle","youtube aç"),p.steps);
        assertTrue(p.requiresCamera());
    }

    @Test public void explicitPlanCanContainFiveSteps(){
        CommandPlan p=CommandPlan.parse("planla saat kaç;pil durumunu söyle; bugünün tarihi; ram durumunu söyle; takvimi aç");
        assertNull(p.problem);assertEquals(5,p.steps.size());assertFalse(p.requiresCamera());
    }

    @Test public void unsafeStepInvalidatesPlanBeforeExecution(){
        CommandPlan p=CommandPlan.parse("feneri aç sonra Ayşe'yi ara");
        assertNotNull(p.problem); assertTrue(p.steps.isEmpty());
        p.execute(step->{fail("Invalid plans cannot execute");return null;});
    }

    @Test public void rejectsMultipleAppOpens(){
        CommandPlan p=CommandPlan.parse("saat kaç ve Instagram aç ve YouTube aç");
        assertNotNull(p.problem); assertTrue(p.steps.isEmpty());
    }

    @Test public void keepsSingleCommandsAndFreeTextOutOfPlanner(){
        assertNull(CommandPlan.parse("feneri aç"));
        assertNull(CommandPlan.parse("not al kahve al ve sonra markete uğra"));
        assertNull(CommandPlan.parse("yarın hava nasıl ve ne giymeliyim"));
    }

    @Test public void rejectsEmptyAndOversizedPlans(){
        assertNotNull(CommandPlan.parse("planla").problem);
        assertNotNull(CommandPlan.parse("planla saat kaç;;pil durumunu söyle").problem);
        assertNotNull(CommandPlan.parse("planla saat kaç;pil durumunu söyle;bugünün tarihi;ram durumunu söyle;telefon bilgilerini söyle; takvimi aç").problem);
    }

    @Test public void orderedExecutionAndSummary(){
        CommandPlan p=CommandPlan.parse("feneri aç ardından saat kaç ve WhatsApp'ı aç");
        assertNull(p.problem);
        List<String> seen=new ArrayList<>();
        String result=p.execute(step->{
            seen.add(step);
            return step.equals("feneri aç")?"Fener açıldı":step.equals("saat kaç")?"14:15":"Başlatma isteği gönderildi.";
        });
        assertEquals(p.steps,seen);
        assertEquals("1. Fener açıldı\n2. 14:15\n3. Başlatma isteği gönderildi.",result);
    }

    @Test public void stopsAtFailure(){
        CommandPlan p=CommandPlan.parse("feneri aç sonra pil durumunu söyle ve Instagram aç");
        List<String> seen=new ArrayList<>();
        String result=p.execute(step->{seen.add(step);return "Fener bulunamadı";});
        assertEquals(Arrays.asList("feneri aç"),seen);
        assertTrue(result.contains("Kalan işlemler çalıştırılmadı"));
    }
}
