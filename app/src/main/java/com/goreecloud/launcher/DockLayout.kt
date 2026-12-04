package com.goreecloud.launcher

internal object DockLayout {
    const val MAX_APPS=40
    const val MAX_PAGES=8
    const val DEFAULT_SLOTS=5
    val slotRange=4..6
    fun slots(value:Int)=value.takeIf{it in slotRange}?:DEFAULT_SLOTS
    fun visibleSlots(widthDp:Int,requested:Int)=minOf(slots(requested),maxOf(1,widthDp/48))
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
