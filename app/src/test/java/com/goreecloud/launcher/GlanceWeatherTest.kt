package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class GlanceWeatherTest {
    @Test fun defaultShownWithoutNetworkConfiguration(){
        assertTrue(GlanceWeather.enabled(emptyMap<String,Any>()))
        assertNull(GlanceWeather.from(emptyMap<String,Any>()))
        assertNull(GlanceWeather.configuration("","","",false))
        assertNull(GlanceWeather.configuration("https://example.invalid","","",false))
        assertNull(GlanceWeather.configuration("https://example.invalid","10","",false))
        assertNull(GlanceWeather.from(mapOf(GlanceWeather.ENABLED to false,GlanceWeather.ORIGIN to "https://example.invalid",GlanceWeather.LATITUDE to "10",GlanceWeather.LONGITUDE to "20")))
        val saved=mapOf(GlanceWeather.ORIGIN to "https://example.invalid",GlanceWeather.LATITUDE to "10",GlanceWeather.LONGITUDE to "20")
        assertNull(GlanceWeather.from(saved))
        assertNotNull(GlanceWeather.from(saved+(GlanceWeather.ENABLED to true)))
        for(key in GlanceWeather.keys)assertFalse(LayoutBackup.ownedKey(key))
    }
    @Test fun explicitOriginAndRoundedCoordinates(){
        val c=GlanceWeather.configuration("https://example.invalid","12.345","-45.678",true)!!
        assertEquals(12.3,c.lat,0.001);assertEquals(-45.7,c.lon,0.001)
        assertTrue(GlanceWeather.url(c).startsWith("https://example.invalid/v1/forecast?latitude=12.3&longitude=-45.7&"))
        for(origin in listOf("http://example.invalid","https://user@example.invalid","https://example.invalid/a","https://example.invalid?x=1"))assertNull(GlanceWeather.configuration(origin,"1","2",false))
        for(lat in listOf("NaN","Infinity","91","-91",""))assertNull(GlanceWeather.configuration("https://example.invalid",lat,"2",false))
        assertNull(GlanceWeather.configuration("https://example.invalid","2","181",false))
    }
    @Test fun visibleSessionThrottlesAndRevokesStaleResults(){
        val c=GlanceWeather.configuration("https://example.invalid","10","20",false)!!
        val other=GlanceWeather.configuration("https://other.invalid","10","20",false)!!
        val session=GlanceWeather.Session()
        val reading=GlanceWeather.Reading(20.0,0,true,100000)
        val ticket=session.begin(c,0L)!!
        assertNull(session.begin(c,100L))
        session.finish(ticket,reading)
        assertEquals(reading,session.reading(c,100L))
        assertNull(session.reading(c,GlanceWeather.REFRESH_MS))
        val newTicket=session.begin(other,200L)!!
        session.finish(ticket,reading)
        assertNull(session.reading(other,201L))
        session.finish(newTicket,reading)
        assertEquals(reading,session.reading(other,201L))
        session.clear()
        session.finish(newTicket,reading)
        assertNull(session.reading(other,202L))
    }
    @Test fun validAndInvalidProviderData(){
        val fixture="""{"current_units":{"temperature_2m":"°C"},"current":{"temperature_2m":20.5,"weather_code":2,"is_day":1,"time":100000}}"""
        val reading=GlanceWeather.parse(fixture,100100)!!
        assertEquals("Partly cloudy",reading.description());assertEquals("69°F",reading.temperature(true))
        for(raw in listOf(fixture.replace("20.5","\"20.5\""),fixture.replace("20.5","200"),fixture.replace("\"weather_code\":2","\"weather_code\":100"),fixture.replace("\"is_day\":1","\"is_day\":2"),fixture.replace("100000","1"),fixture.replace("°C","°F"),"{}","not json"))assertNull(GlanceWeather.parse(raw,100100))
    }
}
