package com.goreecloud.launcher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot

/** Where an own photo sits behind a home. At zoom 1 it just fills the screen; x and y go from one edge of the photo (-1) to the other (1). */
internal data class PhotoPlace(val zoom:Float=1f,val x:Float=0f,val y:Float=0f){
    data class Part(val left:Float,val top:Float,val width:Float,val height:Float)
    fun encode()=String.format(Locale.ROOT,"%.4f,%.4f,%.4f",zoom,x,y)
    /** The part of the photo that is on screen, in pixels of the photo. */
    fun part(photoWidth:Int,photoHeight:Int,width:Int,height:Int):Part{
        val fit=minOf(photoWidth/width.toFloat(),photoHeight/height.toFloat())/zoom;val w=width*fit;val h=height*fit
        return Part((photoWidth-w)*(1+x)/2,(photoHeight-h)*(1+y)/2,w,h)
    }
    /** Move by [pan] pixels and zoom around [focus], both in pixels of the screen. Never shows anything outside the photo. */
    fun moved(pan:Offset,by:Float,focus:Offset,photoWidth:Int,photoHeight:Int,width:Int,height:Int):PhotoPlace{
        if(photoWidth<=0||photoHeight<=0||width<=0||height<=0||!by.isFinite()||!pan.x.isFinite()||!pan.y.isFinite())return this
        val before=part(photoWidth,photoHeight,width,height);val next=(zoom*by).coerceIn(1f,MAX_ZOOM)
        val after=copy(zoom=next).part(photoWidth,photoHeight,width,height);val old=before.width/width;val now=after.width/width
        fun edge(start:Float,at:Float,shift:Float,photo:Float,shown:Float):Float{
            val room=photo-shown;if(room<.5f)return 0f
            return (2*(start+at*old-(at+shift)*now)/room-1).coerceIn(-1f,1f)
        }
        return PhotoPlace(next,edge(before.left,focus.x,pan.x,photoWidth.toFloat(),after.width),edge(before.top,focus.y,pan.y,photoHeight.toFloat(),after.height))
    }
    companion object{
        const val MAX_ZOOM=4f
        fun parse(raw:String?):PhotoPlace{
            val v=raw?.takeIf{it.length<=40}?.split(',')?.map{it.toFloatOrNull()?.takeIf(Float::isFinite)?:return PhotoPlace()}?:return PhotoPlace()
            return if(v.size!=3)PhotoPlace() else PhotoPlace(v[0].coerceIn(1f,MAX_ZOOM),v[1].coerceIn(-1f,1f),v[2].coerceIn(-1f,1f))
        }
    }
}

/** One photo while it is being placed. Nothing is saved until the person chooses it; [fresh] photos wait in a file of their own. */
@Stable internal class PhotoPlacing(val work:Boolean,val fresh:Boolean,val picture:LoadedWallpaper,start:PhotoPlace){
    var place by mutableStateOf(start)
    var apps by mutableStateOf(true)
    var moving by mutableStateOf(false)
    var screen by mutableStateOf(IntSize.Zero)
    fun move(pan:Offset,by:Float,focus:Offset){place=place.moved(pan,by,focus,picture.image.width,picture.image.height,screen.width,screen.height)}
    fun zoomTo(value:Float)=move(Offset.Zero,value/place.zoom,Offset(screen.width/2f,screen.height/2f))
    fun nudge(x:Int,y:Int)=move(Offset(-x*screen.width/10f,-y*screen.height/10f),1f,Offset.Zero)
    val zoomText get()=String.format(Locale.getDefault(),"%.1f×",place.zoom)
}

/** The photo exactly as Home will show it, with the same dimming. */
@Composable internal fun PlacedPhoto(state:PhotoPlacing,dim:Float){
    val image=state.picture.image
    Canvas(Modifier.fillMaxSize().onSizeChanged{state.screen=it}.clipToBounds()){
        val part=state.place.part(image.width,image.height,size.width.toInt().coerceAtLeast(1),size.height.toInt().coerceAtLeast(1));val scale=size.width/part.width
        withTransform({translate(-part.left*scale,-part.top*scale);scale(scale,scale,Offset.Zero)}){drawImage(image)}
        drawRect(Color.Black.copy(alpha=(dim+state.picture.contrastDim).coerceAtMost(.75f)))
    }
}

