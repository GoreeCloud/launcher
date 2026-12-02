package com.goreecloud.launcher

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

/** Reuse the existing GoreeCloud tokens for all Material selection/control roles. */
internal fun launcherColorScheme(context:Context,light:Boolean):ColorScheme {
    fun token(lightId:Int,darkId:Int)=Color(context.getColor(if(light)lightId else darkId))
    val canvas=token(R.color.gc_light_canvas,R.color.gc_dark_canvas)
    val surface=token(R.color.gc_light_surface,R.color.gc_dark_surface)
    val raised=token(R.color.gc_light_surfaceRaised,R.color.gc_dark_surfaceRaised)
    val ink=token(R.color.gc_light_onSurface,R.color.gc_dark_onSurface)
    val muted=token(R.color.gc_light_onSurfaceMuted,R.color.gc_dark_onSurfaceMuted)
    val accent=token(R.color.gc_light_info,R.color.gc_dark_info)
    val onAccent=if(light)raised else canvas
    val selected=accent.copy(alpha=.14f).compositeOver(surface)
    val outlineSubtle=muted.copy(alpha=.40f).compositeOver(surface)
    val base=if(light)lightColorScheme() else darkColorScheme()
    return base.copy(
        primary=accent,onPrimary=onAccent,primaryContainer=selected,onPrimaryContainer=ink,
        secondary=accent,onSecondary=onAccent,secondaryContainer=selected,onSecondaryContainer=ink,
        tertiary=accent,onTertiary=onAccent,tertiaryContainer=selected,onTertiaryContainer=ink,
        background=canvas,onBackground=ink,surface=surface,onSurface=ink,
        surfaceVariant=selected,onSurfaceVariant=muted,surfaceTint=accent,
        surfaceContainerLowest=canvas,surfaceContainerLow=surface,surfaceContainer=surface,
        surfaceContainerHigh=raised,surfaceContainerHighest=raised,
        outline=muted,outlineVariant=outlineSubtle
    )
}
