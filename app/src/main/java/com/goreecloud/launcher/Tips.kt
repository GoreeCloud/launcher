package com.goreecloud.launcher

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.hypot

/** How visible the icons and the dock are while a tip needs the space. Glance and widgets keep a little more. */
internal val LocalTipFade=compositionLocalOf{1f}

/** Light in the colors of the app icon; for Work the colors of its midnight wallpapers. */
private class TipLight(val scrim:Color,val tail:Color,val middle:Color,val head:Color,val edge:Color){
    companion object{
        val PERSONAL=TipLight(Color(0xFF1C0F3C),Color(0xFFFF7C7C),Color(0xFFFFB45E),Color(0xFFFFE3A6),Color(0xFFFFE9BE))
        val WORK=TipLight(Color(0xFF040A24),Color(0xFF6B63FF),Color(0xFF3FD6F2),Color(0xFFD9F7FF),Color(0xFFBDF2FF))
    }
}
private object TipColors{
    /** Color between three stops, 0 to 1. */
    fun along(a:Color,b:Color,c:Color,t:Float)=if(t<.5f)lerp(a,b,t*2) else lerp(b,c,t*2-1)
}
/** One tip on the real screen. [from] and [to] are places of real icons, in the coordinates of this layer. */
internal data class TipScene(val tip:Tip,val title:String,val detail:String,val doIt:String?,val step:Pair<Int,Int>?,val from:Rect?=null,val to:Rect?=null,val iconSize:Dp=48.dp)

