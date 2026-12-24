package com.goreecloud.launcher

internal object DockLayout {
    const val MAX_APPS=40
    const val MAX_PAGES=8
    const val DEFAULT_SLOTS=5
    const val DEFAULT_STYLE="frosted"
    val styles=linkedMapOf("frosted" to "Frosted glass","glass" to "Dark glass","dark" to "Dark","tinted" to "Tinted",
        "clear_glass" to "Clear glass","light" to "Light","solid" to "Solid","transparent" to "Transparent")
    fun style(raw:String?)=raw?.takeIf{it in styles}?:DEFAULT_STYLE
    fun darkInk(raw:String?)=style(raw) in setOf("frosted","light")
    fun styleDetail(raw:String?)=when(style(raw)){
        "frosted"->"Default · softened wallpaper under light glass"
        "dark"->"Deep translucent charcoal"
        "tinted"->"Translucent lagoon accent"
        "glass"->"Shaded glass"
        "clear_glass"->"Subtle highlight, more wallpaper"
        "light"->"Opaque light surface"
        "solid"->"Opaque dark surface"
        else->"No dock background"
    }
    fun move(items:List<String>,key:String,delta:Int):List<String> {
        val from=items.indexOf(key)
        if(from<0||delta !in listOf(-1,1)||from+delta !in items.indices)return items
        return items.toMutableList().apply{add(from+delta,removeAt(from))}
    }
    fun add(items:List<String>,key:String,eligible:Set<String>):List<String> =
        if(key in eligible&&key !in items&&items.size<MAX_APPS&&key.isNotBlank()&&!key.startsWith("folder:"))items+key else items
    val iconSizes=listOf(40,48,56)
    fun preferredIcon(override:Int,home:Int)=override.takeIf{it in iconSizes}?:home.coerceIn(40,56)
    fun tileHeight(labels:Boolean)=if(labels)84 else 68
    val slotRange=4..6
    fun slots(value:Int)=value.takeIf{it in slotRange}?:DEFAULT_SLOTS
    fun visibleSlots(widthDp:Int,requested:Int)=minOf(slots(requested),maxOf(1,widthDp/48))
    fun occupiedSlots(size:Int,capacity:Int)=size.coerceIn(1,capacity.coerceAtLeast(1))
    fun fittedIcon(widthDp:Int,capacity:Int,iconDp:Int)=minOf(iconDp.coerceIn(40,56),maxOf(24,widthDp/capacity.coerceAtLeast(1)-8))
    fun decode(raw:String)=raw.lineSequence().filter{it.isNotBlank()}.distinct().take(MAX_APPS).toList()
    fun perPage(widthDp:Int,iconDp:Int)=maxOf(1,(widthDp/(iconDp.coerceIn(40,56)+8)).coerceAtMost(10))
    /** One page is the default and means dock pages are off. */
    fun paged(preferred:Int)=preferred>1
    fun room(preferred:Int,capacity:Int)=if(paged(preferred))MAX_APPS else capacity.coerceAtLeast(1)
    /** Reordering a visible icon always fits; pins saved beyond a single page are not visible. */
    fun fits(shown:List<String>,key:String,room:Int)=shown.size<room||key in shown.take(room)
    fun pageCount(size:Int,capacity:Int,preferred:Int)=if(!paged(preferred))1 else maxOf(preferred.coerceIn(1,MAX_PAGES),(size+capacity.coerceAtLeast(1)-1)/capacity.coerceAtLeast(1))
    /** Insert/move without dropping an occupied slot, duplicate or overflow. */
    fun place(items:List<String>,key:String,index:Int,capacity:Int):List<String>? {
        if(key.isBlank()||key.startsWith("folder:")||capacity<1)return null
        if(key !in items&&items.size>=capacity)return null
        val next=items.filterNot{it==key}.toMutableList()
        next.add(index.coerceIn(0,next.size),key)
        return next
    }
    /** Pins the catalog cannot resolve keep their membership but never occupy a visible position. */
    fun shown(items:List<String>,catalogReady:Boolean,available:(String)->Boolean):List<String> =
        if(catalogReady)items.filter(available) else items
    /** Save a visible order; unresolved pins follow it so they return if their app does. */
    fun merge(items:List<String>,shown:List<String>,next:List<String>):List<String> =
        next+items.filter{it !in shown&&it !in next}
    /** [index] counts visible icons, which is what the finger was over. */
    fun placeShown(items:List<String>,shown:List<String>,key:String,index:Int):List<String>? {
        if(key !in items&&items.size>=MAX_APPS)return null
        return place(shown,key,index,MAX_APPS)?.let{merge(items,shown,it)}
    }
}
