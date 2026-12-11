package com.goreecloud.launcher

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/** Reuse the existing GoreeCloud tokens for all Material selection/control roles. */
internal fun launcherColorScheme(context:Context,light:Boolean):ColorScheme {
    fun token(lightId:Int,darkId:Int)=Color(context.getColor(if(light)lightId else darkId))
    val canvas=token(R.color.gc_light_canvas,R.color.gc_dark_canvas)
    val surface=token(R.color.gc_light_surface,R.color.gc_dark_surface)
    val raised=token(R.color.gc_light_surfaceRaised,R.color.gc_dark_surfaceRaised)
    val ink=token(R.color.gc_light_onSurface,R.color.gc_dark_onSurface)
    val muted=token(R.color.gc_light_onSurfaceMuted,R.color.gc_dark_onSurfaceMuted)
    val accent=token(R.color.gc_light_info,R.color.gc_dark_info)
    val onAccent=token(R.color.gc_light_onInfo,R.color.gc_dark_onInfo)
    val selected=token(R.color.gc_light_infoContainer,R.color.gc_dark_infoContainer)
    val onSelected=token(R.color.gc_light_onInfoContainer,R.color.gc_dark_onInfoContainer)
    val outline=token(R.color.gc_light_outline,R.color.gc_dark_outline)
    val outlineSubtle=token(R.color.gc_light_outlineVariant,R.color.gc_dark_outlineVariant)
    val base=if(light)lightColorScheme() else darkColorScheme()
    return base.copy(
        primary=accent,onPrimary=onAccent,primaryContainer=selected,onPrimaryContainer=onSelected,
        secondary=accent,onSecondary=onAccent,secondaryContainer=selected,onSecondaryContainer=onSelected,
        tertiary=accent,onTertiary=onAccent,tertiaryContainer=selected,onTertiaryContainer=onSelected,
        background=canvas,onBackground=ink,surface=surface,onSurface=ink,
        surfaceVariant=raised,onSurfaceVariant=muted,surfaceTint=accent,
        surfaceContainerLowest=canvas,surfaceContainerLow=surface,surfaceContainer=surface,
        surfaceContainerHigh=raised,surfaceContainerHighest=raised,
        outline=outline,outlineVariant=outlineSubtle,
        error=token(R.color.gc_light_error,R.color.gc_dark_error),onError=token(R.color.gc_light_onError,R.color.gc_dark_onError)
    )
}