/** Shows the gesture as light on Home. The person does it for real: the same gesture opens the same screen, and only then the tip is over. */
@Composable internal fun TipLayer(scene:TipScene,icon:ImageBitmap?,reducedMotion:Boolean,act:()->Unit,skip:()->Unit){
    val light=if(scene.tip==Tip.WORK)TipLight.WORK else TipLight.PERSONAL
    val shown=remember(scene.tip){Animatable(if(reducedMotion)1f else 0f)}
    LaunchedEffect(scene.tip){shown.animateTo(1f,tween(420))}
    val time=if(reducedMotion)null else rememberInfiniteTransition(label="tip").animateFloat(0f,1f,infiniteRepeatable(tween(2300,easing=LinearEasing),RepeatMode.Restart),label="light")
    val currentAct by rememberUpdatedState(act)
    val rtl=LocalLayoutDirection.current==LayoutDirection.Rtl
    BoxWithConstraints(Modifier.fillMaxSize().graphicsLayer{alpha=shown.value}.semantics{paneTitle="Tip"}
        .background(Brush.verticalGradient(0f to light.scrim.copy(alpha=.66f),.48f to light.scrim.copy(alpha=if(scene.from!=null).66f else .48f),1f to light.scrim.copy(alpha=.72f)))
        .pointerInput(scene.tip,scene.from,rtl){
            awaitEachGesture{
                val down=awaitFirstDown();down.consume()
                val reach=70.dp.toPx();var done=false
                val held=scene.tip==Tip.EDIT||scene.tip==Tip.ICON&&scene.from?.inflate(18.dp.toPx())?.contains(down.position)==true
                fun check(at:Offset):Boolean{val d=at-down.position
                    return when(scene.tip){
                        Tip.APPS->d.y< -reach&&abs(d.y)>abs(d.x)
                        Tip.SEARCH->d.y>reach&&abs(d.y)>abs(d.x)
                        Tip.WORK->(if(rtl)d.x else -d.x)>reach&&abs(d.x)>abs(d.y)
                        else->false
                    }
                }
                suspend fun AwaitPointerEventScope.follow(){while(true){
                    val change=awaitPointerEvent().changes.firstOrNull{it.id==down.id}?:return
                    if(!done&&check(change.position)){done=true;currentAct()}
                    val left=hypot(change.position.x-down.position.x,change.position.y-down.position.y)>viewConfiguration.touchSlop
                    change.consume();if(!change.pressed||held&&left)return
                }}
                if(!held)follow()
                else if(withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis){follow()}==null)currentAct()
            }
        }){
        val density=LocalDensity.current;val w=maxWidth;val h=maxHeight
        fun Float.toDpHere()=with(density){this@toDpHere.toDp()}
        val target=scene.from
        val below=target!=null&&target.top.toDpHere()<h*.42f
        // Words stand beside the light and grow away from it, so large text never covers it.
        val words:@Composable ()->Unit={TipWords(scene,act)}
        when{
            target!=null&&below->Box(Modifier.offset(y=target.bottom.toDpHere()+64.dp).fillMaxWidth(),contentAlignment=Alignment.TopCenter){words()}
            target!=null->Box(Modifier.fillMaxWidth().height((target.top.toDpHere()-66.dp).coerceAtLeast(80.dp)),contentAlignment=Alignment.BottomCenter){words()}
            scene.tip==Tip.SEARCH->Box(Modifier.offset(y=h*.61f).fillMaxWidth(),contentAlignment=Alignment.TopCenter){words()}
            else->Box(Modifier.fillMaxWidth().height(h*.455f),contentAlignment=Alignment.BottomCenter){words()}
        }
        Canvas(Modifier.fillMaxSize()){
            val t=time?.value?:.62f
            // Grows, rests, fades; then a short pause before it starts again.
            val grown=(t/.46f).coerceAtMost(1f).let{it*it*(3-2*it)}
            val fade=if(time==null)1f else if(t<.68f)(t/.06f).coerceAtMost(1f) else (1f-(t-.68f)/.18f).coerceAtLeast(0f)
            val x=size.width/2;val bend=14.dp.toPx()
            when(scene.tip){
                Tip.APPS->trail(light,Offset(x,size.height*.80f),Offset(x,size.height*.505f),Offset(bend,0f),grown,fade)
                Tip.SEARCH->trail(light,Offset(x,size.height*.29f),Offset(x,size.height*.555f),Offset(bend,0f),grown,fade)
                Tip.WORK->{val a=size.width*.85f;val b=size.width*.20f;val y=size.height*.515f;trail(light,Offset(if(rtl)size.width-a else a,y),Offset(if(rtl)size.width-b else b,y),Offset(0f,bend),grown,fade)}
                Tip.EDIT->hold(light,Offset(x,size.height*.56f),if(time==null).5f else t)
                Tip.ICON->if(target!=null)ring(light,target,if(time==null)1f else .72f+.28f*(1f-abs(2*t-1f)),below)
                Tip.FOLDER->if(target!=null&&scene.to!=null){ring(light,scene.to,.8f,null);trail(light,target.center,scene.to.center,Offset(0f,bend*.6f),grown,fade)}
            }
        }
        // The real picture of the icon stands out from the darkened Home.
        if(scene.tip==Tip.ICON&&target!=null&&icon!=null)Image(icon,null,Modifier.offset(target.center.x.toDpHere()-scene.iconSize/2,target.center.y.toDpHere()-scene.iconSize/2).size(scene.iconSize))
        Row(Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(horizontal=24.dp,vertical=16.dp).fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            Row(Modifier.weight(1f).semantics{scene.step?.let{(at,all)->contentDescription="Tip ${at+1} of $all"}},horizontalArrangement=Arrangement.spacedBy(6.dp)){
                scene.step?.takeIf{it.second>1}?.let{(at,all)->repeat(all){i->Box(Modifier.size(if(i==at)18.dp else 6.dp,6.dp).background(Color.White.copy(alpha=if(i==at)1f else .4f),CircleShape))}}
            }
            Box(Modifier.heightIn(min=48.dp).clip(CircleShape).background(Color.White.copy(alpha=.16f)).border(1.dp,Color.White.copy(alpha=.34f),CircleShape).clickable(role=Role.Button,onClick=skip).padding(horizontal=20.dp),contentAlignment=Alignment.Center){
                Text(if(scene.step!=null)"Skip tips" else "Got it",color=Color.White,style=MaterialTheme.typography.labelLarge,fontWeight=FontWeight.SemiBold)
            }
        }
    }
}
@Composable private fun TipWords(scene:TipScene,act:()->Unit){
    // The heading is large already; it grows less than running text.
    val scale=LocalDensity.current.fontScale;val soft=Shadow(Color(0x801A0F3A),Offset(0f,1f),14f)
    Column(Modifier.widthIn(max=440.dp).padding(horizontal=28.dp).semantics(mergeDescendants=true){
        liveRegion=LiveRegionMode.Polite;heading()
        scene.doIt?.let{label->onClick(label){act();true}}
    },horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(9.dp)){
        val size=29f*(scale.coerceAtMost(1.3f)/scale)
        Text(scene.title,color=Color.White,textAlign=TextAlign.Center,style=TextStyle(fontSize=size.sp,lineHeight=(size*1.2f).sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.3).sp,shadow=soft))
        Text(scene.detail,color=Color.White.copy(alpha=.95f),textAlign=TextAlign.Center,style=TextStyle(fontSize=16.sp,lineHeight=23.sp,shadow=soft))
    }
}
/** The light is a row of plain dots that grow and brighten toward the finger. A gradient along a path would be shorter to write, but it crashes the
 * software graphics of some emulators, and this looks the same. */
