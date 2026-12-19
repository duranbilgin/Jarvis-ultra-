package com.jarvis.ultra;
import org.junit.Test;
import static org.junit.Assert.*;

public class TurkishAuditTest {
    @Test public void spokenAlarms(){
        assertEquals("alarm kur 08:00",Router.canon("Sabah sekize alarm kur"));
        assertEquals("alarm kur 21:30",Router.canon("Akşam dokuz buçuk alarm kur"));
        assertEquals("alarm kur 07:15",Router.canon("Saat 07:15 alarm kur"));
        assertNull(AlarmWords.parse("25 alarm kur"));
        assertNull(AlarmWords.parse("yarın sekize alarm kur"));
    }
    @Test public void calendarDraftDates(){
        java.time.ZonedDateTime now=java.time.ZonedDateTime.parse("2026-12-16T09:00:00+03:00[Europe/Istanbul]");
        CalendarDraft event=CalendarDraft.parse("takvime ekle yarın saat 08:30 Toplantı",now);
        assertEquals("2026-12-17",event.start.toLocalDate().toString());
        assertEquals("08:30",event.start.toLocalTime().toString());
        CalendarDraft repeat=CalendarDraft.parse("hatırlatma her hafta 10:30 Nöbet",now);
        assertEquals("FREQ=WEEKLY",repeat.rrule);
        assertEquals("Nöbet",repeat.title);
    }
    @Test public void wakePhraseBoundary(){
        assertEquals("Ahmet’i ara",WakePhrase.command("YAMAÇ JARVIS, Ahmet’i ara",""));
        assertEquals("feneri aç",WakePhrase.command("Jarvis: feneri aç",""));
        assertEquals("saat kaç",WakePhrase.command("Merhaba Yamaç saat kaç","Merhaba Yamaç"));
        assertEquals("",WakePhrase.command("JARVIS",""));
        assertNull(WakePhrase.command("Jarvisli feneri aç",""));
        assertFalse(WakePhrase.valid("https://example.test"));
    }
    @Test public void intentWordsDoNotSend(){
        assertArrayEquals(new String[]{"Ahmet","Yarın geç geleceğim"},WhatsDraft.parse("Ahmet’e Yarın geç geleceğim yaz"));
        assertNull(WhatsDraft.parse("Ahmet’i ara"));
        assertNull(WhatsDraft.parse("sms yaz 05550000000 test"));
        assertEquals("gmail aç",Router.canon("Gmail’i aç"));
        assertEquals("haritalar aç",Router.canon("Google Haritalar aç"));
    }
}
