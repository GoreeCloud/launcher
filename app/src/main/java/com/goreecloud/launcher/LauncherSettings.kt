package com.goreecloud.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** checked is non-null only for a direct on/off preference; such rows render and announce a switch. */
internal data class SettingEntry(val title:String,val detail:String,val checked:Boolean?=null,val action:()->Unit)
internal data class SettingGroup(val title:String,val entries:List<SettingEntry>,val scope:SettingScope=SettingScope.LAUNCHER)
/** What a setting changes. Shown only while Personal and Work have their own homes. */
internal enum class SettingScope(val label:String,val detail:String){
    LAUNCHER("Launcher-wide","These apply to Personal and Work."),
    PERSONAL("Personal","These change only your Personal home."),
    WORK("Work","These change only your Work home. Your organization's rules always come first.")
}

/** Stable category metadata; actions are still supplied by the owning settings controller. */
internal object SettingsCatalog {
    data class Category(val title:String,val section:String,val glyph:String)
    val categories=listOf(
        Category("Personal home","Homes","person"),
        Category("Work home","Homes","briefcase"),
        Category("Home screen","Launcher-wide","home"),
        Category("Dock","Launcher-wide","dock"),
        Category("App drawer","Launcher-wide","category"),
        Category("Folders","Launcher-wide","folder"),
        Category("Universal Search","Launcher-wide","search"),
        Category("Appearance","Launcher-wide","palette"),
        Category("Gestures & interaction","Launcher-wide","touch"),
        Category("Notification badges","Launcher-wide","notification"),
        Category("Privacy & recovery","Launcher-wide","shield"),
        Category("Getting started","Launcher-wide","spark")
    )
    /** Rarely needed. They wait behind "More options", and search always finds them. */
    val minor=setOf("Reset home grid","Home grid columns","Recommended layout","Productivity folder","Favorites",
        "Dock icon size","Dock icon labels","Dock pages","Categories","Search privacy","Home swipe-down",
        "Search app shortcuts","Search calculator","Search unit conversions","Search device actions","Search result filters",
        "Limit search apps to one row","Search keyboard automatically","Search result order","Allow contacts access","Send AI questions directly",
        "Choose own wallpaper","Personal app badges","Request Android Home role","Create folders by dragging (preview)")
    /** What a category shows first, and what waits. A short category shows everything. */
    fun split(entries:List<SettingEntry>):Pair<List<SettingEntry>,List<SettingEntry>>{
        val (later,first)=entries.partition{it.title in minor}
        return if(later.size<2||first.isEmpty())entries to emptyList() else first to later
    }
    /** A switch already shows on and off, so the row does not repeat it. */
    fun detail(entry:SettingEntry)=entry.detail.takeUnless{entry.checked!=null&&it in setOf("Shown","Hidden","Visible","On","Off")}
    fun sections(titles:Set<String>)=categories.filter{it.title in titles}.groupBy{it.section}
    /** Preserve every group, including a future uncatalogued group, in one scrollable surface. */
    fun ordered(groups:List<SettingGroup>):List<SettingGroup>{
        val positions=categories.mapIndexed{index,category->category.title to index}.toMap()
        return groups.sortedBy{positions[it.title]?:Int.MAX_VALUE}
    }
}

/** A short list of places. Each opens a page with only its own settings; search finds every one of them. */
@Composable
internal fun LauncherSettingsPage(groups:List<SettingGroup>,back:()->Unit,backGlyph:@Composable ()->Unit,searchGlyph:@Composable ()->Unit,clearGlyph:@Composable ()->Unit,
    glyph:@Composable (String,Color,Dp)->Unit,initialQuery:String="",initialCategory:String?=null,onCategory:(String?)->Unit={}) {
    var query by remember { mutableStateOf(initialQuery) }
    var category by remember{mutableStateOf(initialCategory)}
    var more by remember(category){mutableStateOf(false)}
    val ordered=SettingsCatalog.ordered(groups)
    val open=ordered.firstOrNull{it.title==category}.takeIf{query.isBlank()}
    val keyboard=LocalSoftwareKeyboardController.current
    val scheme=MaterialTheme.colorScheme
    fun show(title:String?){keyboard?.hide();category=title;onCategory(title)}
    fun up(){keyboard?.hide();if(query.isNotBlank())query="" else if(open!=null)show(null) else back()}
    BackHandler(enabled=query.isNotBlank()||open!=null){up()}
    Column(Modifier.fillMaxSize()) {
        SettingsHeader(open?.title?:"Launcher Settings",overline=if(open!=null)"Launcher Settings" else null,back={
            IconButton(onClick={up()},modifier=Modifier.semantics{contentDescription=if(query.isNotBlank())"Clear search and return to settings" else if(open!=null)"Back to all settings" else "Back from settings"}){backGlyph()}
        },trailing={
            IconButton(onClick={keyboard?.hide();back()},modifier=Modifier.semantics{contentDescription="Close settings"}){clearGlyph()}
        })
        if(open!=null){CategoryPage(open,more,{more=true}){keyboard?.hide();it.action()};return@Column}
        LauncherSearchField(query,{query=it.take(120)},Modifier.fillMaxWidth().padding(horizontal=4.dp).padding(bottom=12.dp),
            "Search settings",searchGlyph,
            {if(query.isNotEmpty())IconButton(onClick={query=""},modifier=Modifier.semantics{contentDescription="Clear settings search"}){clearGlyph()}},
            onSearch={keyboard?.hide()})
        if(query.isBlank())LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(bottom=32.dp)){
            val present=ordered.associateBy{it.title}
            val sections=SettingsCatalog.sections(present.keys)
            sections.forEach{(section,items)->
                // With one home there is nothing to tell apart, so the list needs no heading.
                if(sections.size>1)item(key="section:"+section){SettingsSectionHeading(if(section=="Homes")"Your homes" else section,scheme.onSurfaceVariant)}
                items(items.size,key={items[it].title}){i->CategoryRow(items[i],scheme,glyph){show(items[i].title)}}
            }
            // A group without a catalog entry stays reachable.
            val known=SettingsCatalog.categories.map{it.title}.toSet()
            ordered.filter{it.title !in known}.forEach{group->item(key=group.title){CategoryRow(SettingsCatalog.Category(group.title,"","settings"),scheme,glyph){show(group.title)}}}
        } else SearchResults(ordered,query,glyph,{query=""}){keyboard?.hide();it.action()}
    }
}

