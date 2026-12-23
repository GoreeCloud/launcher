package com.goreecloud.launcher

import kotlin.math.ceil

/** Grid geometry only; it never changes icon size. */
internal object HomeLayout {
    const val GAP_KEY="column_gap"
    const val DEFAULT_GAP=12
    val gapRange=4..40
    /** Columns keep a chosen distance between icons and stay centered. The screen width is the upper limit. */
    fun columnWidth(viewport:Float,columns:Int,iconSize:Int,gap:Int):Float =
        minOf((viewport.takeIf{it.isFinite()}?:0f).coerceAtLeast(0f)/columns.coerceAtLeast(1),(maxOf(iconSize.coerceIn(40,56),48)+gap.coerceIn(gapRange)).toFloat())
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
    /** Smallest Home cell that keeps the chosen icon and its label readable; taller pages share the extra space evenly. */
    fun cellHeight(viewport:Float,rows:Int,iconSize:Int,fontScale:Float):Float {
        val scale=(fontScale.takeIf{it.isFinite()}?:1f).coerceIn(.8f,3f)
        // Folders also have a label and a 48dp icon.
        val minimum=maxOf(68,maxOf(iconSize.coerceIn(40,56),48)+ceil(24*scale).toInt()+8).toFloat()
        return maxOf(minimum,(viewport.takeIf{it.isFinite()}?:0f).coerceAtLeast(0f)/rows.coerceAtLeast(1))
    }
}
