package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.net.URL
import java.security.cert.Certificate
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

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
    private class FixtureConnection(private val waitForAbort:Boolean):HttpsURLConnection(URL("https://example.invalid")){
        val entered=CountDownLatch(1)
        val disconnected=CountDownLatch(1)
        val reads=AtomicInteger()
        override fun connect()=Unit
        override fun disconnect(){disconnected.countDown()}
        override fun usingProxy()=false
        override fun getCipherSuite()="fixture"
        override fun getLocalCertificates():Array<Certificate>?=null
        override fun getServerCertificates():Array<Certificate> = emptyArray()
        override fun getResponseCode():Int{
            entered.countDown()
            if(waitForAbort){
                check(disconnected.await(5,TimeUnit.SECONDS))
                return 200
            }
            return 200
        }
        override fun getInputStream():ByteArrayInputStream{
            reads.incrementAndGet()
            val now=System.currentTimeMillis()/1000
            return ByteArrayInputStream(("{\"current_units\":{\"temperature_2m\":\"°C\"},"+
                "\"current\":{\"temperature_2m\":20.0,\"weather_code\":0,\"is_day\":1,\"time\":$now}}").toByteArray(Charsets.UTF_8))
        }
    }
    @Test fun transportAcceptsSyntheticResponseAndDisconnects()=runBlocking{
        val config=GlanceWeather.configuration("https://example.invalid","1","2",false)!!
        val connection=FixtureConnection(false)
        val result=GlanceWeather.Transport().fetch(config){connection}
        assertNotNull(result)
        assertEquals("20°C",result!!.temperature(false))
        assertFalse(connection.instanceFollowRedirects)
        assertEquals(5000,connection.connectTimeout)
        assertEquals(5000,connection.readTimeout)
        assertEquals(1,connection.reads.get())
        assertEquals(0L,connection.disconnected.count)
    }
    @Test fun cancellationDisconnectsAndConcurrentRequestIsNotQueued()=runBlocking{
        val config=GlanceWeather.configuration("https://example.invalid","1","2",false)!!
        val connection=FixtureConnection(true)
        val transport=GlanceWeather.Transport()
        val returned=AtomicInteger()
        val opens=AtomicInteger()
        val job=launch{
            transport.fetch(config){opens.incrementAndGet();connection}
            returned.incrementAndGet()
        }
        try{
            assertTrue(withContext(Dispatchers.IO){connection.entered.await(5,TimeUnit.SECONDS)})
            assertNull(withTimeout(1000L){transport.fetch(config){opens.incrementAndGet();FixtureConnection(false)}})
            assertEquals(1,opens.get())
            withTimeout(2000L){job.cancelAndJoin()}
            assertTrue(withContext(Dispatchers.IO){connection.disconnected.await(2,TimeUnit.SECONDS)})
            assertEquals(0,returned.get())
            assertEquals(0,connection.reads.get())
        }finally{job.cancelAndJoin()}
    }
}
