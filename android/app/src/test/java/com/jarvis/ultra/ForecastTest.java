package com.jarvis.ultra;
import org.junit.Test;
import static org.junit.Assert.*;
import org.json.JSONObject;
public class ForecastTest {
    @Test public void tomorrow()throws Exception{
        JSONObject sample=new JSONObject("{current:{time:'12:30',temperature_2m:22,wind_speed_10m:8},daily:{temperature_2m_min:[6,9],temperature_2m_max:[21,25],precipitation_probability_max:[10,40]}}");
        String text=Forecast.format("Ankara",sample);
        assertTrue(text.contains("9.0–25.0"));
        assertTrue(text.contains("%40"));
        assertTrue(text.contains("Open-Meteo"));
    }
}
