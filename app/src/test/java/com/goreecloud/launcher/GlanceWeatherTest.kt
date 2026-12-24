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
    @Test fun freshAndLegacySettingsNeverAuthorizeNetwork(){
        assertTrue(GlanceWeather.enabled(emptyMap<String,Any>()))
        assertFalse(GlanceWeather.authorized(emptyMap<String,Any>(),true))
        val legacy=mapOf(GlanceWeather.ENABLED to true,GlanceWeather.ORIGIN to "https://example.invalid",GlanceWeather.LATITUDE to "10",GlanceWeather.LONGITUDE to "20")
        assertFalse(GlanceWeather.authorized(legacy,true))
        val consent=mapOf(GlanceWeather.CONSENT to true)
        assertFalse(GlanceWeather.authorized(consent,false))
        assertTrue(GlanceWeather.authorized(consent,true))
        assertFalse(GlanceWeather.authorized(consent+(GlanceWeather.ENABLED to false),true))
        for(key in GlanceWeather.keys)assertFalse(LayoutBackup.ownedKey(key))
    }
    @Test fun fixedOriginAndRoundedCoordinates(){
        val c=GlanceWeather.configuration(12.345,-45.678,true)!!
        assertEquals(12.3,c.lat,0.001);assertEquals(-45.7,c.lon,0.001)
        assertTrue(GlanceWeather.url(c).startsWith("https://api.open-meteo.com/v1/forecast?latitude=12.3&longitude=-45.7&"))
        assertTrue(runCatching{GlanceWeather.url(c.copy(origin="https://example.invalid"))}.isFailure)
        assertTrue(runCatching{GlanceWeather.url(c.copy(lat=12.345))}.isFailure)
        for(lat in listOf(Double.NaN,Double.POSITIVE_INFINITY,91.0,-91.0))assertNull(GlanceWeather.configuration(lat,2.0,false))
        assertNull(GlanceWeather.configuration(2.0,181.0,false))
    }
    @Test fun visibleSessionThrottlesCachesAndRevokesStaleResults(){
        val c=GlanceWeather.configuration(10.0,20.0,false)!!
        val other=GlanceWeather.configuration(11.0,20.0,false)!!
        val session=GlanceWeather.Session()
        val reading=GlanceWeather.Reading(20.0,0,true,100000)
        val ticket=session.begin(c,0L)!!
        assertNull(session.begin(c,100L))
        session.finish(ticket,reading,0L)
        assertEquals(reading,session.reading(c,100L))
        assertFalse(session.stale(c,100L))
        val retry=session.begin(c,GlanceWeather.REFRESH_MS)!!
        session.finish(retry,null,GlanceWeather.REFRESH_MS)
        assertEquals(reading,session.reading(c,GlanceWeather.REFRESH_MS))
        assertTrue(session.stale(c,GlanceWeather.REFRESH_MS))
        assertNull(session.reading(c,GlanceWeather.CACHE_MS))
        val newTicket=session.begin(other,GlanceWeather.CACHE_MS)!!
        session.finish(ticket,reading,GlanceWeather.CACHE_MS)
        assertNull(session.reading(other,GlanceWeather.CACHE_MS))
        session.finish(newTicket,reading,GlanceWeather.CACHE_MS)
        assertEquals(reading,session.reading(other,GlanceWeather.CACHE_MS))
        session.clear()
        session.finish(newTicket,reading,GlanceWeather.CACHE_MS)
        assertNull(session.reading(other,GlanceWeather.CACHE_MS))
    }
    @Test fun canceledOrFailedRequestRetriesWithoutHoldingFullInterval(){
        val c=GlanceWeather.configuration(10.0,20.0,false)!!
        val session=GlanceWeather.Session()
        val reading=GlanceWeather.Reading(20.0,0,true,100000)
        val canceled=session.begin(c,0L)!!
        session.finish(canceled,null,500L)
        assertNull(session.begin(c,GlanceWeather.RETRY_MS-1))
        assertEquals(1_000L,session.nextDelay(GlanceWeather.RETRY_MS-1))
        val retry=session.begin(c,GlanceWeather.RETRY_MS)!!
        // A superseded ticket can neither publish nor shorten the active interval.
        session.finish(canceled,null,GlanceWeather.RETRY_MS)
        assertNull(session.begin(c,GlanceWeather.RETRY_MS*2))
        session.finish(retry,reading,GlanceWeather.RETRY_MS)
        assertNull(session.begin(c,GlanceWeather.RETRY_MS+GlanceWeather.REFRESH_MS-1))
        assertEquals(GlanceWeather.REFRESH_MS,session.nextDelay(GlanceWeather.RETRY_MS))
        assertNotNull(session.begin(c,GlanceWeather.RETRY_MS+GlanceWeather.REFRESH_MS))
    }
    @Test fun unresolvedLocationUsesOnlyBoundedMatchingCache(){
        val c=GlanceWeather.configuration(10.0,20.0,false)!!
        val session=GlanceWeather.Session()
        assertNull(session.recent(false,0L))
        assertEquals(GlanceWeather.RETRY_MS,session.nextDelay(0L))
        val reading=GlanceWeather.Reading(20.0,0,true,100000)
        session.finish(session.begin(c,0L)!!,reading,0L)
        assertEquals(reading,session.recent(false,GlanceWeather.CACHE_MS-1))
        assertNull(session.recent(true,100L))
        assertNull(session.recent(false,GlanceWeather.CACHE_MS))
        session.clear()
        assertNull(session.recent(false,100L))
    }
    @Test fun approximateLocationAgeIsBounded(){
        val hour=3_600_000_000_000L
        assertTrue(WeatherLocation.usable(0,WeatherLocation.RECENT_NANOS));assertFalse(WeatherLocation.usable(hour,WeatherLocation.RECENT_NANOS))
        assertTrue(WeatherLocation.usable(11*hour,WeatherLocation.FALLBACK_NANOS));assertFalse(WeatherLocation.usable(13*hour,WeatherLocation.FALLBACK_NANOS))
        assertFalse(WeatherLocation.usable(-1,WeatherLocation.FALLBACK_NANOS))
    }
    @Test fun validAndInvalidProviderData(){
        val fixture="""{"current_units":{"temperature_2m":"°C"},"current":{"temperature_2m":20.5,"weather_code":2,"is_day":1,"time":100000}}"""
        val reading=GlanceWeather.parse(fixture,100100)!!
        assertEquals("Partly cloudy",reading.description());assertEquals("69°F",reading.temperature(true))
        for(raw in listOf(fixture.replace("20.5","\"20.5\""),fixture.replace("20.5","200"),fixture.replace("\"weather_code\":2","\"weather_code\":100"),fixture.replace("\"is_day\":1","\"is_day\":2"),fixture.replace("100000","1"),fixture.replace("°C","°F"),"{}","not json"))assertNull(GlanceWeather.parse(raw,100100))
    }
    @Test fun todaysDetailsAreOptionalAndNeverHideTheTemperature(){
        val base=""""current_units":{"temperature_2m":"°C"},"current":{"temperature_2m":20.5,"weather_code":2,"is_day":1,"time":100000}"""
        fun daily(high:String,low:String,rain:String)="""{$base,"daily":{"temperature_2m_max":[$high],"temperature_2m_min":[$low],"precipitation_probability_max":[$rain],"sunrise":[90000],"sunset":[130000]}}"""
        val reading=GlanceWeather.parse(daily("25.0","10.0","40"),100100)!!
        assertEquals("H 77°  L 50°",reading.range(true));assertEquals("H 25°  L 10°",reading.range(false));assertEquals(40,reading.today.rain);assertEquals(130000L,reading.today.sunset)
        for(raw in listOf("{$base}",daily("null","10.0","\"x\""),daily("5.0","10.0","400"))){val partial=GlanceWeather.parse(raw,100100)!!;assertEquals("69°F",partial.temperature(true));assertNull(partial.range(true));assertNull(partial.today.rain)}
    }
    @Test fun glanceShowsTheMostUsefulFactsFirst(){
        val now=1_000_000_000L;val hour=3_600_000L;val time={at:Long->"T${(at-now)/hour}"}
        val today=GlanceWeather.Today(rain=40,sunrise=(now-hour)/1000,sunset=(now+5*hour)/1000)
        assertEquals(listOf("alarm" to "T3","drop" to "Rain 40%","sun" to "Sunset T5","battery" to "80%"),GlanceExtras.facts(80,false,now+3*hour,now,today,time).map{it.kind to it.text})
        assertEquals("battery",GlanceExtras.facts(9,false,now+3*hour,now,today,time).first().kind);assertEquals(listOf("9% charging"),GlanceExtras.facts(9,true,null,now,null,time).map{it.text})
        assertTrue(GlanceExtras.facts(-1,false,now+30*hour,now,GlanceWeather.Today(rain=5),time).isEmpty())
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
        val config=GlanceWeather.configuration(1.0,2.0,false)!!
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
        val config=GlanceWeather.configuration(1.0,2.0,false)!!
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
