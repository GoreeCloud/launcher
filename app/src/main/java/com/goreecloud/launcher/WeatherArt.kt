package com.goreecloud.launcher

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Original weather drawings. No images, network or location; only the reading already shown. */
internal enum class WeatherScene{CLEAR,NIGHT,PARTLY,PARTLY_NIGHT,CLOUDY,FOG,DRIZZLE,RAIN,SNOW,STORM;
    companion object{
        fun of(code:Int,day:Boolean)=when(code){
            0->if(day)CLEAR else NIGHT
            1,2->if(day)PARTLY else PARTLY_NIGHT
            45,48->FOG
            51,53,55,56,57->DRIZZLE
            61,63,65,66,67,80,81,82->RAIN
            71,73,75,77,85,86->SNOW
            95,96,99->STORM
            else->CLOUDY
        }
    }
    /** Dark enough for white text at every point. */
    val sky:List<Color> get()=when(this){
        CLEAR->listOf(Color(0xFF174E86),Color(0xFF2A73A9))
        NIGHT->listOf(Color(0xFF0E1638),Color(0xFF2A2F66))
        PARTLY->listOf(Color(0xFF20507E),Color(0xFF3F6F94))
        PARTLY_NIGHT->listOf(Color(0xFF121A38),Color(0xFF353C62))
        CLOUDY->listOf(Color(0xFF36434F),Color(0xFF55646F))
        FOG->listOf(Color(0xFF414B52),Color(0xFF5B666C))
        DRIZZLE->listOf(Color(0xFF2B4657),Color(0xFF45667A))
        RAIN->listOf(Color(0xFF1D3346),Color(0xFF365669))
        SNOW->listOf(Color(0xFF3B5470),Color(0xFF56718C))
        STORM->listOf(Color(0xFF1E1B38),Color(0xFF433C63))
    }
}

private val sun=Color(0xFFFFD15C)
private val moon=Color(0xFFF4EBC8)
private val cloud=Color(0xFFF1F6FA)
private val drop=Color(0xFF9AD5FF)
private val bolt=Color(0xFFFFD75E)

private fun DrawScope.puff(center:Offset,width:Float,color:Color){
    val h=width*.52f
    // One outline, so a translucent cloud has no visible seams.
    fun round(c:Offset,r:Float)=Path().apply{addOval(androidx.compose.ui.geometry.Rect(c,r))}
    val base=Path().apply{addRoundRect(androidx.compose.ui.geometry.RoundRect(center.x-width/2,center.y,center.x+width/2,center.y+h*.62f,androidx.compose.ui.geometry.CornerRadius(h*.31f)))}
    val top=Path.combine(PathOperation.Union,round(Offset(center.x-width*.16f,center.y),h*.44f),round(Offset(center.x+width*.19f,center.y+h*.06f),h*.32f))
    drawPath(Path.combine(PathOperation.Union,base,top),color)
}
private fun DrawScope.sunAt(c:Offset,r:Float,turn:Float){
    drawCircle(sun,r,c)
    for(i in 0 until 8){
        val a=(i*PI/4+turn).toFloat()
        drawLine(sun,Offset(c.x+cos(a)*r*1.38f,c.y+sin(a)*r*1.38f),Offset(c.x+cos(a)*r*1.78f,c.y+sin(a)*r*1.78f),r*.24f,StrokeCap.Round)
    }
}
private fun DrawScope.moonAt(c:Offset,r:Float){
    val full=Path().apply{addOval(androidx.compose.ui.geometry.Rect(c,r))}
    val bite=Path().apply{addOval(androidx.compose.ui.geometry.Rect(Offset(c.x+r*.5f,c.y-r*.32f),r*.86f))}
    drawPath(Path.combine(PathOperation.Difference,full,bite),moon)
}

@Composable internal fun WeatherIcon(scene:WeatherScene,modifier:Modifier)=Canvas(modifier.clearAndSetSemantics{}){weatherIcon(scene)}
/** The same drawing for the launcher and for its Android widgets. */
internal fun DrawScope.weatherIcon(scene:WeatherScene){
    val s=size.minDimension
    fun at(x:Float,y:Float)=Offset(s*x,s*y)
    when(scene){
        WeatherScene.CLEAR->sunAt(at(.5f,.5f),s*.24f,0f)
        WeatherScene.NIGHT->{moonAt(at(.46f,.52f),s*.32f);drawCircle(moon,s*.03f,at(.82f,.26f));drawCircle(moon,s*.022f,at(.9f,.5f))}
        WeatherScene.PARTLY->{sunAt(at(.36f,.36f),s*.17f,0f);puff(at(.57f,.58f),s*.72f,cloud)}
        WeatherScene.PARTLY_NIGHT->{moonAt(at(.36f,.34f),s*.24f);puff(at(.57f,.58f),s*.72f,cloud)}
        WeatherScene.CLOUDY->{puff(at(.62f,.36f),s*.56f,cloud.copy(alpha=.55f));puff(at(.46f,.55f),s*.78f,cloud)}
        WeatherScene.FOG->{
            puff(at(.5f,.3f),s*.66f,cloud)
            listOf(.64f to .12f,.76f to .24f,.88f to .16f).forEach{(y,x)->drawLine(cloud.copy(alpha=.85f),at(x,y),at(1f-x*.8f,y),s*.055f,StrokeCap.Round)}
        }
        WeatherScene.DRIZZLE,WeatherScene.RAIN->{
            puff(at(.5f,.32f),s*.78f,cloud)
            val drops=if(scene==WeatherScene.RAIN)listOf(.24f,.42f,.6f,.78f) else listOf(.34f,.64f)
            drops.forEachIndexed{i,x->val y=if(i%2==0).7f else .78f;drawLine(drop,at(x+.03f,y),at(x-.03f,y+.15f),s*.055f,StrokeCap.Round)}
        }
        WeatherScene.SNOW->{puff(at(.5f,.32f),s*.78f,cloud);listOf(.27f to .74f,.5f to .84f,.73f to .74f).forEach{(x,y)->drawCircle(Color.White,s*.05f,at(x,y))}}
        WeatherScene.STORM->{
            puff(at(.5f,.32f),s*.78f,cloud)
            drawPath(Path().apply{moveTo(s*.54f,s*.54f);lineTo(s*.38f,s*.78f);lineTo(s*.5f,s*.78f);lineTo(s*.44f,s*.98f);lineTo(s*.64f,s*.7f);lineTo(s*.52f,s*.7f);close()},bolt)
        }
    }
}

