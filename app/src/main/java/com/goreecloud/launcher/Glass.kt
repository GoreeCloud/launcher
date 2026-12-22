package com.goreecloud.launcher

import android.os.Build
import android.view.Window
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider

/** One frosted surface for menus, pop-ups and Universal Search. Text colors stay readable over any wallpaper
 * even when Android cannot soften what is behind a window. */
internal data class GlassTone(val sheet:List<Color>,val edge:Color,val fill:Color,val chosen:Color,
    val ink:Color,val soft:Color,val accent:Color,val onAccent:Color,val danger:Color){
    companion object{
        val LIGHT=GlassTone(listOf(Color(0xB8F2F7FA),Color(0xB8DDE8EE)),Color.White.copy(alpha=.75f),Color.White.copy(alpha=.36f),Color.White.copy(alpha=.56f),
            Color(0xFF0A151C),Color(0xFF1C2933),Color(0xFF00333D),Color.White,Color(0xFF620D0B))
        val DARK=GlassTone(listOf(Color(0xCC1E2F3B),Color(0xCC101C25)),Color.White.copy(alpha=.26f),Color.White.copy(alpha=.07f),Color.White.copy(alpha=.12f),
            Color.White,Color(0xFFE4ECF1),Color(0xFFC6F4F9),Color(0xFF0B2A31),Color(0xFFFFE1DD))
        fun of(dark:Boolean)=if(dark)DARK else LIGHT
    }
}

/** Only roles drawn on the glass change; opaque pages opened from it keep the normal theme. */
internal fun glassScheme(base:ColorScheme):ColorScheme{
    val t=GlassTone.of(base.surface.luminance()<.5f)
    return base.copy(onSurface=t.ink,onSurfaceVariant=t.soft,primary=t.accent,onPrimary=t.onAccent,error=t.danger,
        primaryContainer=t.chosen,onPrimaryContainer=t.ink,secondaryContainer=t.chosen,onSecondaryContainer=t.ink,
        surfaceContainer=t.fill,surfaceContainerHigh=t.fill,surfaceContainerHighest=t.fill,outline=t.soft,outlineVariant=t.ink.copy(alpha=.20f))
}
@Composable internal fun glassScheme():ColorScheme{
    val base=MaterialTheme.colorScheme
    return remember(base){glassScheme(base)}
}
@Composable internal fun GlassTheme(content:@Composable ()->Unit){
    MaterialTheme(colorScheme=glassScheme(),shapes=MaterialTheme.shapes,typography=MaterialTheme.typography){
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface,content=content)
    }
}
@Composable internal fun Modifier.glass(shape:Shape,edge:Boolean=true):Modifier{
    val t=GlassTone.of(MaterialTheme.colorScheme.surface.luminance()<.5f)
    val sheet=clip(shape).background(Brush.verticalGradient(t.sheet))
    return if(edge)sheet.border(1.dp,t.edge,shape) else sheet
}

/** Android 12 and later soften everything behind a window. Older versions keep the translucent surface alone. */
internal fun Window.softenBehind(on:Boolean,density:Float){
    if(Build.VERSION.SDK_INT<31)return
    val radius=if(on&&windowManager.isCrossWindowBlurEnabled)(22*density).toInt() else 0
    if(radius>0)addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND) else clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
    if(attributes.blurBehindRadius!=radius)attributes=attributes.apply{blurBehindRadius=radius}
}
/** Call inside a dialog: lighter dimming, so the glass shows what is behind it.
 * [fullScreen] glass also reaches under the system bars, whose icons then follow the glass. */
@Composable internal fun GlassWindow(dim:Float=.22f,fullScreen:Boolean=false){
    val window=(LocalView.current.parent as? DialogWindowProvider)?.window
    val density=androidx.compose.ui.platform.LocalDensity.current.density
    val light=MaterialTheme.colorScheme.surface.luminance()>=.5f
    LaunchedEffect(window){window?.apply{setDimAmount(dim);softenBehind(true,density)}}
    if(fullScreen)LaunchedEffect(window,light){window?.let{
        @Suppress("DEPRECATION") it.navigationBarColor=android.graphics.Color.TRANSPARENT
        @Suppress("DEPRECATION") it.statusBarColor=android.graphics.Color.TRANSPARENT
        if(Build.VERSION.SDK_INT>=29)it.isNavigationBarContrastEnforced=false
        androidx.core.view.WindowInsetsControllerCompat(it,it.decorView).apply{isAppearanceLightStatusBars=light;isAppearanceLightNavigationBars=light}
    }}
}

@Composable internal fun GlassDialog(onDismissRequest:()->Unit,confirmButton:@Composable ()->Unit,modifier:Modifier=Modifier,
    dismissButton:(@Composable ()->Unit)?=null,title:(@Composable ()->Unit)?=null,text:(@Composable ()->Unit)?=null,
    shape:Shape=RoundedCornerShape(28.dp),properties:DialogProperties=DialogProperties()){
    GlassTheme{
        val ink=MaterialTheme.colorScheme.onSurface
        AlertDialog(onDismissRequest=onDismissRequest,confirmButton={GlassWindow();confirmButton()},modifier=modifier.glass(shape),
            dismissButton=dismissButton,title=title,text=text,shape=shape,containerColor=Color.Transparent,tonalElevation=0.dp,
            titleContentColor=ink,textContentColor=ink,properties=properties)
    }
}

/** Small attached menu. It cannot be softened separately, so its surface is a little denser. */
@Composable internal fun GlassDropdown(expanded:Boolean,onDismissRequest:()->Unit,content:@Composable ColumnScope.()->Unit){
    GlassTheme{
        val t=GlassTone.of(MaterialTheme.colorScheme.surface.luminance()<.5f)
        DropdownMenu(expanded=expanded,onDismissRequest=onDismissRequest,shape=RoundedCornerShape(20.dp),
            containerColor=t.sheet.last().copy(alpha=.90f),tonalElevation=0.dp,shadowElevation=0.dp,
            border=androidx.compose.foundation.BorderStroke(1.dp,t.edge),content=content)
    }
}
