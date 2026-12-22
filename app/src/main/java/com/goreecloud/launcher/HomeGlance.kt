package com.goreecloud.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.util.Date
import java.text.SimpleDateFormat
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow

/** Built-in glance item: local date/time plus optional consented foreground weather. Attribution is in Weather settings. */
@Composable
internal fun HomeGlance(height:Int,weatherEnabled:Boolean,authorized:Boolean,fahrenheit:Boolean,reading:GlanceWeather.Reading?,stale:Boolean,status:String,animate:Boolean,interaction:Modifier){
    var now by remember{mutableLongStateOf(System.currentTimeMillis())}
    LaunchedEffect(Unit){
        while(true){
            now=System.currentTimeMillis()
            delay(60_000L-now%60_000L)
        }
    }
    val context=LocalContext.current
    val locale=androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val date=SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(locale,"EEE MMM d"),locale).format(Date(now))
    val time=android.text.format.DateFormat.getTimeFormat(context).format(Date(now))
    val weather=if(!weatherEnabled)"" else if(!authorized)"Set up weather · allow location" else reading?.let{it.temperature(fahrenheit)+", "+it.description()+if(stale)" · cached" else ""}?:status
    val shown=reading?.takeIf{weatherEnabled&&authorized}
    val scene=shown?.let{WeatherScene.of(it.code,it.day)}
    Surface(Modifier.fillMaxWidth().padding(horizontal=4.dp,vertical=4.dp).height((height-8).coerceAtLeast(48).dp)
        .then(interaction)
        .semantics{contentDescription="At a glance";stateDescription=listOf(date,time,weather).filter{it.isNotBlank()}.joinToString(", ")},
        shape=RoundedCornerShape(18.dp),color=Color.Transparent,contentColor=Color.White){
      Box(contentAlignment=Alignment.Center){
        if(scene!=null)WeatherBackdrop(scene,animate,Modifier.matchParentSize())
        else Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(Color(0xD014222C),Color(0xB014222C)))))
        Row(Modifier.fillMaxWidth().padding(horizontal=14.dp,vertical=5.dp),verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.spacedBy(14.dp)){
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.Center){
                Text(date,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
                Text(time,style=MaterialTheme.typography.bodyMedium,color=Color.White.copy(alpha=.88f),maxLines=1)
            }
            if(weatherEnabled)Column(Modifier.weight(1f),horizontalAlignment=Alignment.End){
                Text(if(authorized&&reading!=null)reading.temperature(fahrenheit) else "Weather",
                    style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
                Text(if(authorized&&reading!=null)reading.description().orEmpty()+if(stale)" · cached" else "" else if(!authorized)"Set up" else status,
                    style=MaterialTheme.typography.bodySmall,color=Color.White.copy(alpha=.88f),maxLines=1,overflow=TextOverflow.Ellipsis)
            }
            if(scene!=null)WeatherIcon(scene,Modifier.size(44.dp))
        }
      }
    }
}
