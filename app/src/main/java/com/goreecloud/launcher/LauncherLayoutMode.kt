package com.goreecloud.launcher

/** The chosen presentation is independent from saved Standard workspace data. */
internal object LauncherLayoutMode {
    const val KEY="launcher_layout_mode"
    const val STANDARD="standard"
    const val SEARCH="search_only"
    const val APPS="apps_only"
    val labels=linkedMapOf(STANDARD to "Standard Mode",SEARCH to "Search Only Mode",APPS to "Apps Only Mode")
    val short=mapOf(STANDARD to "Standard",SEARCH to "Search only",APPS to "Apps only")
    val descriptions=mapOf(
        STANDARD to "Home pages, shortcuts, widgets, folders, dock and app drawer.",
        SEARCH to "Wallpaper and a search bar. Hold the wallpaper to edit.",
        APPS to "All visible apps on swipeable Home pages, without an app drawer."
    )
    fun sanitize(value:String?)=value?.takeIf{it in labels}?:STANDARD
    fun from(prefs:Map<String,*>)=sanitize(prefs[KEY] as? String)
    /** Standard's white workspace controls need a dark surface when entered from an alternative Home. */
    fun darkEditor(mode:String,overview:Boolean,editing:Boolean,opaqueOverlay:Boolean)=
        sanitize(mode)!=STANDARD&&(overview||editing)&&!opaqueOverlay
    fun action(mode:String,action:String)=if(sanitize(mode)!=STANDARD&&action=="drawer")"none" else action
    fun pageCapacity(columns:Int,rows:Int)=columns.coerceAtLeast(1)*rows.coerceAtLeast(1)
    fun pageCount(apps:Int,capacity:Int)=((apps.coerceAtLeast(0).toLong()+capacity.coerceAtLeast(1)-1)/capacity.coerceAtLeast(1)).coerceAtLeast(1).toInt()
    fun clampPage(index:Int,count:Int)=index.coerceIn(0,count.coerceAtLeast(1)-1)
    fun <T> page(items:List<T>,index:Int,capacity:Int):List<T>{
        val size=capacity.coerceAtLeast(1)
        val start=clampPage(index,pageCount(items.size,size))*size
        return items.subList(start,minOf(start.toLong()+size,items.size.toLong()).toInt())
    }
}
