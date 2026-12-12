package com.goreecloud.launcher

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
    var category by remember { mutableStateOf<String?>(null) }
    val visible=groups.filter{query.isNotBlank()||category==null||it.title==category}.map{group->group.copy(entries=group.entries.filter{SettingsSearch.matches(query,group.title,it.title,it.detail)})}.filter{it.entries.isNotEmpty()}
    val listState=rememberLazyListState()
    val keyboard=LocalSoftwareKeyboardController.current
    LaunchedEffect(query,category){if(visible.isNotEmpty())listState.scrollToItem(0)}
    Column(Modifier.fillMaxSize()) {
        SettingsHeader("Launcher Settings","Make your launcher yours"){
            IconButton(onClick=back,modifier=Modifier.semantics{contentDescription="Back from settings"}){backGlyph()}
        }
        LauncherSearchField(query,{query=it.take(120)},Modifier.fillMaxWidth().padding(bottom=12.dp),
            "Search settings",searchGlyph,
            {if(query.isNotEmpty())IconButton(onClick={query=""},modifier=Modifier.semantics{contentDescription="Clear settings search"}){clearGlyph()}},
            onSearch={keyboard?.hide()})
        if(query.isBlank()){
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom=6.dp),
                horizontalArrangement=Arrangement.spacedBy(8.dp)){
                FilterChip(selected=category==null,onClick={category=null},label={Text("All")})
                groups.forEach{group->FilterChip(selected=category==group.title,onClick={category=group.title},label={Text(group.title)})}
            }
        }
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
        LazyColumn(Modifier.fillMaxSize(),state=listState,contentPadding=PaddingValues(bottom=24.dp),verticalArrangement=Arrangement.spacedBy(2.dp)){
            visible.forEach { group ->
                item {
                    SettingsSectionHeading(group.title)
                }
                items(group.entries.size){j->
                    val entry=group.entries[j]
                    Surface(shape=SettingsRowShape(j,group.entries.size),color=MaterialTheme.colorScheme.surfaceContainerLow){
                    Row(Modifier.fillMaxWidth().clickable(role=Role.Button){keyboard?.hide();entry.action()}.heightIn(min=64.dp).padding(horizontal=16.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
                        Column(Modifier.weight(1f).padding(end=12.dp)){
                            Text(entry.title,style=MaterialTheme.typography.titleMedium)
                            Text(entry.detail,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Surface(shape=MaterialTheme.shapes.small,color=MaterialTheme.colorScheme.surfaceContainerHighest){Text("›",style=MaterialTheme.typography.titleMedium,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(horizontal=9.dp,vertical=4.dp))}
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
    topStart=if(index==0)26.dp else 5.dp,topEnd=if(index==0)26.dp else 5.dp,
    bottomStart=if(index==count-1)26.dp else 5.dp,bottomEnd=if(index==count-1)26.dp else 5.dp)

/** Shared settings chrome uses the pinned GoreeCloud theme's semantic roles. */
@Composable
internal fun SettingsHeader(title:String,subtitle:String,back:@Composable ()->Unit){
    val scheme=MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth().padding(bottom=10.dp),shape=MaterialTheme.shapes.extraLarge,
        color=scheme.surfaceContainerLow,contentColor=scheme.onSurface){
        Row(Modifier.fillMaxWidth().padding(end=14.dp,top=10.dp,bottom=12.dp),
            verticalAlignment=Alignment.CenterVertically){
            back()
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                Text(title,style=MaterialTheme.typography.headlineSmall)
                if(subtitle.isNotEmpty())Text(subtitle,style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)
            }
        }
    }
}

/** Shared accessible in-app settings heading. */
@Composable
internal fun SettingsSectionHeading(title:String){
    Row(Modifier.fillMaxWidth().padding(start=12.dp,end=12.dp,top=18.dp,bottom=8.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
        Box(Modifier.width(4.dp).height(20.dp).background(MaterialTheme.colorScheme.primary,MaterialTheme.shapes.small))
        Text(title,style=MaterialTheme.typography.titleMedium,color=MaterialTheme.colorScheme.onSurface,
            modifier=Modifier.weight(1f).semantics{heading()})
    }
}
