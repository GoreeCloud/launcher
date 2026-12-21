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
    private fun fresh(location:Location?):Boolean{
        val age=location?.let{SystemClock.elapsedRealtimeNanos()-it.elapsedRealtimeNanos}?:return false
        return age in 0..900_000_000_000L
    }
    @Suppress("MissingPermission")
    suspend fun resolve(context:Context,fahrenheit:Boolean):GlanceWeather.Config?{
        if(!granted(context))return null
        val manager=context.getSystemService(LocationManager::class.java)?:return null
        val providers=listOf("network","fused").filter{runCatching{manager.isProviderEnabled(it)}.getOrDefault(false)}
        for(provider in providers){
            if(!granted(context))return null
            val cached=runCatching{manager.getLastKnownLocation(provider)}.getOrNull()
            val location=if(fresh(cached))cached else withTimeoutOrNull(8_000L){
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
            if(!granted(context))return null
            if(location!=null&&fresh(location)){
                GlanceWeather.configuration(location.latitude,location.longitude,fahrenheit)?.let{return it}
            }
        }
        return null
    }
}
