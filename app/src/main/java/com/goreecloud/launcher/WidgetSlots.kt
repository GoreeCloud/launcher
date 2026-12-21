package com.goreecloud.launcher

/** Two independent widget slots. Slot zero retains the previous preview's preference keys. */
internal object WidgetSlots {
    const val CAPACITY=2
    fun idKey(page:Int,slot:Int)=if(slot==0)"widget_$page" else "widget_extra_$page"
    fun heightKey(page:Int,slot:Int)=if(slot==0)"widget_height_$page" else "widget_extra_height_$page"
    fun bottom(slot:Int,primaryBottom:Boolean)=if(slot==0)primaryBottom else !primaryBottom
    fun freeSlot(ids:List<Int>)=(0 until CAPACITY).firstOrNull{(ids.getOrNull(it)?:-1)<0}
    fun dragDestination(bottom:Boolean,dx:Float,dy:Float,minimum:Float):Boolean?{
        if(!dx.isFinite()||!dy.isFinite()||!minimum.isFinite()||minimum<=0f)return null
        if(kotlin.math.abs(dy)<minimum||kotlin.math.abs(dy)<=kotlin.math.abs(dx))return null
        return (dy>0f).takeIf{it!=bottom}
    }
    fun transferSlot(target:WidgetTarget,source:List<Int>,destination:List<Int>,destinationPage:Int,primaryBottom:Boolean):Int?{
        if(destinationPage !in 0 until Workspace.MAX_PAGES||destinationPage==target.page||
            source.size!=CAPACITY||destination.size!=CAPACITY||!target.matches(source.getOrElse(target.slot){-1})||
            source.count{it==target.id}!=1||target.id in destination)return null
        return listOf(if(primaryBottom)1 else 0,if(primaryBottom)0 else 1).firstOrNull{destination[it]<0}
    }
}

/** Capture the exact bound widget; never act on a replacement occupying the same slot. */
internal data class WidgetTarget(val page:Int,val slot:Int,val id:Int){
    fun matches(current:Int)=page in 0 until Workspace.MAX_PAGES&&slot in 0 until WidgetSlots.CAPACITY&&id>=0&&id==current
}
