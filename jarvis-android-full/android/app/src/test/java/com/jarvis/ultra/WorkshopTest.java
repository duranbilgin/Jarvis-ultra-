package com.jarvis.ultra;
import org.junit.Test;
import static org.junit.Assert.*;
import org.json.*;
public class WorkshopTest {
    @Test public void costAndTasks()throws Exception{
        JSONObject data=new JSONObject().put("items",new JSONObject()).put("jobs",new JSONArray());
        String stock="stok gir lamba;3;7,15";
        assertTrue(Workshop.update(data,stock,stock).contains("21.45"));
        String job="görev ata Ayşe;Filtre;2020-01-01";
        assertEquals("Görev #1",Workshop.update(data,job,job));
        assertTrue(Workshop.update(data,"","günlük plan").contains("Ayşe"));
        Workshop.update(data,"","görev tamamla 1");
        assertEquals("Görev yok.",Workshop.update(data,"","günlük plan"));
    }
}
