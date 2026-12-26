package com.jarvis.ultra;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;
import java.time.Instant;

public class WorldClockTest {
    private JSONObject request(String origin,String target,int minutes)throws Exception {
        return new JSONObject().put("kind","world").put("minutes",minutes).put("shift",0)
            .put("zones",new JSONArray()
                 .put(new JSONObject().put("city","İlk").put("zone",origin))
                 .put(new JSONObject().put("city","Son").put("zone",target)));
    }
    @Test public void clockUsesSourceDayAndDaylightSavings()throws Exception {
        JSONObject q=request("Europe/Istanbul","Europe/London",870);
        assertTrue(WorldClock.resolve(q,Instant.parse("2026-12-25T22:30:00Z")).contains("Son · 11:30 · 26.12.2026 · UTC+00:00 · −03:00"));
        assertTrue(WorldClock.resolve(q,Instant.parse("2026-07-04T19:30:00Z")).contains("Son · 12:30 · 04.07.2026 · UTC+01:00 · −02:00"));
    }
    @Test public void noGuessOnGapOrOverlap()throws Exception {
        JSONObject q=request("America/New_York","Europe/Istanbul",135);
        assertTrue(WorldClock.resolve(q,Instant.parse("2026-03-08T12:00:00Z")).contains("bu saat yok"));
        q.put("minutes",105);
        assertTrue(WorldClock.resolve(q,Instant.parse("2026-11-01T12:00:00Z")).contains("iki kez"));
    }
    @Test public void minuteOffsetsAndFallback()throws Exception {
        JSONObject q=request("UTC","Asia/Kathmandu",-1);
        WorldClock.fill(q,Instant.parse("2026-12-25T22:30:00Z"));
        assertEquals("reply",q.getString("kind"));
        assertTrue(q.getString("answer").contains("Son · 04:15 · 26.12.2026 · UTC+05:45 · +05:45"));
        assertTrue(WorldClock.resolve(request("Asia/Unknown","UTC",100),Instant.EPOCH).contains("bulunamadı"));
    }
}
