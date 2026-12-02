package com.vava.widgetpremium

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WeatherExtraFieldsTest {
    @Test
    fun parsesWindPressureUvAndHourlyWind() {
        val json = """{"current":{"temperature_2m":28.6,"relative_humidity_2m":68,"weather_code":2,
            "wind_speed_10m":6.4,"surface_pressure":1012.3,"uv_index":5.1},
            "hourly":{"time":["2026-11-29T10:00","2026-11-29T11:00"],"temperature_2m":[28.0,29.0],
            "weather_code":[2,1],"wind_speed_10m":[6.0,null],"precipitation_probability":[68,null]}}"""
        val w = WeatherParsers.parseWeather(json)!!
        assertEquals(6.4, w.windKmh!!, 1e-9)
        assertEquals(1012.3, w.pressureHpa!!, 1e-9)
        assertEquals(5.1, w.uvIndex!!, 1e-9)
        assertEquals(6.0, w.hourly[0].windKmh!!, 1e-9)
        assertEquals(68, w.hourly[0].rainPercent)
        assertNull(w.hourly[1].rainPercent)
        assertNull(w.hourly[1].windKmh)
    }

    @Test
    fun oldCachedDataStillParsesWithNullExtras() {
        val w = WeatherParsers.parseWeather("""{"current":{"temperature_2m":20.0,"weather_code":0}}""")
        assertNotNull(w)
        assertNull(w!!.windKmh)
        assertNull(w.pressureHpa)
        assertNull(w.uvIndex)
    }
}
