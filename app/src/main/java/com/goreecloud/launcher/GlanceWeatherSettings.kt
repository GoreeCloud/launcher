package com.goreecloud.launcher

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Saving enabled weather is the explicit disclosure boundary; permission is requested afterwards. */
@Composable
internal fun GlanceWeatherSettings(prefs:Map<String,*>,granted:Boolean,close:()->Unit,save:(Boolean,Boolean)->Unit){
    var enabled by remember{mutableStateOf(GlanceWeather.enabled(prefs))}
    var fahrenheit by remember{mutableStateOf(GlanceWeather.fahrenheit(prefs))}
    val context=LocalContext.current
    GlassDialog(onDismissRequest=close,title={Text("Glance weather")},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Row(verticalAlignment=Alignment.CenterVertically){
                Text("Show weather",Modifier.weight(1f));Switch(checked=enabled,onCheckedChange={enabled=it},modifier=Modifier.semantics{contentDescription=if(enabled)"Show weather: On" else "Show weather: Off"})
            }
            Text("Automatic local weather",style=MaterialTheme.typography.titleSmall)
            Text("Allow approximate location to receive local conditions from Open-Meteo. No URL, API key or coordinates to enter.")
            Text(if(granted)"Approximate location permission granted" else "Approximate location permission needed",style=MaterialTheme.typography.bodySmall)
            Row(verticalAlignment=Alignment.CenterVertically){Text("Fahrenheit",Modifier.weight(1f));Switch(checked=fahrenheit,onCheckedChange={fahrenheit=it},enabled=enabled)}
            Text("Only while Home is visible, your location is rounded to 0.1° and sent with normal network metadata. No background location, location history or other provider. Disable to clear cached weather.",style=MaterialTheme.typography.bodySmall)
            TextButton(onClick={runCatching{context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://open-meteo.com/")))}}){Text("Weather data: Open-Meteo (CC BY 4.0)")}
            TextButton(onClick={save(false,false)}){Text("Disable and forget weather")}
        }
    },confirmButton={TextButton(modifier=Modifier.semantics{contentDescription=if(enabled)"Enable automatic weather" else "Save weather disabled"},onClick={save(enabled,fahrenheit)}){Text(if(enabled)"Enable weather" else "Save")}},dismissButton={TextButton(onClick=close){Text("Cancel")}})
}
