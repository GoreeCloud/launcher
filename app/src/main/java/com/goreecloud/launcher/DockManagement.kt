package com.goreecloud.launcher

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

internal data class DockChoice(val key:String,val label:String)

/** Draft editor: only Save changes the dock; existing unavailable pins remain in the draft. */
@Composable internal fun DockManagement(initial:List<String>,room:Int,resolves:(String)->Boolean,choices:List<DockChoice>,label:(String)->String,
    glyph:@Composable (String)->Unit,startAdding:Boolean,close:()->Unit,save:(List<String>)->Unit){
    var pins by remember(initial){mutableStateOf(initial)}
    var adding by remember{mutableStateOf(startAdding)}
    var query by remember{mutableStateOf("")}
    val shown=pins.count(resolves)
    val open=pins.size<DockLayout.MAX_APPS&&shown<room
    val eligible=choices.map{it.key}.toSet()
    val available=choices.filter{it.key !in pins&&it.label.contains(query.trim(),ignoreCase=true)}
    GlassDialog(onDismissRequest=close,title={Text(if(adding)"Add dock apps" else "Manage dock apps")},text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text(if(adding)"Choose apps to pin. Changes are saved together." else "${pins.size} pinned · arrange in page order",style=MaterialTheme.typography.bodySmall)
            if(adding){
                OutlinedTextField(value=query,onValueChange={query=it.take(120)},label={Text("Find an app")},singleLine=true,modifier=Modifier.fillMaxWidth())
                LazyColumn(Modifier.heightIn(max=280.dp)){
                    itemsIndexed(available,key={_,a->a.key}){_,a->
                        TextButton(enabled=open,onClick={pins=DockLayout.add(pins,a.key,eligible)},modifier=Modifier.fillMaxWidth()){
                            Text(a.label,modifier=Modifier.weight(1f),maxLines=1,overflow=TextOverflow.Ellipsis);glyph("plus")
                        }
                    }
                }
                if(available.isEmpty())Text("No matching apps",style=MaterialTheme.typography.bodySmall)
                TextButton(onClick={adding=false;query=""}){Text("Back to pinned apps")}
            }else{
                LazyColumn(Modifier.heightIn(max=300.dp)){
                    itemsIndexed(pins,key={_,key->key}){i,key->
                        val name=label(key)
                        Row(Modifier.fillMaxWidth().heightIn(min=48.dp),verticalAlignment=Alignment.CenterVertically){
                            Text(name,modifier=Modifier.weight(1f),maxLines=2,overflow=TextOverflow.Ellipsis)
                            IconButton(enabled=i>0,onClick={pins=DockLayout.move(pins,key,-1)},modifier=Modifier.semantics{contentDescription="Move $name earlier"}){glyph("up")}
                            IconButton(enabled=i<pins.lastIndex,onClick={pins=DockLayout.move(pins,key,1)},modifier=Modifier.semantics{contentDescription="Move $name later"}){glyph("down")}
                            IconButton(onClick={pins=pins-key},modifier=Modifier.semantics{contentDescription="Unpin $name"}){glyph("minus")}
                        }
                        HorizontalDivider()
                    }
                }
                if(pins.isEmpty())Text("No pinned apps. Add an app to get started.",style=MaterialTheme.typography.bodySmall)
                TextButton(enabled=open,onClick={adding=true}){Text("Add apps")}
                if(!open)Text(if(shown>room)"Dock pages are off. The first $room available apps are shown; the rest stay saved." else "The dock is full. Unpin an app"+(if(room<DockLayout.MAX_APPS)" or turn on Dock pages to add more." else " to add more."),
                    style=MaterialTheme.typography.bodySmall)
                Text("Unpinning does not uninstall or delete an app.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    },confirmButton={TextButton(onClick={save(pins)},enabled=pins!=initial){Text("Save dock")}},
        dismissButton={TextButton(onClick=close){Text("Cancel")}})
}
