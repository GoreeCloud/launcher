package com.goreecloud.launcher

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

internal data class SettingEntry(val title:String,val detail:String,val action:()->Unit)
internal data class SettingGroup(val title:String,val entries:List<SettingEntry>)
@Composable
internal fun LauncherSettingsPage(groups:List<SettingGroup>,back:()->Unit,backGlyph:@Composable ()->Unit,searchGlyph:@Composable ()->Unit,clearGlyph:@Composable ()->Unit) {
    var query by remember { mutableStateOf("") }
    val visible=groups.map{group->group.copy(entries=group.entries.filter{SettingsSearch.matches(query,group.title,it.title,it.detail)})}.filter{it.entries.isNotEmpty()}
    val listState=rememberLazyListState()
    val keyboard=LocalSoftwareKeyboardController.current
    LaunchedEffect(query){if(visible.isNotEmpty())listState.scrollToItem(0)}
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(bottom=10.dp),verticalAlignment=Alignment.CenterVertically){
            IconButton(onClick=back,modifier=Modifier.semantics{contentDescription="Back from settings"}){backGlyph()}
            Column(Modifier.weight(1f)){
                Text("Launcher Settings",style=MaterialTheme.typography.headlineSmall)
            }
        }
        LauncherSearchField(query,{query=it.take(120)},Modifier.fillMaxWidth().padding(bottom=12.dp),
            "Search settings",searchGlyph,
            {if(query.isNotEmpty())IconButton(onClick={query=""},modifier=Modifier.semantics{contentDescription="Clear settings search"}){clearGlyph()}},
            onSearch={keyboard?.hide()})
        if(query.isNotBlank()){
            val count=visible.sumOf{it.entries.size}
            Text(if(count==1)"1 matching setting" else "$count matching settings",
                style=MaterialTheme.typography.labelMedium,modifier=Modifier.padding(start=12.dp,bottom=8.dp),
                color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if(visible.isEmpty()){
            Column(Modifier.fillMaxWidth().padding(12.dp),horizontalAlignment=Alignment.CenterHorizontally){
                Text("No matching settings",style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Try dock, dark mode, notification dots or backup.",style=MaterialTheme.typography.bodySmall,
                    modifier=Modifier.padding(top=4.dp),color=MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick={query=""}){Text("Show all settings")}
            }
        }
        LazyColumn(Modifier.fillMaxSize(),state=listState,contentPadding=PaddingValues(bottom=24.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
            visible.forEach { group ->
                item {
                    SettingsSectionHeading(group.title)
                }
                items(group.entries.size){j->
                    val entry=group.entries[j]
                    Surface(shape=SettingsRowShape(j,group.entries.size),color=MaterialTheme.colorScheme.surfaceContainer){
                    Row(Modifier.fillMaxWidth().clickable(role=Role.Button){keyboard?.hide();entry.action()}.heightIn(min=56.dp).padding(horizontal=12.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically){
                        Column(Modifier.weight(1f).padding(end=12.dp)){
                            Text(entry.title,style=MaterialTheme.typography.titleMedium)
                            Text(entry.detail,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("›",style=MaterialTheme.typography.titleMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    }
                }
            }
        }
    }
}


/** Tonal rows form a section with large outer and small inner corners. */
@Composable
internal fun SettingsRowShape(index:Int,count:Int)=RoundedCornerShape(
    topStart=if(index==0)26.dp else 12.dp,topEnd=if(index==0)26.dp else 12.dp,
    bottomStart=if(index==count-1)26.dp else 12.dp,bottomEnd=if(index==count-1)26.dp else 12.dp)

/** Shared accessible in-app settings heading. */
@Composable
internal fun SettingsSectionHeading(title:String){
    Text(title,style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary,
        modifier=Modifier.fillMaxWidth().padding(start=12.dp,end=12.dp,top=20.dp,bottom=8.dp).semantics{heading()})
}
