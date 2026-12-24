package com.goreecloud.launcher

import android.app.AlarmManager
import android.content.Context
import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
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
    fun read(context:Context,now:Long,today:GlanceWeather.Today?):List<Fact>{
        val battery=runCatching{context.getSystemService(BatteryManager::class.java)}.getOrNull()
        val alarm=runCatching{context.getSystemService(AlarmManager::class.java)?.nextAlarmClock?.triggerTime}.getOrNull()
        val format=DateFormat.getTimeFormat(context)
        return facts(battery?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?:-1,battery?.isCharging==true,alarm,now,today){format.format(Date(it))}
    }
}

/** GoreeCloud Glance: time, date, weather and what comes next. One row keeps the short form. Attribution is in Weather settings. */
@Composable
internal fun HomeGlance(height:Int,weatherEnabled:Boolean,authorized:Boolean,fahrenheit:Boolean,reading:GlanceWeather.Reading?,stale:Boolean,status:String,animate:Boolean,style:String,picture:ImageBitmap?,interaction:Modifier,
    glyph:@Composable (String,Color)->Unit,openClock:()->Unit){
    var now by remember{mutableLongStateOf(System.currentTimeMillis())}
    LaunchedEffect(Unit){while(true){now=System.currentTimeMillis();delay(60_000L-now%60_000L)}}
    val context=LocalContext.current;val locale=LocalConfiguration.current.locales[0]
    val full=height>=132
    val date=SimpleDateFormat(DateFormat.getBestDateTimePattern(locale,if(full)"EEEE MMMM d" else "EEE MMM d"),locale).format(Date(now))
    val time=DateFormat.getTimeFormat(context).format(Date(now))
    val shown=reading?.takeIf{weatherEnabled&&authorized}
    val scene=shown?.let{WeatherScene.of(it.code,it.day)}
    val facts=remember(now,shown){GlanceExtras.read(context,now,shown?.today)}
    val weather=if(!weatherEnabled)"" else if(!authorized)"Set up weather · allow location" else shown?.let{it.temperature(fahrenheit)+", "+it.description()+if(stale)" · cached" else ""}?:status
    val ink=HomeSurface.ink(style);val soft=ink.copy(alpha=.92f);val shadow=HomeSurface.shadow(style)
    fun TextStyle.onCard()=if(shadow!=null)copy(shadow=shadow) else this
    @Composable fun Line(text:String,textStyle:TextStyle,color:Color=ink,weight:FontWeight?=null)=Text(text,style=textStyle.onCard(),color=color,fontWeight=weight,maxLines=1,overflow=TextOverflow.Ellipsis)
    val temperature=shown?.temperature(fahrenheit)?:"Weather"
    val condition=shown?.let{it.description().orEmpty()+if(stale)" · cached" else ""}?:if(!authorized)"Set up" else status
    Surface(Modifier.fillMaxWidth().padding(4.dp).height((height-8).coerceAtLeast(48).dp).then(interaction)
        .semantics{contentDescription="GoreeCloud Glance";stateDescription=(listOf(date,time,weather)+facts.map{it.text}).filter{it.isNotBlank()}.joinToString(", ")},
        shape=RoundedCornerShape(24.dp),color=Color.Transparent,contentColor=ink){
      Box(contentAlignment=Alignment.Center){
        if(scene!=null&&style=="weather")WeatherBackdrop(scene,animate,Modifier.matchParentSize())
        else Box(Modifier.matchParentSize().homeSurface(style,24.dp,picture))
        if(full)Column(Modifier.fillMaxSize().padding(horizontal=18.dp,vertical=10.dp),verticalArrangement=Arrangement.SpaceBetween){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f)){
                    Text(time,style=MaterialTheme.typography.displaySmall.copy(fontSize=40.sp,lineHeight=44.sp,letterSpacing=(-.5).sp).onCard(),fontWeight=FontWeight.Medium,maxLines=1,
                        modifier=Modifier.clip(RoundedCornerShape(12.dp)).clickable(role=Role.Button,onClickLabel="Open clock",onClick=openClock))
                    Line(date,MaterialTheme.typography.bodyLarge,soft)
                }
                if(weatherEnabled)Column(horizontalAlignment=Alignment.End){
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        if(scene!=null)WeatherIcon(scene,Modifier.size(40.dp))
                        Line(temperature,if(shown!=null)MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleMedium,weight=FontWeight.Medium)
                    }
                    Line(condition,MaterialTheme.typography.bodyMedium,soft)
                    shown?.range(fahrenheit)?.let{Line(it,MaterialTheme.typography.bodySmall,soft)}
                }
            }
            if(facts.isNotEmpty())Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(16.dp),verticalAlignment=Alignment.CenterVertically){
                facts.take(3).forEach{fact->Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){glyph(fact.kind,soft);Line(fact.text,MaterialTheme.typography.labelLarge)}}
            }
        }else Row(Modifier.fillMaxWidth().padding(horizontal=14.dp,vertical=5.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.Center){
                Line(date,MaterialTheme.typography.titleMedium,weight=FontWeight.SemiBold)
                Line((listOf(time)+facts.take(1).map{if(it.kind=="battery")"Battery ${it.text}" else if(it.kind=="alarm")"Alarm ${it.text}" else it.text}).joinToString(" · "),MaterialTheme.typography.bodyMedium,soft)
            }
            if(weatherEnabled)Column(horizontalAlignment=Alignment.End){
                Line(temperature,MaterialTheme.typography.titleMedium,weight=FontWeight.SemiBold);Line(condition,MaterialTheme.typography.bodySmall,soft)
            }
            if(scene!=null)WeatherIcon(scene,Modifier.size(44.dp))
        }
      }
    }
}
