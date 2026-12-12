package com.goreecloud.launcher

/** Fresh layouts use the device's available role handlers; never substitute unrelated apps. */
internal object HomeDefaults {
    const val ROWS = 6
    const val COLUMNS = 5
    const val PAGES = 3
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
    fun freshWorkspace(prefs:Map<String,*>)=SetupOptions.fresh(prefs)&&!prefs.containsKey("page_count")
    fun primaryPage(prefs:Map<String,*>):Int =
        HomePageSettings.defaultIndex(prefs[HomePageSettings.PRIMARY_KEY] as? Int ?: if(freshWorkspace(prefs))1 else 0,pageCount(prefs))
    fun defaultPage(prefs:Map<String,*>):Int =
        HomePageSettings.defaultIndex(prefs[HomePageSettings.DEFAULT_KEY] as? Int ?: primaryPage(prefs),pageCount(prefs))
    fun seedPages(prefs:Map<String,*>,shortcuts:List<String>):Map<String,Any>{
        val count=pageCount(prefs)
        return buildMap {
            put("page_count",count)
            val primary=primaryPage(prefs)
            put(Workspace.pageKey(primary),shortcuts.joinToString("\n"))
            for(index in 0 until count)if(index!=primary&&!prefs.containsKey(Workspace.pageKey(index)))put(Workspace.pageKey(index),"")
            if(freshWorkspace(prefs)){
                put(HomePageSettings.PRIMARY_KEY,primary)
                put(HomePageSettings.DEFAULT_KEY,primary)
            }
        }
    }
    fun select(dockCandidates:List<String?>, available:List<String>, hidden:Set<String>, columns:Int,dockSlots:Int=DockLayout.DEFAULT_SLOTS):Pair<List<String>,List<String>> {
        val eligible=available.distinct().filterNot{it in hidden}
        val dock=dockCandidates.take(DockLayout.slots(dockSlots)).filterNotNull().filter{it in eligible}.distinct()
        return dock to eligible.filterNot{it in dock}.take(homeCount(columns))
    }
}
