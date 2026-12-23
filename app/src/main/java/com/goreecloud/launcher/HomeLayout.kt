package com.goreecloud.launcher

import kotlin.math.ceil

/** Grid geometry only; it never changes icon size. */
internal object HomeLayout {
    const val GAP_KEY="column_gap"
    val gapRange=4..40
    /** The widest setting uses the full width, which is the default. */
    const val DEFAULT_GAP=40
    const val ROW_GAP_KEY="row_gap"
    const val DEFAULT_ROW_GAP=16
    /** Columns keep a chosen distance between icons and stay centered. */
    fun columnWidth(viewport:Float,columns:Int,iconSize:Int,gap:Int):Float =
        (viewport.takeIf{it.isFinite()}?:0f).coerceAtLeast(0f).let{full->
            if(gap>=gapRange.last)full/columns.coerceAtLeast(1) else minOf(full/columns.coerceAtLeast(1),(maxOf(iconSize.coerceIn(40,56),48)+gap.coerceIn(gapRange)).toFloat())}
    /**
     * Where each line of a page is drawn. Lines keep a chosen distance and stay together above the dock.
     * Widgets on top of the page stay at the top; [split] is the first line below them and [slack] the free space between.
     */
    data class Rows(val height:Float,val slack:Float,val split:Int){
        fun top(row:Int)=row*height+(if(row>=split)slack else 0f)
        fun height(row:Int,lines:Int)=top(row+lines-1)+height-top(row)
        /** The line at a height on the page. The free space belongs to the nearest line. */
        fun at(y:Float):Float{
            val edge=split*height
            return when{
                height<=0f->0f
                y<edge||slack<=0f->y/height
                y>=edge+slack->(y-slack)/height
                split>0&&y<edge+slack/2->split-.01f
                else->split.toFloat()
            }
        }
        fun scaled(by:Float)=Rows(height*by,slack*by,split)
    }
    fun rows(viewport:Float,total:Int,iconSize:Int,fontScale:Float,gap:Int,split:Int):Rows{
        val full=cellHeight(viewport,total,iconSize,fontScale)
        if(gap>=gapRange.last)return Rows(full,0f,0)
        val scale=(fontScale.takeIf{it.isFinite()}?:1f).coerceIn(.8f,3f)
        val height=minOf(full,(maxOf(iconSize.coerceIn(40,56),48)+ceil(20*scale)+gap.coerceIn(gapRange)))
        return Rows(height,((viewport.takeIf{it.isFinite()}?:0f)-height*total).coerceAtLeast(0f),split)
    }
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
