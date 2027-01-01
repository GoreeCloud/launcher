package com.goreecloud.launcher

import android.app.AlarmManager
import android.content.Context
import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import kotlinx.coroutines.delay

/** Short facts for GoreeCloud Glance. Everything comes from Android without a permission, or from weather the person turned on. */
internal object GlanceExtras {
    data class Fact(val kind:String,val text:String)
    fun lowBattery(level:Int,charging:Boolean)=!charging&&level in 0..15
    fun soon(alarm:Long?,now:Long)=alarm!=null&&alarm>now&&alarm-now<86_400_000L
    /** The next of sunrise and sunset, or nothing after today's sunset. */
    fun sun(today:GlanceWeather.Today,now:Long):Pair<String,Long>?=listOfNotNull(today.sunrise?.let{"Sunrise" to it*1000},today.sunset?.let{"Sunset" to it*1000}).filter{it.second>now}.minByOrNull{it.second}
    /** The most useful first. A low battery comes before everything else. */
    fun facts(level:Int,charging:Boolean,alarm:Long?,now:Long,today:GlanceWeather.Today?,time:(Long)->String):List<Fact>{
        val battery=if(level in 0..100)Fact("battery",if(charging)"$level% charging" else "$level%") else null
        val low=lowBattery(level,charging)
        return listOfNotNull(battery.takeIf{low},alarm?.takeIf{soon(it,now)}?.let{Fact("alarm",time(it))},today?.rain?.takeIf{it>=10}?.let{Fact("drop","Rain $it%")},
            today?.let{sun(it,now)}?.let{Fact("sun","${it.first} ${time(it.second)}")},battery.takeIf{!low})
    }
    data class Gauge(val kind:String,val value:Int)
    /** Percentages that read faster as a ring than as a sentence. */
    fun gauges(facts:List<Fact>)=facts.filter{it.kind=="battery"||it.kind=="drop"}.mapNotNull{fact->
        Regex("\\d+").find(fact.text)?.value?.toIntOrNull()?.takeIf{it in 0..100}?.let{Gauge(if(fact.kind=="battery"&&it<=15)"low" else fact.kind,it)}}.sortedBy{it.kind=="drop"}
    /** What comes next in time: an alarm before the sun. */
    fun next(facts:List<Fact>)=facts.firstOrNull{it.kind=="alarm"}?:facts.firstOrNull{it.kind=="sun"}
    /** "9:41 AM" is a large 9:41 with a small AM. */
    fun clock(time:String):Pair<String,String>{
        val at=time.indexOfFirst{it.isWhitespace()||it=='\u202f'||it=='\u00a0'}
        if(at<=0)return time to ""
        val (head,tail)=time.substring(0,at) to time.substring(at+1)
        return if(head.any(Char::isDigit))head to tail else tail to head
    }
    /** The widest time of the day in the same format, so the clock keeps one size from 9:59 to 10:00. */
    fun widest(digits:String)=(if(digits.takeWhile(Char::isDigit).length==1)"0" else "")+digits.map{if(it.isDigit())'0' else it}.joinToString("")
    /** How much a line must shrink to fit; never grows. */
    fun fit(room:Float,needed:Float)=if(needed<=0f||room>=needed)1f else (room/needed).coerceAtLeast(.3f)
    fun read(context:Context,now:Long,today:GlanceWeather.Today?):List<Fact>{
        val battery=runCatching{context.getSystemService(BatteryManager::class.java)}.getOrNull()
        val alarm=runCatching{context.getSystemService(AlarmManager::class.java)?.nextAlarmClock?.triggerTime}.getOrNull()
        val format=DateFormat.getTimeFormat(context)
        return facts(battery?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?:-1,battery?.isCharging==true,alarm,now,today){format.format(Date(it))}
    }
}

