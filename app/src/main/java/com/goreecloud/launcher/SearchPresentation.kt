package com.goreecloud.launcher

/** UI preferences only; queries and results never enter the preference store. */
internal object SearchPresentation {
    const val DEFAULT_SWIPE_DOWN="search"
    const val PULL_DOWN="pulldown"
    const val PULL_DURATION_MS=260
    // Old versions wrote "none" even for recommended defaults; migrate only once.
    fun migratedSwipeDown(value:String?,alreadyMigrated:Boolean):String? =
        if(!alreadyMigrated&&(value==null||value=="none"))DEFAULT_SWIPE_DOWN else null
    fun pullProgress(distance:Float,fullDistance:Float):Float =
        if(distance.isFinite()&&fullDistance.isFinite()&&fullDistance>0f)(distance/fullDistance).coerceIn(0f,1f) else 0f
    val modes=linkedMapOf(PULL_DOWN to "Pull-down","windowed" to "Windowed","immersive" to "Immersive")
    // Retained only to decode old layout backup files. No home-bar activation.
    val positions=linkedMapOf("off" to "Hidden","top" to "Top of home","bottom" to "Above dock")
    fun mode(value:String?)=value?.takeIf{it in modes}?:PULL_DOWN
    fun position(value:String?)=value?.takeIf{it in positions}?:"off"
}
