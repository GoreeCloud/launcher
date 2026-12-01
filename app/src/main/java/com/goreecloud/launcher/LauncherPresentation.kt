package com.goreecloud.launcher

import kotlin.math.abs

/** Scroll-linked effects stay bounded, preserve layout and respect reduced motion. */
internal object LauncherPresentation {
    const val DRAWER_ENTER_MS=280
    const val DRAWER_EXIT_MS=220
    const val EDITOR_DOCK_ICON_DP=36
    const val PREVIEW_DOCK_DP=34
    fun distance(offset:Float):Float=if(offset.isFinite())abs(offset).coerceIn(0f,1f) else 0f
    fun pageScale(offset:Float,reduceMotion:Boolean=false)=if(reduceMotion)1f else 1f-.045f*distance(offset)
    fun pageAlpha(offset:Float,reduceMotion:Boolean=false)=if(reduceMotion)1f else 1f-.18f*distance(offset)
    fun menuSection(label:String)=when{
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
        label.startsWith("Personalize")->"edit"
        else->"info"
    }
}
