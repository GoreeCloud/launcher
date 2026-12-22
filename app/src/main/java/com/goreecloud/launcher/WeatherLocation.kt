package com.goreecloud.launcher

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** Foreground-only coarse platform location. No Google Play dependency, IP lookup or saved coordinates. */
internal object WeatherLocation {
    fun granted(context:Context)=ContextCompat.checkSelfPermission(context,Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED
    /** Weather changes slowly across 0.1 degrees, so an older coarse fix is better than none. */
    internal const val RECENT_NANOS=1_800_000_000_000L
    internal const val FALLBACK_NANOS=43_200_000_000_000L
    sealed interface Result{
        data class Found(val config:GlanceWeather.Config):Result
        data object Off:Result
        data object Unknown:Result
    }
    internal fun usable(ageNanos:Long,limit:Long)=ageNanos in 0..limit
    private fun age(location:Location)=SystemClock.elapsedRealtimeNanos()-location.elapsedRealtimeNanos
    @Suppress("MissingPermission")
    private fun lastKnown(manager:LocationManager,limit:Long)=runCatching{manager.allProviders}.getOrDefault(emptyList())
        .mapNotNull{runCatching{manager.getLastKnownLocation(it)}.getOrNull()}.filter{usable(age(it),limit)}.minByOrNull(::age)
    @Suppress("MissingPermission")
    suspend fun resolve(context:Context,fahrenheit:Boolean):Result{
        if(!granted(context))return Result.Unknown
        val manager=context.getSystemService(LocationManager::class.java)?:return Result.Unknown
        if(!LocationManagerCompat.isLocationEnabled(manager))return Result.Off
        fun found(location:Location?)=location?.let{GlanceWeather.configuration(it.latitude,it.longitude,fahrenheit)}?.let{Result.Found(it)}
        found(lastKnown(manager,RECENT_NANOS))?.let{return it}
        val providers=listOf("network","fused").filter{runCatching{manager.isProviderEnabled(it)}.getOrDefault(false)}
        for(provider in providers){
            if(!granted(context))return Result.Unknown
            val location=withTimeoutOrNull(20_000L){
                suspendCancellableCoroutine<Location?>{continuation->
                    val signal=CancellationSignal()
                    continuation.invokeOnCancellation{signal.cancel()}
                    try{
                        LocationManagerCompat.getCurrentLocation(manager,provider,signal,ContextCompat.getMainExecutor(context)){value->
                            if(continuation.isActive)continuation.resume(value)
                        }
                    }catch(_:Exception){if(continuation.isActive)continuation.resume(null)}
                }
            }
            if(!granted(context))return Result.Unknown
            found(location)?.let{return it}
        }
        return found(lastKnown(manager,FALLBACK_NANOS))?:Result.Unknown
    }
}
