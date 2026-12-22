package com.goreecloud.launcher

import kotlin.math.abs

/** Scroll-linked effects stay bounded, preserve layout and respect reduced motion. */
internal object LauncherPresentation {
    const val DRAWER_ENTER_MS=280
    const val DRAWER_EXIT_MS=220
    const val EDITOR_DOCK_ICON_DP=36
    const val PREVIEW_DOCK_DP=34
    // Bound editor-only previews on large windows. Never change workspace cell geometry.
    fun editorPreviewWidth(available:Float,height:Float):Float =
        if(available.isFinite()&&height.isFinite()) minOf(available.coerceAtLeast(0f)*.68f,height.coerceAtLeast(0f)/PREVIEW_RATIO,400f) else 0f
    /** A calm page shape: wide enough to read, with a neighbor visible on each side. */
    const val PREVIEW_RATIO=1.65f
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
    /** The panel wraps its content up to this limit, then only its action list scrolls. */
    fun menuMaxHeightDp(availableHeight:Float)=minOf(availableHeight.takeIf{it.isFinite()}?.minus(16f)?.coerceAtLeast(0f)?:0f,560f)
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
    enum class MenuTier{QUICK,MAIN,MORE}
    /** Frequent actions stay in the icon row; ordering alternatives to dragging stay reachable under More. */
    fun menuTier(label:String,folder:Boolean)=when{
        label=="Lock"||label=="Unlock"||label.contains("favorites")||label.startsWith("Personalize")||label=="App info"->MenuTier.QUICK
        folder&&(label.startsWith("Edit")||label.startsWith("Reorder")||label.startsWith("Folder appearance"))->MenuTier.QUICK
        folder&&(label.startsWith("Folder icon")||label.startsWith("Sort")||label.startsWith("Window")||label.endsWith("folder search"))->MenuTier.MORE
        label.startsWith("Move earlier")||label.startsWith("Move later")||label.startsWith("Move dock icon")||(!folder&&label=="Move to another page")->MenuTier.MORE
        else->MenuTier.MAIN
    }
    fun quickLabel(label:String)=when{
        label.startsWith("Add to favorites")->"Favorite"
        label.startsWith("Remove from favorites")->"Unfavorite"
        label.startsWith("Personalize")||label.startsWith("Edit")->"Edit"
        label.startsWith("Reorder")->"Reorder"
        label.startsWith("Folder appearance")->"Style"
        else->label
    }
    fun menuGlyph(label:String)=when{
        label=="Narrower"->"minus"
        label=="Wider"->"plus"
        label.startsWith("Columns")->"category"
        label.startsWith("Rows")->"grid"
        label.startsWith("Folder icon")->"shape"
        label.endsWith("app names")->"label"
        label.startsWith("Sort")->"sort"
        label.startsWith("Window")->"size"
        label.endsWith("folder search")->"search"
        label=="Lock"->"lock"
        label=="Unlock"->"unlock"
        label.contains("favorites")->"star"
        label=="Move to another page"||label=="Move page"->"pages"
        label.startsWith("Weather")->"cloud"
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
