package com.goreecloud.launcher

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin

/** The launcher's own movements: tiles on evening water, windows that light up, doors that open.
 * Every function takes milliseconds since the movement began and settles exactly at rest.
 * Movements only change how something is drawn, never where it is, so taps, drags and screen readers are not disturbed. */
internal object HomeMotion {
    const val ICONS="icon_motion"
    const val WIDGETS="widget_motion"
    const val LIGHTS_MS=1600f
    const val TAP_MS=1000f
    const val LAND_MS=2250f
    const val SINK_MS=2000f
    const val DOOR_MS=2100f
    const val SHUT_MS=520f

    /** How one item is drawn right now. [x], [y] are in dp; [glow] is the light behind it. */
    data class Pose(val x:Float=0f,val y:Float=0f,val scale:Float=1f,val turn:Float=0f,val alpha:Float=1f,val glow:Float=0f)
    val REST=Pose()

    fun part(ms:Float,from:Float,length:Float)=((ms-from)/length).coerceIn(0f,1f)
    fun mix(a:Float,b:Float,t:Float)=a+(b-a)*t
    fun out(x:Float)=1f-(1f-x)*(1f-x)*(1f-x)
    fun inOut(x:Float)=if(x<.5f)4f*x*x*x else 1f-(-2f*x+2f).let{it*it*it}/2f
    /** Runs a little past its goal and comes back. */
    fun settle(x:Float,calm:Float=5f,wave:Float=8f)=if(x<=0f)0f else if(x>=1f)1f else 1f-exp(-calm*x)*cos(wave*x)

    /** When a window of the street lights up: the dock first, then the rows from the bottom to the top. */
    fun lightDelay(row:Int,rows:Int,column:Int)=180f+(rows-1-row).coerceAtLeast(0)*minOf(150f,420f/(rows-1).coerceAtLeast(1))+column.coerceIn(0,6)*30f+(row*3+column)*37%3*18f
    fun dockDelay(slot:Int)=slot.coerceIn(0,9)*35f
    fun light(ms:Float,delay:Float):Pose{
        if(ms>=LIGHTS_MS)return REST
        val rise=part(ms,delay,460f);val glow=part(ms,delay,750f)
        return Pose(y=mix(26f,0f,out(rise)),scale=mix(.72f,1f,settle(rise)),alpha=(rise*2.4f).coerceIn(0f,1f),glow=if(glow>0f&&glow<1f)sin(PI.toFloat()*glow)*.95f else 0f)
    }
    /** The tiles of a widget rise one after the other. */
    fun wake(ms:Float,tile:Int):Pose{
        val q=part(ms,tile*90f,500f)
        return if(q>=1f)REST else Pose(y=mix(18f,0f,out(q)),alpha=(q*2f).coerceIn(0f,1f))
    }
    /** The sun climbs over the horizon, and the ring of the battery fills. */
    fun sunrise(ms:Float)=out(part(ms,350f,1100f))
    fun fill(ms:Float)=out(part(ms,450f,1000f))
    /** A tapped tile dips into the water and comes up again. */
    fun dip(ms:Float):Pose{
        val down=part(ms,0f,130f)*(1f-out(part(ms,170f,300f)))
        return if(down<=0f)REST else Pose(y=5f*down,scale=1f-.13f*down)
    }
    fun ring(ms:Float,from:Float,length:Float)=part(ms,from,length)
    /** A new app falls onto the water and bobs. */
    const val TOUCH=420f
    fun land(ms:Float):Pose{
        if(ms>=LAND_MS)return REST
        val fall=part(ms,0f,TOUCH);val after=(ms-TOUCH)/1000f
        return if(after<0f)Pose(y=mix(-150f,6f,fall*fall),turn=mix(-9f,0f,out(fall)),alpha=(fall*4f).coerceIn(0f,1f))
        else Pose(y=6f*exp(-5f*after)*cos(13f*after),glow=(1f-part(ms,TOUCH,700f))*.7f)
    }
    /** Its neighbors, [far] cells away, bob once. */
    fun bob(ms:Float,far:Float):Float{
        if(far<=0f||far>1.6f||ms>=LAND_MS)return 0f
        val after=(ms-TOUCH-40f-far*40f)/1000f
        return if(after<=0f)0f else (if(far<=1f)-7f else -4f)*exp(-4.2f*after)*sin(12f*after)
    }
    /** A removed tile sinks and its light goes out. */
    fun sink(ms:Float):Pose{
        val down=part(ms,0f,600f)
        return Pose(y=30f*down*down,scale=1f-.28f*down,alpha=1f-part(ms,250f,350f))
    }
    /** While Home is edited, the tiles float gently. Neighbors never move together. */
    fun float(ms:Float,seed:Int):Pose{
        val s=ms/1000f;val in_=out(part(ms,0f,500f))
        return Pose(y=in_*2.4f*sin(s*3.1f+seed*1.7f),turn=in_*1.2f*sin(s*2.5f+seed*2.3f))
    }
    /** How far the door of a widget is open, after the line of light went around it. */
    fun open(ms:Float)=inOut(part(ms,700f,600f))
    fun line(ms:Float)=inOut(part(ms,0f,750f))
    fun lineAlpha(ms:Float)=1f-part(ms,1150f,400f)
    fun shut(ms:Float)=1f-inOut(part(ms,0f,500f))
    /** Point on the outline of a rounded box, clockwise from its top left corner. */
    fun outline(w:Float,h:Float,radius:Float,share:Float):Pair<Float,Float>{
        val r=radius.coerceIn(0f,minOf(w,h)/2);val arc=(PI/2).toFloat()*r
        var left=share.coerceIn(0f,1f)*(2*(w+h-4*r)+4*arc)
        fun turn(cx:Float,cy:Float,from:Float):Pair<Float,Float>{val a=from+if(r>0f)left/r else 0f;return cx+r*cos(a) to cy+r*sin(a)}
        val up=-(PI/2).toFloat()
        if(left<=w-2*r)return r+left to 0f;left-=w-2*r
        if(left<=arc)return turn(w-r,r,up);left-=arc
        if(left<=h-2*r)return w to r+left;left-=h-2*r
        if(left<=arc)return turn(w-r,h-r,0f);left-=arc
        if(left<=w-2*r)return w-r-left to h;left-=w-2*r
        if(left<=arc)return turn(r,h-r,(PI/2).toFloat());left-=arc
        if(left<=h-2*r)return 0f to h-r-left;left-=h-2*r
        return turn(r,r,PI.toFloat())
    }

