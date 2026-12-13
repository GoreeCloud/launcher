package com.goreecloud.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

internal data class SettingEntry(val title:String,val detail:String,val action:()->Unit)
internal data class SettingGroup(val title:String,val entries:List<SettingEntry>)

/** Stable category metadata; actions are still supplied by the owning settings controller. */
internal object SettingsCatalog {
    data class Category(val title:String,val section:String,val detail:String,val glyph:String,val tone:Int)
    val categories=listOf(
        Category("Home screen","Screens","Layout, pages, dock and recommendations","home",0),
        Category("App drawer","Screens","Grid, sorting, hidden apps and favorites","category",1),
        Category("Folders","Screens","Previews, appearance and folder windows","folder",2),
        Category("Universal Search","Screens","Search presentation, suggestions and privacy","search",0),
        Category("Appearance","Look & behavior","Themes, wallpaper, icons and labels","wallpaper",2),
        Category("Gestures & interaction","Look & behavior","Gestures, shortcuts and default Home","move",0),
        Category("Notification badges","Look & behavior","Unread indicators and Android permissions","notification",1),
        Category("Privacy & recovery","General","Local data, backup, recovery and about","shield",2),
        Category("Getting started","General","Setup and gesture tips","info",1)
    )
    const val ALL="All settings"
    fun sections(titles:Set<String>)=categories.filter{it.title in titles}.groupBy{it.section}
}

@Composable
internal fun LauncherSettingsPage(groups:List<SettingGroup>,back:()->Unit,backGlyph:@Composable ()->Unit,searchGlyph:@Composable ()->Unit,clearGlyph:@Composable ()->Unit,
    categoryGlyph:@Composable (String,Color)->Unit) {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<String?>(null) }
    val landing=query.isBlank()&&category==null
    val visible=groups.filter{query.isNotBlank()||category==null||category==SettingsCatalog.ALL||it.title==category}
        .map{group->group.copy(entries=group.entries.filter{SettingsSearch.matches(query,group.title,it.title,it.detail)})}.filter{it.entries.isNotEmpty()}
    val listState=rememberLazyListState()
    val keyboard=LocalSoftwareKeyboardController.current
    val scheme=MaterialTheme.colorScheme
    fun up(){keyboard?.hide();if(query.isNotBlank())query="" else if(category!=null)category=null else back()}
    BackHandler(enabled=!landing){up()}
    LaunchedEffect(query,category){if(visible.isNotEmpty())listState.scrollToItem(0)}
    Column(Modifier.fillMaxSize()) {
        SettingsHeader("Launcher Settings",back={
            IconButton(onClick={up()},modifier=Modifier.semantics{contentDescription=if(landing)"Back from settings" else "Back to settings categories"}){backGlyph()}
        },trailing={
            IconButton(onClick={keyboard?.hide();back()},modifier=Modifier.semantics{contentDescription=if(landing)"Close settings" else "Back from settings"}){clearGlyph()}
        })
        LauncherSearchField(query,{query=it.take(120)},Modifier.fillMaxWidth().padding(horizontal=4.dp).padding(bottom=8.dp),
            "Search settings",searchGlyph,
            {if(query.isNotEmpty())IconButton(onClick={query=""},modifier=Modifier.semantics{contentDescription="Clear settings search"}){clearGlyph()}},
            onSearch={keyboard?.hide()})
        if(landing)Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End){
            TextButton(onClick={category=SettingsCatalog.ALL}){Text(SettingsCatalog.ALL)}
        }
        if(query.isNotBlank()){
            val count=visible.sumOf{it.entries.size}
            Text(if(count==1)"1 matching setting" else "$count matching settings",style=MaterialTheme.typography.labelMedium,
                modifier=Modifier.padding(start=12.dp,bottom=8.dp),color=scheme.onSurfaceVariant)
        }
        if(!landing&&visible.isEmpty()){
            Column(Modifier.fillMaxWidth().padding(12.dp),horizontalAlignment=Alignment.CenterHorizontally){
                Text("No matching settings",style=MaterialTheme.typography.bodyMedium,color=scheme.onSurfaceVariant)
                Text("Try dock, dark mode, notification dots or backup.",style=MaterialTheme.typography.bodySmall,
                    modifier=Modifier.padding(top=4.dp),color=scheme.onSurfaceVariant)
                TextButton(onClick={query="";category=null}){Text("Show all settings")}
            }
        }
        LazyColumn(Modifier.fillMaxSize(),state=listState,contentPadding=PaddingValues(start=4.dp,end=4.dp,bottom=24.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
            if(landing){
                SettingsCatalog.sections(groups.map{it.title}.toSet()).forEach{(section,categories)->
                    item{SettingsSectionHeading(section)}
                    items(categories.size){j->
                        val entry=categories[j]
                        val colors=when(entry.tone){
                            1->scheme.secondaryContainer to scheme.onSecondaryContainer
                            2->scheme.tertiaryContainer to scheme.onTertiaryContainer
                            else->scheme.primaryContainer to scheme.onPrimaryContainer
                        }
                        SettingsCardRow(entry.title,entry.detail,j,categories.size,{category=entry.title}){
                            Box(Modifier.size(44.dp).clip(CircleShape).background(colors.first),contentAlignment=Alignment.Center){
                                categoryGlyph(entry.glyph,colors.second)
                            }
                        }
                    }
                }
                // Future uncatalogued groups remain reachable rather than silently disappearing.
                val other=groups.filter{g->SettingsCatalog.categories.none{it.title==g.title}}
                if(other.isNotEmpty()){
                    item{SettingsSectionHeading("Other settings")}
                    items(other.size){j->val g=other[j];SettingsCardRow(g.title,"${g.entries.size} settings",j,other.size,{category=g.title})}
                }
            }else visible.forEach { group ->
                item { SettingsSectionHeading(group.title) }
                items(group.entries.size){j->
                    val entry=group.entries[j]
                    SettingsCardRow(entry.title,entry.detail,j,group.entries.size,{keyboard?.hide();entry.action()})
                }
            }
        }
    }
}