/** A short, bounded effect each time the reading appears, then a still scene: no continuous redraw or battery cost. */
@Composable internal fun WeatherBackdrop(scene:WeatherScene,animate:Boolean,modifier:Modifier){
    val phase=remember(scene){Animatable(if(animate)0f else 1f)}
    LaunchedEffect(scene,animate){if(animate&&phase.value<1f)phase.animateTo(1f,tween(7_000,easing=LinearEasing)) else phase.snapTo(1f)}
    Canvas(modifier.clearAndSetSemantics{}){
        val p=phase.value;val w=size.width;val h=size.height
        drawRect(Brush.linearGradient(scene.sky,Offset.Zero,Offset(w,h)))
        val turn=(p*2*PI).toFloat()
        when(scene){
            WeatherScene.CLEAR->{
                val c=Offset(w*.9f,h*.12f)
                val r=h*(1.5f+.12f*sin(turn*2))
                drawCircle(Brush.radialGradient(listOf(sun.copy(alpha=.26f),sun.copy(alpha=0f)),c,r),r,c)
            }
            WeatherScene.NIGHT,WeatherScene.PARTLY_NIGHT->for(i in 0 until 16){
                val x=w*((i*37%100)/100f);val y=h*((i*53%88+6)/100f)
                drawCircle(Color.White.copy(alpha=.22f+.2f*(1f+sin(turn*3+i))/2f),h*(if(i%4==0).022f else .013f),Offset(x,y))
            }
            WeatherScene.PARTLY->Offset(w*.88f,h*.05f).let{c->drawCircle(Brush.radialGradient(listOf(sun.copy(alpha=.20f),sun.copy(alpha=0f)),c,h*1.3f),h*1.3f,c)}
            else->Unit
        }
        if(scene in setOf(WeatherScene.PARTLY,WeatherScene.PARTLY_NIGHT,WeatherScene.CLOUDY,WeatherScene.STORM)){
            val drift=w*.05f*p
            puff(Offset(w*.3f+drift,h*.72f),h*1.25f,Color.White.copy(alpha=.06f))
            puff(Offset(w*.68f-drift,h*.16f),h*1.05f,Color.White.copy(alpha=.07f))
        }
        if(scene==WeatherScene.FOG)for(i in 0 until 4){
            val shift=w*.06f*sin(turn+i)
            drawRoundRect(Color.White.copy(alpha=.07f),Offset(w*(.04f+.12f*(i%2))+shift,h*(.12f+.22f*i)),Size(w*.8f,h*.1f),androidx.compose.ui.geometry.CornerRadius(h*.05f))
        }
        val falling=when(scene){WeatherScene.DRIZZLE->14;WeatherScene.RAIN->26;WeatherScene.STORM->22;WeatherScene.SNOW->18;else->0}
        for(i in 0 until falling){
            val speed=if(scene==WeatherScene.SNOW)3 else 10
            val y=(((i*61%100)/100f+p*(speed+i%3))%1f)*h*1.2f-h*.1f
            val x=w*((i*41%100)/100f)
            if(scene==WeatherScene.SNOW)drawCircle(Color.White.copy(alpha=.34f),h*(if(i%3==0).034f else .022f),Offset(x+h*.08f*sin(turn*2+i),y))
            else drawLine(Color.White.copy(alpha=.20f),Offset(x,y),Offset(x-h*.06f,y+h*(if(scene==WeatherScene.DRIZZLE).10f else .18f)),h*.016f,StrokeCap.Round)
        }
        if(scene==WeatherScene.STORM&&p<1f){
            // One soft glow, never a strobe.
            val glow=(1f-kotlin.math.abs(p-.3f)/.12f).coerceIn(0f,1f)
            if(glow>0f)drawRect(Color.White.copy(alpha=.10f*glow))
        }
        drawRoundRect(Color.White.copy(alpha=.14f),style=Stroke(1.5f),cornerRadius=androidx.compose.ui.geometry.CornerRadius(18f*density))
    }
}