private fun DrawScope.trail(light:TipLight,from:Offset,to:Offset,bend:Offset,grown:Float,fade:Float){
    if(fade<=0f)return
    val end=grown.coerceIn(0f,1f);val a=from+(to-from)/3f-bend;val b=from+(to-from)*(2/3f)+bend
    fun at(t:Float):Offset{val u=1-t;return from*(u*u*u)+a*(3*u*u*t)+b*(3*u*t*t)+to*(t*t*t)}
    val count=((to-from).getDistance()*end/1.6f.dp.toPx()).toInt().coerceIn(1,220)
    for(i in 0 until count){
        val q=i/count.toFloat();val color=TipColors.along(light.tail,light.middle,light.head,q);val strength=(q/.35f).coerceAtMost(1f)*fade;val place=at(q*end)
        // Wide, faint dots overlap into a glow; the bright core lies on top.
        drawCircle(color.copy(alpha=.035f*strength),13.dp.toPx(),place)
        drawCircle(color.copy(alpha=.055f*strength),8.dp.toPx(),place)
    }
    for(i in 0 until count){val q=i/count.toFloat();drawCircle(TipColors.along(light.tail,light.middle,light.head,q).copy(alpha=(q/.35f).coerceAtMost(1f)*fade),3.5f.dp.toPx(),at(q*end))}
    dot(light,at(end),fade)
}
private fun DrawScope.dot(light:TipLight,at:Offset,fade:Float){
    for(ring in 12 downTo 1){val q=ring/12f;drawCircle(TipColors.along(light.edge,light.edge,light.middle,q).copy(alpha=.115f*(1f-q*.55f)*fade),(8+28*q).dp.toPx(),at)}
    drawCircle(Color.White.copy(alpha=fade),10.5f.dp.toPx(),at)
}
/** A finger that stays: the light rests while rings leave it. */
private fun DrawScope.hold(light:TipLight,at:Offset,t:Float){
    for(shift in listOf(0f,.5f)){val p=(t+shift)%1f;drawCircle(light.middle.copy(alpha=(1f-p)*.55f),(16+58*p).dp.toPx(),at,style=Stroke(2.5f.dp.toPx()))}
    dot(light,at,1f)
}
private fun DrawScope.ring(light:TipLight,place:Rect,strength:Float,below:Boolean?){
    val side=60.dp.toPx();val box=Rect(place.center-Offset(side/2,side/2),Size(side,side));val r=CornerRadius(19.dp.toPx())
    for((width,alpha) in listOf(26f to .06f,18f to .10f,11f to .20f))drawRoundRect(light.middle.copy(alpha=alpha*strength),box.topLeft,box.size,r,style=Stroke(width.dp.toPx()))
    drawRoundRect(light.head.copy(alpha=strength),box.topLeft,box.size,r,style=Stroke(3.5f.dp.toPx()))
    if(below==null)return
    val a=Offset(box.center.x,if(below)box.bottom+7.dp.toPx() else box.top-7.dp.toPx());val b=a+Offset(0f,(if(below)36 else -36).dp.toPx())
    drawLine(light.head,a,b,2.4f.dp.toPx(),StrokeCap.Round);drawCircle(light.head,4.dp.toPx(),b)
}