@Composable
private fun SettingsCardRow(title:String,detail:String,index:Int,count:Int,onClick:()->Unit,leading:(@Composable ()->Unit)?=null){
    val scheme=MaterialTheme.colorScheme
    val outer=24.dp;val inner=8.dp
    val shape=RoundedCornerShape(topStart=if(index==0)outer else inner,topEnd=if(index==0)outer else inner,
        bottomStart=if(index==count-1)outer else inner,bottomEnd=if(index==count-1)outer else inner)
    Row(Modifier.fillMaxWidth().clip(shape).background(scheme.surfaceContainerHigh).clickable(role=Role.Button,onClick=onClick)
        .heightIn(min=72.dp).padding(horizontal=16.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.spacedBy(14.dp)){
        leading?.invoke()
        Column(Modifier.weight(1f)){
            Text(title,style=MaterialTheme.typography.titleMedium,color=scheme.onSurface)
            Text(detail,style=MaterialTheme.typography.bodyMedium,color=scheme.onSurfaceVariant)
        }
        Text("›",style=MaterialTheme.typography.headlineSmall,color=scheme.onSurfaceVariant)
    }
}

/** Shared settings toolbar, with optional explicit close control. */
@Composable
internal fun SettingsHeader(title:String,back:@Composable ()->Unit,trailing:(@Composable ()->Unit)?=null){
    Row(Modifier.fillMaxWidth().padding(bottom=8.dp,end=4.dp).heightIn(min=56.dp),
        verticalAlignment=Alignment.CenterVertically){
        back()
        Text(title,style=MaterialTheme.typography.headlineSmall,modifier=Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
internal fun SettingsSectionHeading(title:String){
    Row(Modifier.fillMaxWidth().padding(start=12.dp,end=12.dp,top=18.dp,bottom=8.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
        Text(title,style=MaterialTheme.typography.titleSmall,color=MaterialTheme.colorScheme.primary,
            modifier=Modifier.weight(1f).semantics{heading()})
    }
}