/** Fingers on the whole screen, and a panel for everything they can do. Home below only shows how it will look. */
@Composable internal fun PhotoPlacementLayer(state:PhotoPlacing,useLabel:String,glyph:@Composable (String,Color)->Unit,cancel:()->Unit,use:()->Unit){
    val ink=HomeSurface.ink("frosted");val teal=Color(0xFF00677A)
    Box(Modifier.fillMaxSize()){
        Box(Modifier.fillMaxSize().semantics{
            contentDescription="Your photo";stateDescription="Zoom "+state.zoomText
            customActions=listOf("left" to (-1 to 0),"right" to (1 to 0),"up" to (0 to -1),"down" to (0 to 1)).map{(name,step)->CustomAccessibilityAction("Look further $name"){state.nudge(step.first,step.second);true}}
        }.pointerInput(state){
            awaitEachGesture{
                awaitFirstDown(requireUnconsumed=false);var travel=0f
                do{
                    val event=awaitPointerEvent();val pan=event.calculatePan();val by=event.calculateZoom()
                    travel+=hypot(pan.x,pan.y)+abs(1-by)*size.width
                    if(travel>viewConfiguration.touchSlop){
                        state.moving=true
                        val at=event.calculateCentroid(useCurrent=false);if(at!=Offset.Unspecified&&(by!=1f||pan!=Offset.Zero))state.move(pan,by,at)
                    }
                    event.changes.forEach{it.consume()}
                }while(event.changes.any{it.pressed})
                state.moving=false
            }
        }){
            if(state.moving)Canvas(Modifier.fillMaxSize()){
                for(i in 1..2){val x=size.width*i/3;val y=size.height*i/3;val line=Color.White.copy(alpha=.38f);drawLine(line,Offset(x,0f),Offset(x,size.height),1.dp.toPx());drawLine(line,Offset(0f,y),Offset(size.width,y),1.dp.toPx())}
            }
        }
        if(state.moving)Text(state.zoomText,Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom=20.dp).homeSurface("frosted",24.dp,state.picture.soft).padding(horizontal=20.dp,vertical=11.dp),color=ink,style=MaterialTheme.typography.titleMedium)
        else MaterialTheme(colorScheme=MaterialTheme.colorScheme.copy(onSurface=ink,onSurfaceVariant=ink,primary=teal,onPrimary=Color.White,outline=ink.copy(alpha=.55f),outlineVariant=ink.copy(alpha=.42f),surfaceContainerHighest=ink.copy(alpha=.22f),secondaryContainer=ink.copy(alpha=.24f)),typography=MaterialTheme.typography){
            CompositionLocalProvider(LocalContentColor provides ink){
                Column(Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(12.dp).widthIn(max=520.dp).fillMaxWidth().homeSurface("frosted",30.dp,state.picture.soft)
                    .pointerInput(Unit){awaitEachGesture{awaitFirstDown(requireUnconsumed=false)}}.verticalScroll(rememberScrollState()).padding(start=18.dp,end=18.dp,top=12.dp,bottom=14.dp)){
                    Row(verticalAlignment=Alignment.CenterVertically){
                        Text("Place your photo",Modifier.weight(1f).semantics{heading()},style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold)
                        IconButton({state.place=PhotoPlace()},Modifier.semantics{contentDescription="Reset position and zoom"},enabled=state.place!=PhotoPlace()){glyph("reset",ink.copy(alpha=if(state.place!=PhotoPlace())1f else .38f))}
                    }
                    Text("Drag to move. Pinch or use the slider to zoom.",style=MaterialTheme.typography.bodySmall)
                    Row(verticalAlignment=Alignment.CenterVertically){
                        IconButton({state.zoomTo(state.place.zoom/1.25f)},Modifier.semantics{contentDescription="Zoom out"}){glyph("zoomout",ink)}
                        Slider(state.place.zoom,{state.zoomTo(it)},Modifier.weight(1f).semantics{contentDescription="Zoom";stateDescription=state.zoomText},valueRange=1f..PhotoPlace.MAX_ZOOM)
                        IconButton({state.zoomTo(state.place.zoom*1.25f)},Modifier.semantics{contentDescription="Zoom in"}){glyph("zoomin",ink)}
                        Text(state.zoomText,Modifier.widthIn(min=38.dp).clearAndSetSemantics{},style=MaterialTheme.typography.labelLarge)
                    }
                    Row(Modifier.fillMaxWidth().heightIn(min=48.dp).toggleable(state.apps,role=Role.Switch){state.apps=it},verticalAlignment=Alignment.CenterVertically){
                        Text("Show my apps",Modifier.weight(1f),style=MaterialTheme.typography.bodyLarge);Switch(state.apps,null)
                    }
                    Row(Modifier.fillMaxWidth().padding(top=6.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        OutlinedButton(cancel,Modifier.weight(1f).heightIn(min=50.dp)){Text("Cancel")}
                        Button(use,Modifier.weight(1.6f).heightIn(min=50.dp)){Text(useLabel)}
                    }
                }
            }
        }
    }
}
