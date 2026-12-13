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

/** Device-local, opt-in network configuration. No default endpoint, geolocation or provider fallback. */
internal object GlanceWeather {
    const val ENABLED="glance_weather_enabled"
    const val ORIGIN="glance_weather_origin"
    const val LATITUDE="glance_weather_latitude"
    const val LONGITUDE="glance_weather_longitude"
    const val FAHRENHEIT="glance_weather_fahrenheit"
    val keys=setOf(ENABLED,ORIGIN,LATITUDE,LONGITUDE,FAHRENHEIT)
    const val REFRESH_MS=900_000L
    private const val MAX_BYTES=32768
    data class Config(val origin:String,val lat:Double,val lon:Double,val fahrenheit:Boolean)
    data class Reading(val celsius:Double,val code:Int,val day:Boolean,val observed:Long){
        fun temperature(fahrenheit:Boolean)=((if(fahrenheit)celsius*9/5+32 else celsius).roundToInt()).toString()+if(fahrenheit)"°F" else "°C"
        fun description()=condition(code,day)
    }
    /** Main-thread-only memory cache: a request reserves its interval before I/O.
     * No stale result may cross a configuration change or an explicit revocation. */
    class Session{
        private var config:Config?=null
        private var started:Long?=null
        private var generation=0L
        private var last:Reading?=null
        fun clear(){config=null;started=null;last=null;generation++}
        fun begin(next:Config,now:Long):Long?{
            if(config!=next){clear();config=next}
            val previous=started
            if(previous!=null&&now>=previous&&now-previous<REFRESH_MS)return null
            started=now;last=null;generation++
            return generation
        }
        fun finish(ticket:Long,result:Reading?){if(ticket==generation)last=result}
        fun reading(next:Config,now:Long):Reading?{
            val previous=started?:return null
            return last.takeIf{config==next&&now>=previous&&now-previous<REFRESH_MS}
        }
    }
    fun enabled(p:Map<String,*>)=(p[ENABLED] as? Boolean)?:true
    fun configuration(origin:String?,lat:String?,lon:String?,fahrenheit:Boolean):Config?{
        val server=WebSearchEngine.origin(origin)?:return null
        val y=lat?.trim()?.takeIf{it.length<=24}?.toDoubleOrNull()?.takeIf{it.isFinite()&&it in -90.0..90.0}?:return null
        val x=lon?.trim()?.takeIf{it.length<=24}?.toDoubleOrNull()?.takeIf{it.isFinite()&&it in -180.0..180.0}?:return null
        // Explicitly entered approximate coordinates, quantized to 0.1 degrees before storing/sending.
        return Config(server,round(y*10)/10,round(x*10)/10,fahrenheit)
    }
    fun from(p:Map<String,*>)=if(p[ENABLED]!=true)null else configuration(p[ORIGIN] as? String,p[LATITUDE] as? String,p[LONGITUDE] as? String,p[FAHRENHEIT] as? Boolean?:false)
    fun url(config:Config):String{
        require(configuration(config.origin,config.lat.toString(),config.lon.toString(),config.fahrenheit)==config)
        return config.origin+"/v1/forecast?latitude="+config.lat+"&longitude="+config.lon+
            "&current=temperature_2m,weather_code,is_day&temperature_unit=celsius&timeformat=unixtime&timezone=GMT&forecast_days=1"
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
        Reading(temp,code.toInt(),day==1.0,observed.toLong())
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
