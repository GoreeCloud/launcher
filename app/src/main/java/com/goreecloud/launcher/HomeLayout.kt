package com.goreecloud.launcher

import kotlin.math.ceil

/** Widget size and occupied rows affect scroll space, never shortcut icon size. */
internal object HomeLayout {
    /** Use fewer columns only when the requested cell cannot fit the actual icon. */
    fun drawerColumns(width:Int,requested:Int,iconSize:Int):Int =
        minOf(requested.coerceIn(HomeDefaults.columnRange),(width.coerceAtLeast(0)/(iconSize.coerceIn(40,56)+8)).coerceAtLeast(1))

    /** Keep all five 48dp actions reachable and allow a readable title on narrow/large-text screens. */
    fun drawerStackedToolbar(width:Int,fontScale:Float):Boolean {
        val scale=(fontScale.takeIf{it.isFinite()}?:1f).coerceIn(.8f,3f)
        return width<240+ceil(120*scale).toInt()
    }

    /** Drawer rows are allowed to scroll when search, IME or result cards consume space. */
    fun drawerRowHeight(viewport:Int,rows:Int,iconSize:Int,labels:Boolean,fontScale:Float):Int {
        val icon=iconSize.coerceIn(40,56)
        val scale=(fontScale.takeIf{it.isFinite()}?:1f).coerceIn(.8f,3f)
        // Two readable lines in the scrollable drawer; home and dock geometry remain independent.
        val labelHeight=if(labels)ceil(40*scale).toInt() else 0
        return maxOf(48,icon+labelHeight+8,viewport.coerceAtLeast(0)/rows.coerceIn(HomeDefaults.rowRange))
    }
    data class Plan(val rowHeight:Int,val blankHeight:Int,val scroll:Boolean,val appRows:Int)
    /** Reserve only unused leading rows; never remove an occupied slot or change saved indices. */
    fun companionRows(leading:Int,extra:Int,rowHeight:Int,editing:Boolean):Int =
        if(editing||extra<=0||rowHeight<=0)0 else minOf(leading.coerceAtLeast(0),(extra+32+rowHeight-1)/rowHeight)
    /** Fold empty rows, top first, while default content would otherwise push shortcuts off the page.
     * Leading rows keep the existing reservation. Occupied rows are never folded and nothing is saved. */
    fun foldedRows(occupied:List<Boolean>,reserved:Int,overflows:(Int)->Boolean):Set<Int> {
        val folded=(0 until reserved.coerceIn(0,occupied.size)).filterNot{occupied[it]}.toMutableSet()
        for(row in occupied.indices){
            if(!overflows(folded.size))break
            if(!occupied[row])folded+=row
        }
        return folded
    }
    fun plan(viewport:Int,columns:Int,tiles:Int,iconSize:Int,labels:Boolean,fontScale:Float,widgetHeights:List<Int>,companionHeight:Int=0):Plan {
        val cols=columns.coerceIn(HomeDefaults.columnRange)
        val appRows=(tiles.coerceIn(0,Workspace.MAX_TILES)+cols-1)/cols
        val icon=iconSize.coerceIn(40,56)
        val textHeight=ceil(24*(fontScale.takeIf{it.isFinite()}?:1f).coerceIn(.8f,3f)).toInt()
        // Folders also have a label and a 48dp icon.
        val rowHeight=maxOf(68,maxOf(icon,48)+textHeight+8)
        val occupied=appRows*rowHeight+widgetHeights.take(WidgetSlots.CAPACITY).sumOf{it.coerceIn(80,240)}+companionHeight.coerceIn(0,400)
        val blank=maxOf(if(companionHeight>0)80 else 48,viewport.coerceAtLeast(0)-occupied)
        return Plan(rowHeight,blank,occupied+blank>viewport,appRows)
    }
}
