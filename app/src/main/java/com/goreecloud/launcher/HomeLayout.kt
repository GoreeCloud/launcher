package com.goreecloud.launcher

import kotlin.math.ceil

/** Widget size and occupied rows affect scroll space, never shortcut icon size. */
internal object HomeLayout {
    data class Plan(val rowHeight:Int,val blankHeight:Int,val scroll:Boolean,val appRows:Int)
    fun plan(viewport:Int,columns:Int,tiles:Int,iconSize:Int,labels:Boolean,fontScale:Float,widgetHeights:List<Int>):Plan {
        val cols=columns.coerceIn(HomeDefaults.columnRange)
        val appRows=(tiles.coerceIn(0,Workspace.MAX_TILES)+cols-1)/cols
        val icon=iconSize.coerceIn(40,56)
        val textHeight=ceil(24*(fontScale.takeIf{it.isFinite()}?:1f).coerceIn(.8f,3f)).toInt()
        // Folders also have a label and a 48dp icon.
        val rowHeight=maxOf(68,maxOf(icon,48)+textHeight+8)
        val occupied=appRows*rowHeight+widgetHeights.take(WidgetSlots.CAPACITY).sumOf{it.coerceIn(80,240)}
        val blank=maxOf(48,viewport.coerceAtLeast(0)-occupied)
        return Plan(rowHeight,blank,occupied+blank>viewport,appRows)
    }
}
