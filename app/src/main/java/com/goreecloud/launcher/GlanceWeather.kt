package com.goreecloud.launcher

import java.net.Proxy
import java.net.URI
import javax.net.ssl.HttpsURLConnection
import java.io.ByteArrayOutputStream
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.SynchronousQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import org.json.JSONObject
import kotlin.math.round
import kotlin.math.roundToInt

/** Fixed non-commercial Open-Meteo provider; explicit consent and coarse permission required. */
internal object GlanceWeather {
    const val ENABLED="glance_weather_enabled"
    const val ORIGIN="glance_weather_origin"
    const val LATITUDE="glance_weather_latitude"
    const val LONGITUDE="glance_weather_longitude"
    // Builds before 70 stored Celsius without asking, so the earlier value is not read.
    const val FAHRENHEIT="glance_weather_unit_fahrenheit"
    private const val OLD_UNIT="glance_weather_fahrenheit"
    const val CONSENT="glance_weather_open_meteo_consent"
    const val PROVIDER="https://api.open-meteo.com"
    val keys=setOf(ENABLED,ORIGIN,LATITUDE,LONGITUDE,FAHRENHEIT,OLD_UNIT,CONSENT)
    const val CACHE_MS=3_600_000L
    const val REFRESH_MS=900_000L
    /** Minimum spacing after a canceled or failed request; successful requests keep REFRESH_MS. */
    const val RETRY_MS=60_000L
    private const val MAX_BYTES=32768
    data class Config(val origin:String,val lat:Double,val lon:Double,val fahrenheit:Boolean)
    /** Today's extremes, highest rain chance and sun times. Each is optional and never guessed. */
    data class Today(val high:Double?=null,val low:Double?=null,val rain:Int?=null,val sunrise:Long?=null,val sunset:Long?=null)
    fun degrees(celsius:Double,fahrenheit:Boolean)=((if(fahrenheit)celsius*9/5+32 else celsius).roundToInt()).toString()+"°"
    data class Reading(val celsius:Double,val code:Int,val day:Boolean,val observed:Long,val today:Today=Today()){
        fun temperature(fahrenheit:Boolean)=degrees(celsius,fahrenheit)+if(fahrenheit)"F" else "C"
        fun range(fahrenheit:Boolean)=if(today.high==null||today.low==null)null else "H ${degrees(today.high,fahrenheit)}  L ${degrees(today.low,fahrenheit)}"
        fun description()=condition(code,day)
    }
    /** Main-thread-only memory cache: a request reserves its interval before I/O.
     * No stale result may cross a configuration change or an explicit revocation. */
    class Session{
        private var config:Config?=null
        private var started:Long?=null
        private var generation=0L
        private var last:Reading?=null
        private var lastSuccess:Long?=null
        private var interval=REFRESH_MS
        fun clear(){config=null;started=null;last=null;lastSuccess=null;interval=REFRESH_MS;generation++}
        fun begin(next:Config,now:Long):Long?{
            if(config!=next){clear();config=next}
            val previous=started
            if(previous!=null&&now>=previous&&now-previous<interval)return null
            started=now;interval=REFRESH_MS;generation++
            return generation
        }
        /** A null result (failure or cancellation) keeps the cache and permits a bounded early retry. */
        fun finish(ticket:Long,result:Reading?,now:Long){
            if(ticket!=generation)return
            if(result!=null){last=result;lastSuccess=now;interval=REFRESH_MS}else interval=RETRY_MS
        }
        /** Time until begin() can admit another request for the current configuration. */
        fun nextDelay(now:Long):Long{
            val previous=started?:return RETRY_MS
            return (interval-(now-previous)).coerceIn(1_000L,REFRESH_MS)
        }
        /** Last reading while the current location is still unresolved; same cache bound, never a guess. */
        fun recent(fahrenheit:Boolean,now:Long):Reading?=config?.takeIf{it.fahrenheit==fahrenheit}?.let{reading(it,now)}
        fun reading(next:Config,now:Long):Reading?{
            val previous=lastSuccess?:return null
            return last.takeIf{config==next&&now>=previous&&now-previous<CACHE_MS}
        }
        fun stale(next:Config,now:Long)=reading(next,now)!=null&&now-(lastSuccess?:now)>=REFRESH_MS
    }
    fun enabled(p:Map<String,*>)=(p[ENABLED] as? Boolean)?:true
    fun authorized(p:Map<String,*>,permission:Boolean)=enabled(p)&&p[CONSENT]==true&&permission
    fun fahrenheit(p:Map<String,*>)=p[FAHRENHEIT] as? Boolean?:true
    fun configuration(lat:Double,lon:Double,fahrenheit:Boolean):Config?{
        if(!lat.isFinite()||!lon.isFinite()||lat !in -90.0..90.0||lon !in -180.0..180.0)return null
        // Quantize before constructing a request; never persist the input coordinates.
        return Config(PROVIDER,round(lat*10)/10,round(lon*10)/10,fahrenheit)
    }
    fun url(config:Config):String{
        require(configuration(config.lat,config.lon,config.fahrenheit)==config)
        return PROVIDER+"/v1/forecast?latitude="+config.lat+"&longitude="+config.lon+
            "&current=temperature_2m,weather_code,is_day&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max,sunrise,sunset&temperature_unit=celsius&timeformat=unixtime&timezone=auto&forecast_days=1"
    }
    fun condition(code:Int,day:Boolean)=when(code){
        0->if(day)"Clear" else "Clear night"
        1,2->"Partly cloudy"
        3->"Overcast"
        45,48->"Fog"
        51,53,55,56,57->"Drizzle"
        61,63,65,66,67,80,81,82->"Rain"
        71,73,75,77,85,86->"Snow"
        95,96,99->"Thunderstorms"
        else->null
    }
    /** A missing or implausible detail is left out; it never hides the current weather. */
    private fun today(root:JSONObject,now:Long):Today{
        fun value(key:String,range:ClosedFloatingPointRange<Double>)=runCatching{(root.getJSONObject("daily").getJSONArray(key).get(0) as Number).toDouble().takeIf{it.isFinite()&&it in range}}.getOrNull()
        val high=value("temperature_2m_max",-100.0..70.0);val low=value("temperature_2m_min",-100.0..70.0)
        val near=(now-172_800).toDouble()..(now+172_800).toDouble()
        return Today(high.takeIf{low!=null&&high!=null&&high>=low},low.takeIf{high!=null&&low!=null&&high>=low},value("precipitation_probability_max",0.0..100.0)?.roundToInt(),
            value("sunrise",near)?.toLong(),value("sunset",near)?.toLong())
    }
    fun parse(raw:String,nowSeconds:Long):Reading?=runCatching{
        require(raw.length<=MAX_BYTES&&nowSeconds>0)
        val root=JSONObject(raw)
        require(!root.optBoolean("error",false))
        require(root.getJSONObject("current_units").getString("temperature_2m")=="°C")
        val current=root.getJSONObject("current")
        fun number(key:String)=(current.get(key) as Number).toDouble().also{require(it.isFinite())}
        val temp=number("temperature_2m");require(temp in -100.0..70.0)
        val code=number("weather_code");val day=number("is_day")
        require(code==code.toInt().toDouble()&&day in listOf(0.0,1.0)&&condition(code.toInt(),day==1.0)!=null)
        val observed=number("time")
        require(observed==observed.toLong().toDouble()&&observed in (nowSeconds-10800).toDouble()..(nowSeconds+3600).toDouble())
        Reading(temp,code.toInt(),day==1.0,observed.toLong(),today(root,nowSeconds))
    }.getOrNull()
    /**
     * One active request, no queued requests. Cancellation releases the caller promptly
     * and asks a separate bounded worker to disconnect the transport off the UI thread.
     * Platform DNS/TLS/stream interruption is best effort; data already sent cannot be recalled.
     */
    internal class Transport {
        private fun worker(name:String)=ThreadPoolExecutor(0,1,15,TimeUnit.SECONDS,SynchronousQueue<Runnable>(),
            { task->Thread(task,name).apply{isDaemon=true} })
        private val requests=worker("launcher-weather")
        private val aborts=worker("launcher-weather-abort")