/** The hint inside Universal Search. It belongs to the result above it and is not a box of its own. */
@Composable internal fun SearchTip(tryIt:()->Unit,seen:()->Unit){
    val scheme=MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(start=8.dp,top=6.dp,bottom=2.dp).heightIn(min=96.dp),horizontalArrangement=Arrangement.spacedBy(14.dp)){
        Box(Modifier.padding(vertical=4.dp).width(3.dp).height(88.dp).background(Brush.verticalGradient(listOf(Color(0xFFFFB45E),Color(0xFFEA5B97))),CircleShape))
        Column(Modifier.weight(1f)){
            Text("Search can calculate",style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.SemiBold)
            Text("Units work too. Try “5 miles in km”.",style=MaterialTheme.typography.bodyMedium,color=scheme.onSurfaceVariant)
            Row(Modifier.offset(x=(-12).dp)){TextButton(tryIt){Text("Try it")};TextButton(seen){Text("Got it",color=scheme.onSurfaceVariant)}}
        }
    }
}

internal data class TipRow(val glyph:String,val title:String,val detail:String,val button:String="Show me",val action:()->Unit)
/** All tips to see again, each on the real screen. */
@Composable internal fun TipsPage(rows:List<TipRow>,on:Boolean,change:(Boolean)->Unit,close:()->Unit,glyph:@Composable (String,Color,Dp)->Unit){
    androidx.activity.compose.BackHandler(onBack=close)
    val scheme=MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())){
        Row(Modifier.fillMaxWidth().padding(vertical=4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
            IconButton(close,Modifier.semantics{contentDescription="Back from tips"}){glyph("back",scheme.onSurface,24.dp)}
            Column{Text("Tips",Modifier.semantics{heading()},style=MaterialTheme.typography.headlineSmall);Text("Each one shows itself on the real screen",style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)}
        }
        Column(Modifier.padding(start=8.dp,end=4.dp,top=8.dp)){
            rows.forEachIndexed{index,row->
                if(index>0)HorizontalDivider(color=scheme.outlineVariant.copy(alpha=.6f))
                Row(Modifier.fillMaxWidth().heightIn(min=66.dp).clip(RoundedCornerShape(14.dp)).clickable(role=Role.Button,onClickLabel=row.button,onClick=row.action).padding(horizontal=4.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
                    Box(Modifier.size(36.dp).graphicsLayer{compositingStrategy=CompositingStrategy.Offscreen}.drawWithContent{drawContent();drawRect(Brush.verticalGradient(listOf(Color(0xFFF0903A),Color(0xFFD9467F))),blendMode=BlendMode.SrcAtop)},contentAlignment=Alignment.Center){glyph(row.glyph,Color.Black,29.dp)}
                    Column(Modifier.weight(1f)){Text(row.title,style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.SemiBold);Text(row.detail,style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)}
                    Text(row.button,style=MaterialTheme.typography.labelLarge,color=scheme.primary)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top=22.dp,bottom=12.dp).heightIn(min=60.dp).clip(RoundedCornerShape(14.dp)).toggleable(on,role=Role.Switch,onValueChange=change).padding(horizontal=4.dp),verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f)){Text("Show tips when they help",style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.SemiBold);Text(if(on)"On. Each appears only once." else "Off",style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)}
                Switch(on,null)
            }
        }
    }
}
