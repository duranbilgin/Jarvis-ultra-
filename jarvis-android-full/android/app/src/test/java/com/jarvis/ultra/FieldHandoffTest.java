package com.jarvis.ultra;
import org.json.JSONArray;
import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class FieldHandoffTest {
    private static final String DAY="2026-12-20", OPEN=DAY+" 08:00", CHECKED=DAY+" 12:02";
    private JSONArray rows() throws Exception {
        return new JSONArray()
            .put(Tickets.row("Elektrik","Koridor lambası","Test Koridoru","Acil",OPEN))
            .put(Tickets.row("İklimlendirme","Fan bakımı","Test Binası","Normal",OPEN))
            .put(Tickets.row("Tesisat","Test vanası","","Normal",OPEN));
    }
    @Test public void waitsStayDistinctAndSearchable() throws Exception {
        JSONArray a=rows();
        assertTrue(Tickets.updateFieldRow(a,1,Tickets.MATERIAL,"Elektrik","Lamba iste"));
        assertTrue(Tickets.updateFieldRow(a,2,Tickets.SERVICE,"İklimlendirme","Servis tarihini sor"));
        List<Tickets.Row> list=Tickets.handoff(Tickets.rows(a),DAY);
        assertEquals(1,list.get(0).id);
        assertEquals(Tickets.MATERIAL,list.get(0).stage);
        assertEquals("Elektrik",list.get(0).role);
        assertEquals("Lamba iste",list.get(0).next);
        assertTrue(list.get(0).matches("lamba iste"));
        assertTrue(list.stream().anyMatch(r->r.id==2&&Tickets.SERVICE.equals(r.stage)));
    }
    @Test public void workDoneStaysOpenUntilVerify() throws Exception {
        JSONArray a=rows();
        assertFalse(Tickets.verifyFieldRow(a,2,CHECKED));
        assertTrue(Tickets.updateFieldRow(a,2,Tickets.REVIEW,"Servis","Fanı kontrol et"));
        assertTrue(Tickets.rows(a).get(1).open());
        assertTrue(Tickets.verifyFieldRow(a,2,CHECKED));
        assertFalse(Tickets.verifyFieldRow(a,2,CHECKED));
        List<Tickets.Row> list=Tickets.handoff(Tickets.rows(a),DAY);
        assertEquals(2,list.get(2).id);
        assertEquals(Tickets.VERIFIED,list.get(2).stage);
        assertFalse(list.get(2).open());
        assertEquals(2,Tickets.handoff(Tickets.rows(a),"2026-12-21").size());
    }
    @Test public void oldClosureIsNotAutomaticallyVerifiedAndPreviewDoesNotWrite() throws Exception {
        JSONArray a=rows();
        assertTrue(Tickets.closeRow(a,3,CHECKED));
        String before=a.toString();
        Tickets.Row legacy=Tickets.handoff(Tickets.rows(a),DAY).get(2);
        assertEquals(Tickets.CLOSED,legacy.stage);
        assertEquals("",legacy.role);
        assertEquals("",legacy.next);
        assertFalse(Tickets.updateFieldRow(a,3,Tickets.ACTIVE,"",""));
        assertEquals(before,a.toString());
    }
    @Test(expected=IllegalArgumentException.class)
    public void arbitraryStageRejected() throws Exception {
        Tickets.updateFieldRow(rows(),1,"geçersiz","","");
    }
}
