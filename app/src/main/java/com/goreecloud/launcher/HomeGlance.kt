package com.goreecloud.launcher

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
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

/** Built-in glance widget: local system date/time only, no external provider or data access. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun HomeGlance(height:Int,onOptions:()->Unit){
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
    Surface(Modifier.padding(start=12.dp,top=4.dp,bottom=4.dp).heightIn(min=(height-8).dp)
        .combinedClickable(onClick=onOptions,onLongClick=onOptions)
        .semantics{contentDescription="At a glance";stateDescription="$date, $time"},
        shape=MaterialTheme.shapes.large,color=Color(0xD914222C),contentColor=Color.White){
        Column(Modifier.padding(horizontal=14.dp,vertical=6.dp),verticalArrangement=Arrangement.Center){
            Text(date,style=MaterialTheme.typography.bodyLarge,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
            Text(time,style=MaterialTheme.typography.bodyMedium,maxLines=1)
        }
    }
}
