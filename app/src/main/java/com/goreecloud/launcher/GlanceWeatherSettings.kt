package com.goreecloud.launcher

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions

/** All location input is manual. Save is the explicit disclosure/activation boundary. */
@Composable
internal fun GlanceWeatherSettings(prefs:Map<String,*>,close:()->Unit,save:(GlanceWeather.Config?,Boolean)->Unit){
    var enabled by remember{mutableStateOf(GlanceWeather.enabled(prefs))}
    var origin by remember{mutableStateOf((prefs[GlanceWeather.ORIGIN] as? String).orEmpty())}
    var latitude by remember{mutableStateOf((prefs[GlanceWeather.LATITUDE] as? String).orEmpty())}
    var longitude by remember{mutableStateOf((prefs[GlanceWeather.LONGITUDE] as? String).orEmpty())}
    var fahrenheit by remember{mutableStateOf(prefs[GlanceWeather.FAHRENHEIT] as? Boolean?:false)}
    val config=GlanceWeather.configuration(origin,latitude,longitude,fahrenheit)
    AlertDialog(onDismissRequest=close,title={Text("Glance weather")},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Row(verticalAlignment=Alignment.CenterVertically){
                Text("Show weather",Modifier.weight(1f));Switch(checked=enabled,onCheckedChange={enabled=it},modifier=Modifier.semantics{contentDescription=if(enabled)"Show weather: On" else "Show weather: Off"})
            }
            Text("Weather is shown by default. To fetch live conditions, enter your own HTTPS Open-Meteo-compatible service and approximate city coordinates. No device location permission is used.")
            OutlinedTextField(origin,{origin=it.take(253)},label={Text("Weather HTTPS origin")},singleLine=true,enabled=enabled)
            OutlinedTextField(latitude,{latitude=it.take(24)},label={Text("Approximate latitude")},singleLine=true,enabled=enabled,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
            OutlinedTextField(longitude,{longitude=it.take(24)},label={Text("Approximate longitude")},singleLine=true,enabled=enabled,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
            Row(verticalAlignment=Alignment.CenterVertically){Text("Fahrenheit",Modifier.weight(1f));Switch(checked=fahrenheit,onCheckedChange={fahrenheit=it},enabled=enabled)}
            Text("Saving an enabled configuration allows foreground requests to this service with coordinates rounded to 0.1°. Weather data by Open-Meteo (open-meteo.com). No fallback provider or location history.",style=MaterialTheme.typography.bodySmall)
            TextButton(onClick={save(null,false)}){Text("Disable and forget weather")}
        }
    },confirmButton={TextButton(enabled=!enabled||config!=null,modifier=Modifier.semantics{contentDescription=if(!enabled||config!=null)"Save weather settings: Ready" else "Save weather settings: Configuration required"},onClick={if(!enabled||config!=null)save(if(enabled)config else null,enabled)}){Text("Save")}},dismissButton={TextButton(onClick=close){Text("Cancel")}})
}
