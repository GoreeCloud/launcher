package com.goreecloud.launcher

import kotlin.math.abs

/** Scroll-linked effects stay bounded, preserve layout and respect reduced motion. */
internal object LauncherPresentation {
    const val DRAWER_ENTER_MS=280
    const val DRAWER_EXIT_MS=220
    const val EDITOR_DOCK_ICON_DP=36
    const val PREVIEW_DOCK_DP=34
    // Bound editor-only previews on large windows. Never change workspace cell geometry.
    fun editorPreviewWidth(available:Float):Float =
        if(available.isFinite()) (available.coerceAtLeast(0f)*.56f).coerceAtMost(360f) else 0f
    fun editorActionColumns(available:Float,fontScale:Float):Int {
        val scale=(fontScale.takeIf{it.isFinite()}?:1f).coerceIn(1f,3f)
        return if(available>=320f*scale)4 else 2
    }

    fun distance(offset:Float):Float=if(offset.isFinite())abs(offset).coerceIn(0f,1f) else 0f
    fun pageScale(offset:Float,reduceMotion:Boolean=false)=if(reduceMotion)1f else 1f-.045f*distance(offset)
    fun pageAlpha(offset:Float,reduceMotion:Boolean=false)=if(reduceMotion)1f else 1f-.18f*distance(offset)
    fun drawerDuration(open:Boolean,reducedMotion:Boolean)=if(reducedMotion)0 else if(open)DRAWER_ENTER_MS else DRAWER_EXIT_MS
    // White editor chrome must remain legible even over a white wallpaper.
    fun wallpaperScrimAlpha(overview:Boolean,opaqueOverlay:Boolean)=if(overview&&!opaqueOverlay).60f else .14f
    fun darkStatusIcons(light:Boolean,opaqueOverlay:Boolean,drawerProgress:Float)=light&&(opaqueOverlay||drawerProgress>=.72f)
    // Stable for the lifetime of a menu: reserve the maximum native shortcut count,
    // not the asynchronously loaded count or the current scroll contents.
    fun menuViewportDp(availableHeight:Float,actionCount:Int,sectionCount:Int,nativeAllowed:Boolean,fontScale:Float):Float{
        val scale=fontScale.takeIf{it.isFinite()}?.coerceIn(1f,3f)?:1f
        val rows=actionCount.coerceIn(0,32)+(if(nativeAllowed)4 else 0)
        val sections=sectionCount.coerceIn(0,8)+(if(nativeAllowed)1 else 0)
        val desired=76f*scale+rows*maxOf(48f,40f*scale)+sections*24f*scale
        return minOf(availableHeight.takeIf{it.isFinite()}?.minus(16f)?.coerceAtLeast(0f)?:0f,440f,desired)
    }
    fun menuPosition(width:Int,height:Int,menuWidth:Int,menuHeight:Int,gap:Int,anchorX:Int?,anchorTop:Int?,anchorBottom:Int?):Pair<Int,Int>{
        val maxX=(width-menuWidth).coerceAtLeast(0)
        val maxY=(height-menuHeight).coerceAtLeast(0)
        val marginX=gap.coerceIn(0,maxX/2)
        val marginY=gap.coerceIn(0,maxY/2)
        val x=(anchorX?.minus(menuWidth/2)?:maxX/2).coerceIn(marginX,maxX-marginX)
        val above=(anchorTop?:0)-menuHeight-gap
        val below=(anchorBottom?:height)+gap
        val y=when{
            anchorTop==null||anchorBottom==null->maxY/2
            above>=marginY->above
            below<=maxY-marginY->below
            anchorTop>=height-anchorBottom->above
            else->below
        }.coerceIn(marginY,maxY-marginY)
        return x to y
    }
    fun menuSection(label:String)=when{
        label=="Lock"||label=="Unlock"->"Privacy"
        label.contains("favorites")||label.startsWith("Hide")->"Organize"
        label.startsWith("Personalize")||label=="App info"->"App"
        else->"Home & dock"
    }
    fun menuGlyph(label:String)=when{
        label.contains("favorites")->"star"
        label.startsWith("Remove")->"minus"
        label.startsWith("Pin")->"pin"
        label.startsWith("Move")->"move"
        label.startsWith("Hide")->"eye-off"
        label.startsWith("Personalize")||label.startsWith("Edit")->"edit"
        label.startsWith("Open folder")->"folder"
        label.startsWith("Reorder")->"sort"
        label.startsWith("Folder appearance")->"settings"
        else->"info"
    }
}
