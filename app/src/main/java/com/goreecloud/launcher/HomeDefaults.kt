package com.goreecloud.launcher

/** Fresh layouts use the device's available role handlers; never substitute unrelated apps. */
internal object HomeDefaults {
    const val ROWS = 6
    const val COLUMNS = 5
    val rowRange = 4..7
    val columnRange = 4..7
    val roles = listOf("Phone","Messages","Email","Browser","Camera")
    fun homeCount(rows:Int)=rows.coerceIn(rowRange)*2
    fun select(dockCandidates:List<String?>, available:List<String>, hidden:Set<String>, rows:Int):Pair<List<String>,List<String>> {
        val eligible=available.distinct().filterNot{it in hidden}
        val dock=dockCandidates.take(5).filterNotNull().filter{it in eligible}.distinct()
        return dock to eligible.filterNot{it in dock}.take(homeCount(rows))
    }
}
