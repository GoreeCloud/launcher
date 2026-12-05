package com.goreecloud.launcher

/** Fresh layouts use the device's available role handlers; never substitute unrelated apps. */
internal object HomeDefaults {
    const val ROWS = 6
    const val COLUMNS = 5
    const val PAGES = 2
    val rowRange = 4..7
    val columnRange = 4..7
    val roles = listOf("Phone","Messages","Email","Browser","Camera","Maps")
    /** The recommendation is two complete app rows, not a capacity limit. */
    fun homeCount(columns:Int)=columns.coerceIn(columnRange)*2
    /** Old seeded installations without a page_count had one page. */
    fun pageCount(prefs:Map<String,*>):Int {
        val fallback=if(prefs["seeded"]==true||prefs.containsKey("home")||prefs.containsKey("dock"))1 else PAGES
        return ((prefs["page_count"] as? Int)?:fallback).coerceIn(1,Workspace.MAX_PAGES)
    }
    fun seedPages(prefs:Map<String,*>,shortcuts:List<String>):Map<String,Any>{
        val count=pageCount(prefs)
        return buildMap {
            put("page_count",count)
            put("home",shortcuts.joinToString("\n"))
            if(count>=2&&!prefs.containsKey(Workspace.pageKey(1)))put(Workspace.pageKey(1),"")
        }
    }
    fun select(dockCandidates:List<String?>, available:List<String>, hidden:Set<String>, columns:Int,dockSlots:Int=DockLayout.DEFAULT_SLOTS):Pair<List<String>,List<String>> {
        val eligible=available.distinct().filterNot{it in hidden}
        val dock=dockCandidates.take(DockLayout.slots(dockSlots)).filterNotNull().filter{it in eligible}.distinct()
        return dock to eligible.filterNot{it in dock}.take(homeCount(columns))
    }
}
