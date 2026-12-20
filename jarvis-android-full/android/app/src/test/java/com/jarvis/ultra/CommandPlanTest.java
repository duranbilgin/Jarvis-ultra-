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

    @Test public void extendedPlannerCanCalculateAndOpenTimer(){
        CommandPlan p=CommandPlan.parse("Hesapla 12 çarpı 7, sonra pil durumunu söyle ve 5 dakikaya zamanlayıcı kur.");
        assertNull(p.problem); assertEquals("84",CommandPlan.calculation(p.steps.get(0)));
        assertEquals("zamanlayıcı kur 5",p.steps.get(2));
        assertEquals("Zamanlayıcı ekranı: 5 dk",p.label(p.steps.get(2)));
    }

    @Test public void validatesTimerAndAlarmBeforeAnyAction(){
        assertNotNull(CommandPlan.parse("feneri aç ve zamanlayıcı kur 0").problem);
        assertNotNull(CommandPlan.parse("feneri aç ve alarm kur 25:00").problem);
        CommandPlan p=CommandPlan.parse("saat kaç ve sabah sekize alarm kur");
        assertNull(p.problem);assertEquals("alarm kur 08:00",p.steps.get(1));
    }

    @Test public void cameraCanOnlyBeOpenedAtEnd(){
        assertNull(CommandPlan.parse("feneri kapat ve kamerayı aç").problem);
        assertNotNull(CommandPlan.parse("saat kaç ve kamerayı aç ve pil durumunu söyle").problem);
        assertNotNull(CommandPlan.parse("saat kaç ve gizlice fotoğraf çek").problem);
    }

    @Test public void smsDraftPreservesMeaningAndCase(){
        CommandPlan p=CommandPlan.parse("Pil durumunu söyle, sonra SMS taslağı 05550000000: Merhaba Ayşe ve Ali! Sonra görüşürüz.");
        assertNull(p.problem);
        assertEquals("sms yaz 05550000000 Merhaba Ayşe ve Ali! Sonra görüşürüz.",p.steps.get(1));
        assertTrue(p.label(p.steps.get(1)).endsWith("(gönderilmez)"));
        assertNull(CommandPlan.parse("sms yaz 05550000000 Merhaba ve sonra görüşürüz."));
        assertNotNull(CommandPlan.parse("saat kaç ve sms yaz 05550000000 Selam").problem);
    }

    @Test public void invalidCalculationCannotRunEarlierSteps(){
        assertNotNull(CommandPlan.parse("pil durumunu söyle ve hesapla 3 bölü 0").problem);
    }
}
