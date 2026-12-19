package com.jarvis.ultra;

import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class TicketsTest {
    @Test public void eskiSesliKomutCalisir(){
        String[] v=Tickets.parseCreate("Arıza ekle elektrik;Koridor lambası");
        assertArrayEquals(new String[]{"Elektrik","Koridor lambası"},v);
    }
    @Test public void noktalamaOlmadanKayit(){
        assertArrayEquals(new String[]{"İklimlendirme","Klima soğutmuyor"},
            Tickets.parseCreate("arıza ekle iklimlendirme Klima soğutmuyor"));
        assertArrayEquals(new String[]{"Marangozluk","Kapı kolu gevşek"},
            Tickets.parseCreate("arıza ekle marangoz: Kapı kolu gevşek"));
    }
    @Test public void eksikKaydiReddeder(){
        assertNull(Tickets.parseCreate("arıza ekle elektrik;"));
        assertNull(Tickets.parseCreate("arıza ekle belirsiz ıslak zemin"));
        assertNull(Tickets.parseCreate("arıza ekle elektrik --"));
    }
    @Test public void eskiKayitIleYeniKayitBirlikteOkunur()throws Exception{
        JSONArray data=new JSONArray();
        data.put(new JSONObject().put("category","tesisat").put("text","Gider tıkalı").put("date","2026-12-17 09:00").put("end","Açık"));
        data.put(Tickets.row("Elektrik","Şalter attı","B blok 2. kat","Acil","2026-12-17 09:15"));
        var rows=Tickets.rows(data);
        assertEquals(2,rows.get(0).id);
        assertTrue(rows.get(0).matches("#2"));
        assertFalse(rows.get(0).matches("#1"));
        assertTrue(rows.get(0).matches("SALTER"));
        assertTrue(rows.get(0).matches("b blok"));
        assertFalse(rows.get(0).matches("tesisat"));
        assertEquals("Normal",rows.get(1).priority);
        assertEquals("",rows.get(1).place);
    }
    @Test public void kapanisEskiKimligiVeAciklamayiKorur()throws Exception{
        JSONArray data=new JSONArray().put(Tickets.row("Diğer","Kapı arızalı","","Normal","2026-12-17 09:00"));
        assertFalse(Tickets.closeRow(data,2,"2026-12-17 10:00"));
        assertTrue(Tickets.closeRow(data,1,"2026-12-17 10:00"));
        assertFalse(Tickets.closeRow(data,1,"2026-12-17 11:00"));
        var r=Tickets.rows(data).get(0);
        assertEquals(1,r.id);assertEquals("Kapı arızalı",r.text);
        assertEquals("2026-12-17 10:00",r.end);assertFalse(r.open());
    }
    @Test(expected=IllegalArgumentException.class) public void bosKayitReddedilir()throws Exception{
        Tickets.row("Elektrik","  ","","Normal","2026-12-17 09:00");
    }
}
