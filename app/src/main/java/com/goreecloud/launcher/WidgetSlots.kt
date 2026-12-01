package com.goreecloud.launcher

/** Two independent widget slots. Slot zero retains the previous preview's preference keys. */
internal object WidgetSlots {
    const val CAPACITY=2
    fun idKey(page:Int,slot:Int)=if(slot==0)"widget_$page" else "widget_extra_$page"
    fun heightKey(page:Int,slot:Int)=if(slot==0)"widget_height_$page" else "widget_extra_height_$page"
    fun bottom(slot:Int,primaryBottom:Boolean)=if(slot==0)primaryBottom else !primaryBottom
    fun freeSlot(ids:List<Int>)=(0 until CAPACITY).firstOrNull{(ids.getOrNull(it)?:-1)<0}
}

/** Capture the exact bound widget; never act on a replacement occupying the same slot. */
internal data class WidgetTarget(val page:Int,val slot:Int,val id:Int){
    fun matches(current:Int)=page in 0 until Workspace.MAX_PAGES&&slot in 0 until WidgetSlots.CAPACITY&&id>=0&&id==current
}