/** GoreeCloud Glance: time, date, weather and what comes next. One row keeps the short form. Attribution is in Weather settings. */
@Composable
internal fun HomeGlance(evening:()->Float,moves:Boolean,height:Int,weatherEnabled:Boolean,authorized:Boolean,fahrenheit:Boolean,reading:GlanceWeather.Reading?,stale:Boolean,status:String,animate:Boolean,style:String,picture:ImageBitmap?,interaction:Modifier,
    glyph:@Composable (String,Color)->Unit,openClock:()->Unit){
    var now by remember{mutableLongStateOf(System.currentTimeMillis())}
    LaunchedEffect(Unit){while(true){now=System.currentTimeMillis();delay(60_000L-now%60_000L)}}
    val context=LocalContext.current;val locale=LocalConfiguration.current.locales[0]
    val full=height>=132
    fun day(pattern:String)=SimpleDateFormat(DateFormat.getBestDateTimePattern(locale,pattern),locale).format(Date(now))
    val date=day(if(full)"EEEE MMMM d" else "EEE MMM d")
    val time=DateFormat.getTimeFormat(context).format(Date(now))
    val shown=reading?.takeIf{weatherEnabled&&authorized}
    val scene=shown?.let{WeatherScene.of(it.code,it.day)}
    val facts=remember(now,shown){GlanceExtras.read(context,now,shown?.today)}
    val weather=if(!weatherEnabled)"" else if(!authorized)"Set up weather · allow location" else shown?.let{it.temperature(fahrenheit)+", "+it.description()+if(stale)" · cached" else ""}?:status
    val ink=HomeSurface.ink(style);val soft=ink.copy(alpha=.92f);val shadow=HomeSurface.shadow(style)
    fun TextStyle.onCard()=if(shadow!=null)copy(shadow=shadow) else this
    @Composable fun Line(text:String,textStyle:TextStyle,color:Color=ink,weight:FontWeight?=null)=Text(text,style=textStyle.onCard(),color=color,fontWeight=weight,maxLines=1,overflow=TextOverflow.Ellipsis)
    val temperature=shown?.temperature(fahrenheit)
    val condition=shown?.let{it.description().orEmpty()+if(stale)" · cached" else ""}?:if(!authorized)"Set up weather" else status
    val (digits,half)=GlanceExtras.clock(time)
    // Large type grows a little with the system text size, never past its tile.
    val grow=LocalDensity.current.fontScale.coerceAtLeast(1f)
    fun big(size:Float)=(size/grow*minOf(grow,1.15f)).sp
    val measurer=rememberTextMeasurer()
    fun digitStyle(size:Float)=TextStyle(fontSize=big(size),lineHeight=big(size),letterSpacing=(-size*.035f/grow).sp,fontWeight=FontWeight.SemiBold,platformStyle=PlatformTextStyle(includeFontPadding=false))
    fun halfStyle(size:Float)=TextStyle(fontSize=big(size/3),fontWeight=FontWeight.SemiBold)
    @Composable fun Clock(wanted:Float)=BoxWithConstraints{
        val density=LocalDensity.current;val gap=5.dp
        val size=wanted*remember(digits,half,constraints.maxWidth,density,wanted){
            val main=measurer.measure(GlanceExtras.widest(digits),digitStyle(wanted),maxLines=1,softWrap=false).size.width
            val suffix=if(half.isBlank())0f else measurer.measure(half,halfStyle(wanted),maxLines=1,softWrap=false).size.width+with(density){gap.toPx()}
            GlanceExtras.fit(constraints.maxWidth-with(density){2.dp.toPx()},main+suffix)
        }
        Row(Modifier.clip(RoundedCornerShape(14.dp)).clickable(role=Role.Button,onClickLabel="Open clock",onClick=openClock),verticalAlignment=Alignment.Bottom){
            RollingDigits(digits,digitStyle(size).onCard(),ink,moves)
            if(half.isNotBlank())Text(half,style=halfStyle(size).onCard(),color=soft,maxLines=1,softWrap=false,modifier=Modifier.padding(start=gap,bottom=(size/9).dp))
        }
    }
    @Composable fun Weather(modifier:Modifier){
        val scenic=scene!=null&&style=="weather"
        Box(modifier.then(if(scenic)Modifier.clip(RoundedCornerShape(TILE_RADIUS)) else Modifier.homeSurface(style,TILE_RADIUS,picture))){
            if(scenic)WeatherBackdrop(scene!!,animate,Modifier.matchParentSize())
            Row(Modifier.fillMaxSize().padding(horizontal=12.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                if(scene==null)glyph("cloud",ink)
                // White clouds need a sky behind them on the light material.
                else if(style=="frosted")Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(Brush.verticalGradient(scene.sky)),contentAlignment=Alignment.Center){WeatherIcon(scene,Modifier.size(30.dp).rising(evening))}
                else WeatherIcon(scene,Modifier.size(36.dp).rising(evening))
                Column(Modifier.weight(1f)){
                    if(temperature!=null)Text(temperature,style=TextStyle(fontSize=big(26f),lineHeight=big(29f),fontWeight=FontWeight.SemiBold).onCard(),color=ink,maxLines=1)
                    Text(condition,style=(if(temperature!=null)MaterialTheme.typography.labelMedium.copy(letterSpacing=0.sp) else MaterialTheme.typography.labelLarge).onCard(),color=if(temperature!=null)soft else ink,maxLines=if(temperature!=null)1 else 2,overflow=TextOverflow.Ellipsis)
                    if(full)shown?.range(fahrenheit)?.let{Line(it,MaterialTheme.typography.labelMedium,soft)}
                }
            }
        }
    }
    @Composable fun Gauges(modifier:Modifier)=WidgetTile(style,picture,modifier){
        val gauges=GlanceExtras.gauges(facts).take(2)
        Row(Modifier.fillMaxSize().padding(horizontal=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=if(gauges.size==1)Arrangement.spacedBy(8.dp,Alignment.CenterHorizontally) else Arrangement.SpaceEvenly){
            gauges.forEach{gauge->Ring(gauge,ink,HomeSurface.accent(gauge.kind,style),shadow,{HomeMotion.fill(evening())}){glyph(if(gauge.kind=="drop")"drop" else "battery",it)}}
            // One ring alone says what it measures.
            if(gauges.size==1)Line(if(gauges[0].kind=="drop")"Rain" else if(facts.any{it.text.endsWith("charging")})"Charging" else "Battery",MaterialTheme.typography.labelLarge.copy(fontSize=big(14f),letterSpacing=0.sp))
        }
    }
    Box(Modifier.fillMaxWidth().padding(4.dp).height((height-8).coerceAtLeast(48).dp).then(interaction)
        .semantics{contentDescription="GoreeCloud Glance";stateDescription=(listOf(date,time,weather)+facts.map{it.text}).filter{it.isNotBlank()}.joinToString(", ")}){
        val gauges=GlanceExtras.gauges(facts).isNotEmpty()
        fun Modifier.wakes(tile:Int)=posed{HomeMotion.wake(evening(),tile)}
        if(full)Row(Modifier.fillMaxSize(),horizontalArrangement=Arrangement.spacedBy(TILE_GAP)){
            WidgetTile(style,picture,Modifier.weight(1.32f).fillMaxHeight().wakes(0)){
                Column(Modifier.fillMaxSize().padding(horizontal=18.dp,vertical=14.dp),verticalArrangement=Arrangement.SpaceBetween){
                    // The whole date when it fits, a short one instead of a cut one.
                    val dateStyle=MaterialTheme.typography.titleSmall.copy(fontWeight=FontWeight.Medium)
                    BoxWithConstraints{
                        val whole=remember(date,dateStyle,constraints.maxWidth,LocalDensity.current){measurer.measure(date,dateStyle,maxLines=1,softWrap=false).size.width<=constraints.maxWidth}
                        Line(if(whole)date else day("EEE MMM d"),dateStyle,soft,FontWeight.Medium)
                    }
                    Clock(56f)
                    val next=GlanceExtras.next(facts)
                    if(next!=null)Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        glyph(next.kind,HomeSurface.accent(next.kind,style));Line(if(next.kind=="alarm")"Alarm ${next.text}" else next.text,MaterialTheme.typography.labelLarge)
                    }else Spacer(Modifier.height(4.dp))
                }
            }
            if(weatherEnabled||gauges)Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(TILE_GAP)){
                if(weatherEnabled)Weather(Modifier.fillMaxWidth().weight(1.12f).wakes(1))
                if(gauges)Gauges(Modifier.fillMaxWidth().weight(1f).wakes(2))
            }
        }else Row(Modifier.fillMaxSize(),horizontalArrangement=Arrangement.spacedBy(TILE_GAP)){
            WidgetTile(style,picture,Modifier.weight(1.32f).fillMaxHeight().wakes(0)){
                Column(Modifier.fillMaxSize().padding(horizontal=18.dp),verticalArrangement=Arrangement.Center){Clock(30f);Line(date,MaterialTheme.typography.labelLarge,soft)}
            }
            if(weatherEnabled)Weather(Modifier.weight(1f).fillMaxHeight().wakes(1)) else if(gauges)Gauges(Modifier.weight(1f).fillMaxHeight().wakes(1))
        }
    }
}

