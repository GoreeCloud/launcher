package com.goreecloud.launcher

/** Monotonic time; explicit package/customization changes still request refresh directly. */
internal object AppRefreshPolicy {
    const val MAX_AGE_MS=60_000L
    fun shouldRefresh(inFlight:Boolean,hasCatalog:Boolean,failed:Boolean,ageMs:Long)=
        !inFlight&&(!hasCatalog||failed||ageMs<0||ageMs>=MAX_AGE_MS)
    fun pendingCatalog(loading:Boolean,failed:Boolean)=loading||failed
}
