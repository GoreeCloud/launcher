package com.goreecloud.launcher

/** Two independent widget slots. Slot zero retains the previous preview's preference keys. */
internal object WidgetSlots {
    const val CAPACITY=2
    fun idKey(page:Int,slot:Int)=if(slot==0)"widget_$page" else "widget_extra_$page"
    fun heightKey(page:Int,slot:Int)=if(slot==0)"widget_height_$page" else "widget_extra_height_$page"
    fun bottom(slot:Int,primaryBottom:Boolean)=if(slot==0)primaryBottom else !primaryBottom
    fun freeSlot(ids:List<Int>)=(0 until CAPACITY).firstOrNull{(ids.getOrNull(it)?:-1)<0}
}