/** The weather comes up from below its own horizon. */
private fun Modifier.rising(evening:()->Float)=drawWithContent{
    val up=HomeMotion.sunrise(evening())
    if(up>=1f)drawContent() else clipRect{translate(top=(1f-up)*size.height){this@drawWithContent.drawContent()}}
}
/** The time. Only the digits that change roll over, like the numbers of a station clock. */
@Composable private fun RollingDigits(text:String,style:TextStyle,color:Color,moves:Boolean){
    val last=remember{arrayOf(text)}
    val before=remember(text){last[0].also{last[0]=text}}
    val roll=remember(text){Animatable(if(moves&&before!=text&&before.length==text.length)0f else 1f)}
    LaunchedEffect(roll){if(roll.value<1f)roll.animateTo(1f,tween(450,easing=FastOutSlowInEasing))}
    val rolling by remember(roll){derivedStateOf{roll.value<1f}}
    @Composable fun Part(part:String,modifier:Modifier=Modifier)=Text(part,modifier,style=style,color=color,maxLines=1,softWrap=false)
    if(!rolling)Part(text) else{
        val same=text.commonPrefixWith(before)
        Row(Modifier.clearAndSetSemantics{contentDescription=text}){
            if(same.isNotEmpty())Part(same)
            Box(Modifier.clipToBounds()){
                Part(before.drop(same.length),Modifier.graphicsLayer{translationY=-size.height*roll.value;alpha=1f-roll.value*.75f})
                Part(text.drop(same.length),Modifier.graphicsLayer{translationY=size.height*(1f-roll.value);alpha=roll.value})
            }
        }
    }
}

/** A percentage as an open ring, with its value inside and its meaning in the gap. */
@Composable private fun Ring(gauge:GlanceExtras.Gauge,ink:Color,accent:Color,shadow:androidx.compose.ui.graphics.Shadow?,fill:()->Float,glyph:@Composable (Color)->Unit){
    Box(Modifier.size(52.dp),contentAlignment=Alignment.Center){
        Canvas(Modifier.fillMaxSize().padding(3.dp)){
            val stroke=Stroke(5.dp.toPx(),cap=StrokeCap.Round)
            drawArc(ink.copy(alpha=.20f),130f,280f,false,style=stroke)
            if(gauge.value>0)drawArc(accent,130f,280f*gauge.value/100f*fill(),false,style=stroke)
        }
        Text("${gauge.value}",style=TextStyle(fontSize=(15/LocalDensity.current.fontScale.coerceAtLeast(1f)).sp,fontWeight=FontWeight.SemiBold,shadow=shadow),color=ink,maxLines=1)
        Box(Modifier.align(Alignment.BottomCenter).size(15.dp),contentAlignment=Alignment.Center){glyph(accent)}
    }
}