        suspend fun fetch(config:Config,open:(String)->HttpsURLConnection):Reading?=withTimeoutOrNull(20_000L){
            suspendCancellableCoroutine<Reading?>{continuation->
                val active=AtomicReference<HttpsURLConnection?>()
                continuation.invokeOnCancellation{
                    active.get()?.let{connection->
                        try{aborts.execute{runCatching{connection.disconnect()}}}
                        catch(_:RejectedExecutionException){/* bounded worker; request finally still disconnects */}
                    }
                }
                try{
                    requests.execute{
                        val checkActive={
                            if(!continuation.isActive)throw CancellationException("Weather request canceled")
                        }
                        val result=try{
                            checkActive()
                            val connection=open(url(config))
                            active.set(connection)
                            try{
                                checkActive()
                                read(connection,checkActive)
                            }finally{
                                try{connection.disconnect()}finally{active.set(null)}
                            }
                        }catch(_:Exception){null}
                        if(continuation.isActive)continuation.resume(result)
                    }
                }catch(_:RejectedExecutionException){
                    if(continuation.isActive)continuation.resume(null)
                }
            }
        }
    }

    private val transport=Transport()

    /** Called only in a resumed, visible Home scope with explicit saved configuration. */
    suspend fun fetch(config:Config):Reading?=transport.fetch(config){
        URI(it).toURL().openConnection(Proxy.NO_PROXY) as HttpsURLConnection
    }

    private fun read(connection:HttpsURLConnection,checkActive:()->Unit):Reading?{
        connection.requestMethod="GET";connection.instanceFollowRedirects=false
        connection.connectTimeout=5000;connection.readTimeout=5000;connection.useCaches=false
        connection.setRequestProperty("Accept","application/json")
        connection.setRequestProperty("Accept-Encoding","identity")
        checkActive()
        if(connection.responseCode!=200)return null
        checkActive()
        if(connection.contentLengthLong>MAX_BYTES)return null
        val deadline=System.nanoTime()+15_000_000_000L
        val raw=connection.inputStream.use{input->
            val output=ByteArrayOutputStream();val buffer=ByteArray(4096)
            while(true){
                checkActive()
                if(System.nanoTime()>deadline)return null
                val n=input.read(buffer)
                checkActive()
                if(n<0)break
                if(output.size()+n>MAX_BYTES)return null
                output.write(buffer,0,n)
            }
            output.toString("UTF-8")
        }
        checkActive()
        return parse(raw,System.currentTimeMillis()/1000)
    }
}
