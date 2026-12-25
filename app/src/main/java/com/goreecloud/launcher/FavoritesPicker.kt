package com.goreecloud.launcher

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Every app with a switch: the drawer's favorites and the Favorites widget use this one list. Each change is kept at once. */
@Composable internal fun FavoritesPicker(favorites:List<String>,choices:List<DockChoice>,label:(String)->String,glyph:@Composable (String)->Unit,close:()->Unit,change:(List<String>)->Unit){
    var query by remember{mutableStateOf("")}
    // The order of the list stays still while someone chooses; a new favorite does not jump away.
    val first=remember{favorites.toSet()}
    val known=choices.map{it.key}.toSet()
    val all=remember(choices){favorites.filter{it in known}.map{key->DockChoice(key,label(key))}+choices.filter{it.key !in first}+favorites.filter{it !in known}.map{DockChoice(it,label(it))}}
    val shown=all.filter{it.label.contains(query.trim(),ignoreCase=true)}
    GlassDialog(onDismissRequest=close,title={Text("Favorites")},text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text(if(favorites.isEmpty())"Choose the apps you open most." else "${favorites.size} chosen · shown in the app drawer and in the Favorites widget",style=MaterialTheme.typography.bodySmall)
            OutlinedTextField(value=query,onValueChange={query=it.take(120)},label={Text("Find an app")},leadingIcon={glyph("search")},singleLine=true,modifier=Modifier.fillMaxWidth())
            LazyColumn(Modifier.heightIn(max=320.dp)){
                items(shown,key={it.key}){choice->
                    val on=choice.key in favorites
                    Row(Modifier.fillMaxWidth().toggleable(on,role=Role.Checkbox){change(if(on)favorites-choice.key else favorites+choice.key)}.heightIn(min=48.dp).padding(horizontal=4.dp),verticalAlignment=Alignment.CenterVertically){
                        Text(choice.label,Modifier.weight(1f),maxLines=1,overflow=TextOverflow.Ellipsis)
                        Checkbox(on,onCheckedChange=null)
                    }
                }
            }
            if(shown.isEmpty())Text("No matching apps",style=MaterialTheme.typography.bodySmall)
        }
    },confirmButton={TextButton(onClick=close){Text("Done")}})
}