@Composable
private fun CategoryRow(category:SettingsCatalog.Category,scheme:ColorScheme,glyph:@Composable (String,Color,Dp)->Unit,onClick:()->Unit){
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable(role=Role.Button,onClick=onClick).heightIn(min=60.dp).padding(horizontal=12.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(20.dp)){
        glyph(category.glyph,CategoryTones.of(category.title,scheme).ink,24.dp)
        Text(category.title,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Medium,color=scheme.onSurface,modifier=Modifier.weight(1f))
    }
}

@Composable
private fun CategoryPage(group:SettingGroup,more:Boolean,showMore:()->Unit,run:(SettingEntry)->Unit){
    val scheme=MaterialTheme.colorScheme
    val (first,later)=SettingsCatalog.split(group.entries)
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(bottom=32.dp)){
        if(group.scope!=SettingScope.LAUNCHER)item(key="scope"){
            Text(group.scope.detail,style=MaterialTheme.typography.bodyMedium,color=scheme.onSurfaceVariant,modifier=Modifier.padding(start=12.dp,end=12.dp,bottom=8.dp))
        }
        items(first.size,key={first[it].title}){SettingRow(first[it]){run(first[it])}}
        if(later.isNotEmpty())if(more)items(later.size,key={later[it].title}){SettingRow(later[it]){run(later[it])}}
        else item(key="more"){
            TextButton(onClick=showMore,modifier=Modifier.heightIn(min=56.dp),contentPadding=PaddingValues(horizontal=12.dp)){Text("More options",style=MaterialTheme.typography.titleSmall)}
        }
    }
}

@Composable
private fun SearchResults(groups:List<SettingGroup>,query:String,glyph:@Composable (String,Color,Dp)->Unit,clear:()->Unit,run:(SettingEntry)->Unit){
    val scheme=MaterialTheme.colorScheme
    val found=groups.flatMap{group->group.entries.filter{SettingsSearch.matches(query,group.title,it.title,it.detail)}.map{group to it}}
    Text(if(found.size==1)"1 matching setting" else "${found.size} matching settings",style=MaterialTheme.typography.labelMedium,
        modifier=Modifier.padding(start=12.dp,bottom=4.dp),color=scheme.onSurfaceVariant)
    if(found.isEmpty())Column(Modifier.fillMaxWidth().padding(12.dp),horizontalAlignment=Alignment.CenterHorizontally){
        Text("No matching settings",style=MaterialTheme.typography.bodyMedium,color=scheme.onSurfaceVariant)
        Text("Try dock, dark mode, notification dots or backup.",style=MaterialTheme.typography.bodySmall,
            modifier=Modifier.padding(top=4.dp),color=scheme.onSurfaceVariant)
        TextButton(onClick=clear){Text("Clear search")}
    }
    val state=rememberLazyListState()
    LaunchedEffect(query){state.scrollToItem(0)}
    LazyColumn(Modifier.fillMaxSize(),state=state,contentPadding=PaddingValues(bottom=32.dp)){
        items(found.size,key={found[it].first.title+":"+found[it].second.title}){i->SettingRow(found[i].second,found[i].first.title){run(found[i].second)}}
    }
}

/** A setting is its name and its value. [place] names the page it came from in search results. */
@Composable
private fun SettingRow(entry:SettingEntry,place:String?=null,onClick:()->Unit){
    val scheme=MaterialTheme.colorScheme
    val interaction=if(entry.checked!=null)Modifier.toggleable(value=entry.checked,role=Role.Switch,onValueChange={onClick()})
        else Modifier.clickable(role=Role.Button,onClick=onClick)
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).then(interaction).heightIn(min=64.dp)
        .padding(horizontal=12.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)){
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)){
            Text(entry.title,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Medium,color=scheme.onSurface)
            SettingsCatalog.detail(entry)?.let{Text(it,style=MaterialTheme.typography.bodyMedium,color=scheme.onSurfaceVariant)}
            if(place!=null)Text(place,style=MaterialTheme.typography.labelMedium,color=scheme.primary)
        }
        if(entry.checked!=null)Switch(checked=entry.checked,onCheckedChange=null)
    }
}

/** Shared settings toolbar, with optional explicit close control. */
@Composable
internal fun SettingsHeader(title:String,back:@Composable ()->Unit,trailing:(@Composable ()->Unit)?=null,overline:String?=null){
    Row(Modifier.fillMaxWidth().padding(bottom=8.dp,end=4.dp).heightIn(min=56.dp),
        verticalAlignment=Alignment.CenterVertically){
        back()
        Column(Modifier.weight(1f)){
            if(overline!=null)Text(overline,style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.onSurfaceVariant)
            Text(title,style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.SemiBold)
        }
        trailing?.invoke()
    }
}

@Composable
internal fun SettingsSectionHeading(title:String,color:Color){
    Text(title,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold,color=color,
        modifier=Modifier.fillMaxWidth().padding(start=8.dp,end=8.dp,top=20.dp,bottom=6.dp).semantics{heading()})
}
