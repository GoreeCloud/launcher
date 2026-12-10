package com.goreecloud.launcher

/** Monotonic time; explicit package/customization changes still request refresh directly. */
internal object AppRefreshPolicy {
    const val MAX_AGE_MS=60_000L
    fun shouldRefresh(inFlight:Boolean,hasCatalog:Boolean,failed:Boolean,ageMs:Long)=
        !inFlight&&(!hasCatalog||failed||ageMs<0||ageMs>=MAX_AGE_MS)
    // A normal return to Home is not a profile-change event. If callbacks or scope
    // verification are unavailable, invalidate rather than retain uncertain profile data.
    fun <T> invalidateRelatedOnResume(callbackRegistered:Boolean,previousScope:T?,currentScope:T?)=
        !callbackRegistered||previousScope==null||currentScope==null||previousScope!=currentScope

    // Never present the manual shortcut list as a temporary automatic recommendation.
    fun automaticHomeReady(hasPersonalCatalog:Boolean,hasInitialRelatedCatalog:Boolean)=
        hasPersonalCatalog&&hasInitialRelatedCatalog

    fun pendingCatalog(loading:Boolean,failed:Boolean)=loading||failed
}
