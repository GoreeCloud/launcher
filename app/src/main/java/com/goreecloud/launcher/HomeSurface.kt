package com.goreecloud.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/** Materials for the built-in Home cards. Every one but transparent keeps text readable over any wallpaper. */
internal object HomeSurface {
    const val GLANCE_KEY="glance_surface"
    const val BRIEF_KEY=WorkSpace.BRIEF+"_surface"
    val glance=linkedMapOf("weather" to "Weather picture","transparent" to "Transparent","frosted" to "Frosted","blur" to "Blur","glass" to "Glass")
    /** One material for all Work widgets. */
    val brief=linkedMapOf("warm" to "Warm glass","glass" to "Glass","frosted" to "Frosted","tinted" to "Tinted","blur" to "Blur","solid" to "Solid")
    fun key(card:String)=if(card in WorkSpace.widgets)BRIEF_KEY else GLANCE_KEY
    fun choices(card:String)=if(card in WorkSpace.widgets)brief else glance
    fun of(raw:Map<String,*>,card:String)=(raw[key(card)] as? String)?.takeIf{it in choices(card)}?:choices(card).keys.first()
    val dark=Color(0xFF101C26)
    /** Styles that show the softened wallpaper through them. */
    val sampled=setOf("blur","frosted","weather","warm")
    fun ink(style:String)=if(style=="frosted")Color(0xFF14222C) else Color.White
    /** The covering colors, top and bottom. The weather picture uses its own scene. */
    fun cover(style:String,picture:Boolean=false):List<Color> =when(style){
        "transparent"->listOf(Color.Transparent,Color.Transparent)
        // With the softened wallpaper behind it a lighter cover is enough.
        "frosted"->if(picture)listOf(Color(0xB8F2F7FA),Color(0xB8DDE8EE)) else listOf(Color(0xEBF6F9FB),Color(0xE0DFE8ED))
        "tinted"->listOf(Color(0xE3205260),Color(0xEB15343F))
        "solid"->listOf(dark,dark)
        "blur"->listOf(dark.copy(alpha=.60f),dark.copy(alpha=.64f))
        "warm"->if(picture)listOf(Color(0x99221E20),Color(0xBD141216)) else listOf(Color(0xD0221E20),Color(0xDB141216))
        "glass"->listOf(dark.copy(alpha=.60f),dark.copy(alpha=.70f))
        // Beside the weather picture the other tiles are clear, dark glass.
        else->if(picture)listOf(dark.copy(alpha=.60f),dark.copy(alpha=.66f)) else listOf(Color(0xD014222C),Color(0xB814222C))
    }
    fun edge(style:String):List<Color> =when(style){
        "transparent"->listOf(Color.Transparent,Color.Transparent)
        "glass"->listOf(Color.White.copy(alpha=.55f),Color.White.copy(alpha=.12f))
        "frosted"->listOf(Color.White,Color.White.copy(alpha=.45f))
        "tinted"->listOf(Color(0xB38EDBE8),Color(0x4068A9B8))
        else->listOf(Color.White.copy(alpha=.26f),Color.White.copy(alpha=.10f))
    }
    /** Colors that carry a meaning: enough, water, sun, waiting. Darker on the light material so they stay readable. */
    fun accent(kind:String,style:String):Color{
        val light=style=="frosted"
        return when(kind){
            "battery"->if(light)Color(0xFF16733A) else Color(0xFF7BE8A0)
            "low"->if(light)Color(0xFFB3261E) else Color(0xFFFF9C92)
            "drop"->if(light)Color(0xFF0F5FA3) else Color(0xFF86CBFF)
            "sun","alarm"->if(light)Color(0xFF8A5200) else Color(0xFFFFD07A)
            "waiting"->if(light)Color(0xFF9A3412) else Color(0xFFFFB787)
            else->ink(style)
        }
    }
    /** Text without a surface needs its own contrast. */
    fun shadow(style:String)=if(style=="transparent")Shadow(Color.Black.copy(alpha=.85f),Offset(0f,1.5f),6f) else null
}

/** [picture] is a very small copy of the launcher wallpaper. Stretched over the screen it is a live-looking blur without a capture. */
@Composable internal fun Modifier.homeSurface(style:String,radius:Dp,picture:ImageBitmap?):Modifier{
    val shape=RoundedCornerShape(radius)
    val sampled=if(style in HomeSurface.sampled)Modifier.sampledWallpaper(shape,picture) else Modifier
    return then(sampled).clip(shape).background(Brush.verticalGradient(HomeSurface.cover(style,picture!=null))).border(1.dp,Brush.verticalGradient(HomeSurface.edge(style)),shape)
}
/** The part of the softened wallpaper that lies behind this item. */
@Composable internal fun Modifier.sampledWallpaper(shape:androidx.compose.ui.graphics.Shape,picture:ImageBitmap?):Modifier{
    val view=LocalView.current
    var at by remember{mutableStateOf(Offset.Zero)}
    return if(picture==null)this else onGloballyPositioned{at=it.positionInWindow()}.clip(shape).drawBehind{
        val w=view.rootView.width.toFloat();val h=view.rootView.height.toFloat()
        val scale=maxOf(w/picture.width,h/picture.height);val iw=picture.width*scale;val ih=picture.height*scale
        drawImage(picture,dstOffset=IntOffset(((w-iw)/2-at.x).toInt(),((h-ih)/2-at.y).toInt()),dstSize=IntSize(iw.toInt(),ih.toInt()),filterQuality=FilterQuality.High)
    }
}
/** One rounded piece of a built-in widget. A widget is a few of these side by side instead of one box. */
@Composable internal fun WidgetTile(style:String,picture:ImageBitmap?,modifier:Modifier,content:@Composable androidx.compose.foundation.layout.BoxScope.()->Unit)=
    androidx.compose.foundation.layout.Box(modifier.homeSurface(style,TILE_RADIUS,picture),content=content)
internal val TILE_RADIUS=28.dp
internal val TILE_GAP=8.dp
/** Names on Home stand on the bare wallpaper. A wide, soft shadow keeps them readable on bright sand without darkening the whole picture. */
internal val HOME_TEXT_SHADOW=Shadow(Color.Black.copy(alpha=.9f),Offset(0f,1.5f),7f)
