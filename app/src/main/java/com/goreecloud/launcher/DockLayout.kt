package com.goreecloud.launcher

internal object DockLayout {
    const val MAX_APPS=40
    const val MAX_PAGES=8
    const val DEFAULT_SLOTS=5
    val styles=linkedMapOf("glass" to "Soft glass","solid" to "Solid","transparent" to "Transparent")
    fun style(raw:String?)=raw?.takeIf{it in styles}?:"glass"
    fun move(items:List<String>,key:String,delta:Int):List<String> {
        val from=items.indexOf(key)
        if(from<0||delta !in listOf(-1,1)||from+delta !in items.indices)return items
        return items.toMutableList().apply{add(from+delta,removeAt(from))}
    }
    fun add(items:List<String>,key:String,eligible:Set<String>):List<String> =
        if(key in eligible&&key !in items&&items.size<MAX_APPS&&key.isNotBlank()&&!key.startsWith("folder:"))items+key else items
    val iconSizes=listOf(40,48,56)
    fun preferredIcon(override:Int,home:Int)=override.takeIf{it in iconSizes}?:home.coerceIn(40,56)
    // Reserve actual icon geometry and two readable label lines, independent of pin count.
    fun tileHeight(labels:Boolean,iconDp:Int=48,fontScale:Float=1f):Int {
        val scale=(fontScale.takeIf{it.isFinite()}?:1f).coerceIn(.8f,3f)
        val icon=iconDp.coerceIn(40,56)
        return if(labels)maxOf(64,icon+kotlin.math.ceil(32*scale).toInt()+8) else 64
    }
    val slotRange=4..6
    fun slots(value:Int)=value.takeIf{it in slotRange}?:DEFAULT_SLOTS
    fun visibleSlots(widthDp:Int,requested:Int)=minOf(slots(requested),maxOf(1,widthDp/48))
    fun occupiedSlots(size:Int,capacity:Int)=size.coerceIn(1,capacity.coerceAtLeast(1))
    fun fittedIcon(widthDp:Int,capacity:Int,iconDp:Int)=minOf(iconDp.coerceIn(40,56),maxOf(24,widthDp/capacity.coerceAtLeast(1)-8))
    fun decode(raw:String)=raw.lineSequence().filter{it.isNotBlank()}.distinct().take(MAX_APPS).toList()
    fun perPage(widthDp:Int,iconDp:Int)=maxOf(1,(widthDp/(iconDp.coerceIn(40,56)+8)).coerceAtMost(10))
    fun pageCount(size:Int,capacity:Int,preferred:Int)=maxOf(preferred.coerceIn(1,MAX_PAGES),(size+capacity.coerceAtLeast(1)-1)/capacity.coerceAtLeast(1))
    /** Insert/move without dropping an occupied slot, duplicate or overflow. */
    fun place(items:List<String>,key:String,index:Int,capacity:Int):List<String>? {
        if(key.isBlank()||key.startsWith("folder:")||capacity<1)return null
        if(key !in items&&items.size>=capacity)return null
        val next=items.filterNot{it==key}.toMutableList()
        next.add(index.coerceIn(0,next.size),key)
        return next
    }
}