    /** What changed on one page: one item that came, or one that went. Several at once mean another layout, which simply appears. */
    data class News(val came:String?=null,val went:String?=null)
    fun news(before:Set<String>?,now:Set<String>):News{
        if(before==null)return News()
        val came=now-before;val went=before-now
        return if(came.size==1&&went.isEmpty())News(came=came.first()) else if(went.size==1&&came.isEmpty())News(went=went.first()) else News()
    }
    private val amber=Color(0xFFFFC27A)
    private val rose=Color(0xFFFF8FA8)
    private val violet=Color(0xFFA79BFF)
    fun evening(share:Float)=if(share<.5f)lerp(amber,rose,share*2f) else lerp(rose,violet,share*2f-1f)
    val lamp=Color(0xFFFFC98A)
}

/** Draws an item in the pose of this moment. Layout, touch and screen readers keep the resting place. */
internal fun Modifier.posed(pose:()->HomeMotion.Pose)=graphicsLayer{
    // Never fully transparent, because Android would then hide the item from screen readers.
    alpha=pose().alpha.coerceAtLeast(.01f)
    // The light and a falling tile reach past the tile's own box.
    compositingStrategy=CompositingStrategy.ModulateAlpha
}.drawWithContent{
    val p=pose()
    if(p==HomeMotion.REST)drawContent() else{
        if(p.glow>0f){
            val radius=54.dp.toPx();val middle=Offset(size.width/2,size.height*.42f+p.y.dp.toPx())
            drawCircle(Brush.radialGradient(0f to HomeMotion.lamp.copy(alpha=p.glow*.85f),.45f to HomeMotion.lamp.copy(alpha=p.glow*.32f),1f to Color.Transparent,center=middle,radius=radius),radius,middle)
        }
        val x=p.x.dp.toPx();val y=p.y.dp.toPx()
        withTransform({translate(x,y);rotate(p.turn);scale(p.scale,p.scale)}){this@drawWithContent.drawContent()}
    }
}
/** Rings on the water under a tile. [spread] is how far they run, in dp. */
internal fun Modifier.rings(share:()->Float,spread:Float=62f,start:Float=26f)=drawBehind{
    val t=share();if(t<=0f||t>=1f)return@drawBehind
    listOf(0f,.16f,.32f).forEachIndexed{i,wait->
        val q=((t-wait)/(1f-wait)).coerceIn(0f,1f)
        if(q>0f){
            val r=(start+q*spread).dp.toPx();val middle=Offset(size.width/2,size.height*.5f+22.dp.toPx())
            drawOval(HomeMotion.evening(i/2f).copy(alpha=(1f-q)*(.9f-i*.22f)),Offset(middle.x-r,middle.y-r*.36f),Size(r*2,r*.72f),style=Stroke(HomeMotion.mix(3f,.6f,q).dp.toPx()))
        }
    }
}
/** A widget comes in: a line of light walks around its place, then it opens like a door. */
internal fun Modifier.door(ms:()->Float,radius:Float=24f)=graphicsLayer{}.drawWithContent{
    val t=ms()
    if(t>=HomeMotion.DOOR_MS){drawContent();return@drawWithContent}
    doorway(HomeMotion.open(t),radius){this@drawWithContent.drawContent()}
    val line=HomeMotion.line(t);val light=HomeMotion.lineAlpha(t)
    if(line>0f&&light>0f){
        val steps=(line*96).toInt().coerceAtLeast(1);val r=radius.dp.toPx();var from=HomeMotion.outline(size.width,size.height,r,0f)
        for(i in 1..steps){
            val to=HomeMotion.outline(size.width,size.height,r,line*i/steps);val color=HomeMotion.evening((to.first/size.width).coerceIn(0f,1f))
            drawLine(color.copy(alpha=.26f*light),Offset(from.first,from.second),Offset(to.first,to.second),9.dp.toPx(),StrokeCap.Butt)
            drawLine(color.copy(alpha=light),Offset(from.first,from.second),Offset(to.first,to.second),3.dp.toPx(),StrokeCap.Round)
            from=to
        }
    }
}
/** A widget goes: the door closes and its light goes out. */
internal fun Modifier.shutting(ms:()->Float,radius:Float=24f)=graphicsLayer{alpha=(HomeMotion.shut(ms())*2.5f).coerceIn(0f,1f)}.drawWithContent{
    val o=HomeMotion.shut(ms())
    doorway(o,radius){this@drawWithContent.drawContent();drawRect(Color.Black.copy(alpha=.4f*(1f-o)))}
}
private inline fun DrawScope.doorway(open:Float,radius:Float,content:DrawScope.()->Unit){
    if(open<=0f)return
    val half=size.width/2*(1f-open)
    clipPath(Path().apply{addRoundRect(RoundRect(half,0f,size.width-half,size.height,CornerRadius(radius.dp.toPx())))}){content()}
}

/** Runs one movement when [go] is true. Until then it waits at its beginning; without motion it is always at rest. */
@Composable internal fun movement(key:Any?,starts:Boolean,go:Boolean,length:Float):()->Float{
    val clock=remember(key){Animatable(if(starts)0f else length)}
    LaunchedEffect(clock,go){if(go&&clock.value<length)clock.animateTo(length,tween(((length-clock.value)).toInt().coerceAtLeast(1),easing=LinearEasing))}
    return remember(clock){{clock.value}}
}
/** Milliseconds since the edit mode of Home began, or nothing while Home is at rest. */
@Composable internal fun floating(on:Boolean):State<Float>{
    val time=remember{mutableFloatStateOf(0f)}
    LaunchedEffect(on){time.floatValue=0f;if(on){val start=withFrameMillis{it};while(true)withFrameMillis{time.floatValue=(it-start).toFloat()}}}
    return time
}
/** Distance between two cells, for the neighbors of a landing app. */
internal fun cellsApart(a:HomeGrid.Span,b:HomeGrid.Span)=hypot((a.row-b.row).toFloat(),(a.col-b.col).toFloat()).let{if(abs(it)<.01f)0f else it}
