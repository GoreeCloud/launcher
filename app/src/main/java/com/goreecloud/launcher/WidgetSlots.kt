package com.goreecloud.launcher

/** Widget bindings on a page. Slots zero and one retain the preference keys of earlier versions. */
internal object WidgetSlots {
    const val CAPACITY=6
    private fun suffix(slot:Int)=when(slot){0->"";1->"extra_";else->"extra${slot}_"}
    fun idKey(page:Int,slot:Int)="widget_"+suffix(slot)+page
    fun heightKey(page:Int,slot:Int)=if(slot==0)"widget_height_$page" else "widget_"+suffix(slot)+"height_$page"
    fun cellKey(page:Int,slot:Int)="widget_"+suffix(slot)+"cell_$page"
    /** Starting place of a widget saved by a version that only had top and bottom. */
    fun bottom(slot:Int,primaryBottom:Boolean)=if(slot==0)primaryBottom else slot==1&&!primaryBottom
    fun freeSlot(ids:List<Int>)=(0 until CAPACITY).firstOrNull{(ids.getOrNull(it)?:-1)<0}
    fun transferSlot(target:WidgetTarget,source:List<Int>,destination:List<Int>,destinationPage:Int):Int?{
        if(destinationPage !in 0 until Workspace.MAX_PAGES||destinationPage==target.page||
            source.size!=CAPACITY||destination.size!=CAPACITY||!target.matches(source.getOrElse(target.slot){-1})||
            source.count{it==target.id}!=1||target.id in destination)return null
        return freeSlot(destination)
    }
}

/** Capture the exact bound widget; never act on a replacement occupying the same slot. */
internal data class WidgetTarget(val page:Int,val slot:Int,val id:Int){
    fun matches(current:Int)=page in 0 until Workspace.MAX_PAGES&&slot in 0 until WidgetSlots.CAPACITY&&id>=0&&id==current
}
