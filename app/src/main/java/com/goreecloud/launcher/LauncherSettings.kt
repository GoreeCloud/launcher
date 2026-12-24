package com.goreecloud.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** checked is non-null only for a direct on/off preference; such rows render and announce a switch. */
internal data class SettingEntry(val title:String,val detail:String,val checked:Boolean?=null,val action:()->Unit)
internal data class SettingGroup(val title:String,val entries:List<SettingEntry>,val scope:SettingScope=SettingScope.LAUNCHER)
/** What a setting changes. Shown only while Personal and Work have their own homes. */
internal enum class SettingScope(val label:String,val glyph:String,val detail:String){
    LAUNCHER("Launcher-wide","layout","These apply to Personal and Work."),
    PERSONAL("Personal","person","These change only your Personal home."),
    WORK("Work","briefcase","These change only your Work home. Your organization's rules always come first.")
}

/** Stable category metadata; actions are still supplied by the owning settings controller. */
internal object SettingsCatalog {
    data class Category(val title:String,val section:String,val detail:String,val glyph:String,val tone:Int)
    val categories=listOf(
        Category("Home screen","Screens","Layout, pages, dock and recommendations","home",0),
        Category("Personal home","Screens","Apps, Glance, folders and wallpaper of Personal","person",0),
        Category("Work home","Screens","Apps, Work Brief, folder and wallpaper of Work","briefcase",0),
        Category("Dock","Screens","Pinned apps, icon size and appearance","dock",0),
        Category("App drawer","Screens","Grid, sorting, hidden apps and favorites","category",1),
        Category("Folders","Screens","Previews, appearance and folder windows","folder",2),
        Category("Universal Search","Screens","Search presentation, suggestions and privacy","search",0),
        Category("Appearance","Look & behavior","Themes, wallpaper, icons and labels","wallpaper",2),
        Category("Gestures & interaction","Look & behavior","Gestures, shortcuts and default Home","touch",0),
        Category("Notification badges","Look & behavior","Unread indicators and Android permissions","notification",1),
        Category("Privacy & recovery","General","Local data, backup, recovery and about","shield",2),
        Category("Getting started","General","Setup and gesture tips","spark",1)
    )
    private val short=mapOf("Home screen" to "Home","Personal home" to "Home","Work home" to "Home","App drawer" to "Drawer","Universal Search" to "Search","Gestures & interaction" to "Gestures",
        "Notification badges" to "Badges","Privacy & recovery" to "Privacy","Getting started" to "Start")
    fun short(title:String)=short[title]?:title
    /** First list index of every visible section: one heading followed by its entries. */
    fun starts(groups:List<SettingGroup>):Map<String,Int>{
        var index=0
        return groups.associate{group->(group.title to index).also{index+=1+group.entries.size}}
    }
    fun current(starts:Map<String,Int>,first:Int)=starts.entries.lastOrNull{it.value<=first}?.key
    fun sections(titles:Set<String>)=categories.filter{it.title in titles}.groupBy{it.section}
    /** Preserve every group, including a future uncatalogued group, in one scrollable surface. */
    fun ordered(groups:List<SettingGroup>):List<SettingGroup>{
        val positions=categories.mapIndexed{index,category->category.title to index}.toMap()
        return groups.sortedBy{positions[it.title]?:Int.MAX_VALUE}
    }
}

@Composable
internal fun LauncherSettingsPage(groups:List<SettingGroup>,back:()->Unit,backGlyph:@Composable ()->Unit,searchGlyph:@Composable ()->Unit,clearGlyph:@Composable ()->Unit,
    categoryGlyph:@Composable (String,Color,Dp)->Unit,initialGroup:String?=null,initialQuery:String="",initialScope:SettingScope=SettingScope.LAUNCHER,onScope:(SettingScope)->Unit={}) {
    var query by remember { mutableStateOf(initialQuery) }
    val scopes=groups.map{it.scope}.distinct().sorted()
    var scopeChoice by remember{mutableStateOf(initialScope)}
    val scoped=scopes.size>1
    val scopeNow=scopeChoice.takeIf{it in scopes}?:SettingScope.LAUNCHER
    // Searching looks everywhere; each result then names its scope.
    val visible=SettingsCatalog.ordered(groups).filter{!scoped||query.isNotBlank()||it.scope==scopeNow}.map{group->
        group.copy(entries=group.entries.filter{SettingsSearch.matches(query,group.title,it.title,it.detail)})
    }.filter{it.entries.isNotEmpty()}
    val listState=rememberLazyListState()
    val keyboard=LocalSoftwareKeyboardController.current
    val scheme=MaterialTheme.colorScheme
    fun up(){keyboard?.hide();if(query.isNotBlank())query="" else back()}
    BackHandler(enabled=query.isNotBlank()){up()}
    LaunchedEffect(query,scopeNow){
        if(visible.isNotEmpty()){
            val index=if(query.isBlank()&&initialGroup!=null)visible.takeWhile{it.title!=initialGroup}.sumOf{1+it.entries.size} else 0
            listState.scrollToItem(index.takeIf{it<visible.sumOf{1+it.entries.size}}?:0)
        }
    }
    Column(Modifier.fillMaxSize()) {
        SettingsHeader("Launcher Settings",back={
            IconButton(onClick={up()},modifier=Modifier.semantics{contentDescription=if(query.isBlank())"Back from settings" else "Clear search and return to settings"}){backGlyph()}
        },trailing={
            IconButton(onClick={keyboard?.hide();back()},modifier=Modifier.semantics{contentDescription=if(query.isBlank())"Close settings" else "Back from settings"}){clearGlyph()}
        })
        LauncherSearchField(query,{query=it.take(120)},Modifier.fillMaxWidth().padding(horizontal=4.dp).padding(bottom=4.dp),
            "Search settings",searchGlyph,
            {if(query.isNotEmpty())IconButton(onClick={query=""},modifier=Modifier.semantics{contentDescription="Clear settings search"}){clearGlyph()}},
            onSearch={keyboard?.hide()})
        if(scoped&&query.isBlank())ScopeTabs(scopes,scopeNow,categoryGlyph){scopeChoice=it;onScope(it)}
        val starts=SettingsCatalog.starts(visible)
        val scope=rememberCoroutineScope()
        // The end of the list cannot scroll every short section to the top; keep an explicit choice until the user scrolls.
        var chosen by remember{mutableStateOf<String?>(null)}
        val dragging by listState.interactionSource.collectIsDraggedAsState()
        LaunchedEffect(dragging){if(dragging)chosen=null}
        val first by remember{derivedStateOf{listState.firstVisibleItemIndex}}
        if(query.isBlank()&&visible.size>1)SettingsRail(visible.map{it.title},chosen?:SettingsCatalog.current(starts,first),categoryGlyph){title->
            chosen=title;starts[title]?.let{target->scope.launch{
                // Jump close first so a distant section settles as quickly as a neighboring one.
                val distance=target-listState.firstVisibleItemIndex
                if(kotlin.math.abs(distance)>6)listState.scrollToItem((target-if(distance>0)3 else -3).coerceAtLeast(0))
                listState.animateScrollToItem(target)
            }}
        }
        if(query.isNotBlank()){
            val count=visible.sumOf{it.entries.size}
            Text(if(count==1)"1 matching setting" else "$count matching settings",style=MaterialTheme.typography.labelMedium,
                modifier=Modifier.padding(start=12.dp,bottom=4.dp),color=scheme.onSurfaceVariant)
        }
        if(visible.isEmpty()){
            Column(Modifier.fillMaxWidth().padding(12.dp),horizontalAlignment=Alignment.CenterHorizontally){
                Text("No matching settings",style=MaterialTheme.typography.bodyMedium,color=scheme.onSurfaceVariant)
                Text("Try dock, dark mode, notification dots or backup.",style=MaterialTheme.typography.bodySmall,
                    modifier=Modifier.padding(top=4.dp),color=scheme.onSurfaceVariant)
                TextButton(onClick={query=""}){Text("Clear search")}
            }
        }
        LazyColumn(Modifier.fillMaxSize(),state=listState,contentPadding=PaddingValues(bottom=24.dp),verticalArrangement=Arrangement.spacedBy(2.dp)){
            visible.forEach { group ->
                item(key="group:"+group.title){
                    SettingsSectionHeading(group.title+if(scoped&&query.isNotBlank()&&group.scope==SettingScope.LAUNCHER)" · Launcher-wide" else "",CategoryTones.of(group.title,scheme).ink)
                }
                items(group.entries.size,key={j->group.title+":"+group.entries[j].title}){j->
                    val entry=group.entries[j]
                    SettingRow(entry,CategoryTones.of(group.title,scheme),categoryGlyph,{keyboard?.hide();entry.action()})
                }
            }
        }
    }
}

private val settingGlyphs=mapOf(
    "Setup Wizard" to "spark","Tips" to "touch","Home pages" to "pages","Work home" to "briefcase","Work profile" to "briefcase","GoreeCloud Glance" to "cloud","Glance style" to "palette","Work Brief" to "briefcase","Work Brief style" to "palette","Next Work meeting" to "clock","GoreeCloud folder" to "folder","Productivity folder" to "folder","Personal wallpaper" to "wallpaper","Work wallpaper" to "wallpaper","Personal dock apps" to "pin","Work dock apps" to "pin","Personal app ranking" to "star","Work app ranking" to "star","Default Home items" to "home",
    "Glance weather" to "cloud","Lock home & dock editing" to "lock","Home grid" to "grid","Home grid columns" to "category","Reset home grid" to "reset",
    "Home app selection" to "star","Recommended layout" to "spark","Dock" to "dock","Dock apps per page" to "category","Manage dock apps" to "pin",
    "Dock appearance" to "palette","Dock icon size" to "size","Dock icon labels" to "label","Dock pages" to "pages","Drawer rows" to "sort",
    "Drawer columns" to "grid","Categories" to "category","Sort apps" to "sort","Manage hidden apps" to "eye-off","Favorites" to "star",
    "Folder appearance" to "palette","Folder window" to "folder","Folder search" to "search","Search presentation" to "layout","Home swipe-down" to "touch",
    "Search suggestions" to "clock","Search privacy" to "shield","Search installed apps" to "grid","Search contacts" to "person","Search app shortcuts" to "launch",
    "Search calculator" to "calculator","Search unit conversions" to "convert","Search device actions" to "settings","Search result filters" to "filter",
    "Limit search apps to one row" to "category","Search keyboard automatically" to "keyboard","Search result order" to "sort","Allow contacts access" to "person",
    "GoreeCloud Search server" to "globe","Web search" to "globe","Configure AI Support" to "spark","Send AI questions directly" to "spark","Wallpapers" to "wallpaper",
    "Choose own wallpaper" to "wallpaper","Icon size" to "size","Icon labels" to "label","Personal app badges" to "person","Icon shape" to "shape",
    "Icon pack" to "category","Launcher theme" to "theme","Home gestures" to "touch","Set as default launcher" to "home","Request Android Home role" to "home",
    "Create folders by dragging (preview)" to "folder","Show notification badges" to "notification","Android notification access" to "shield",
    "Layout backup and restore" to "backup","Local recovery copy" to "clock","Clear launch history" to "trash","Privacy & about" to "info","Cancel unfinished widget" to "widgets")

/** Which home a setting belongs to comes before everything else. */
@Composable
private fun ScopeTabs(scopes:List<SettingScope>,current:SettingScope,glyph:@Composable (String,Color,Dp)->Unit,select:(SettingScope)->Unit){
    val scheme=MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(horizontal=4.dp,vertical=4.dp)){
        Row(Modifier.fillMaxWidth().clip(CircleShape).background(scheme.surfaceContainerHigh).padding(4.dp).selectableGroup()){
            scopes.forEach{scope->
                val chosen=scope==current;val ink=if(chosen)scheme.onPrimary else scheme.onSurfaceVariant
                Row(Modifier.weight(if(scope==SettingScope.LAUNCHER)1.35f else 1f).clip(CircleShape).background(if(chosen)scheme.primary else Color.Transparent)
                    .selectable(selected=chosen,role=Role.Tab,onClick={select(scope)}).heightIn(min=44.dp).padding(horizontal=6.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp,Alignment.CenterHorizontally)){
                    glyph(scope.glyph,ink,17.dp);Text(scope.label,color=ink,style=MaterialTheme.typography.labelLarge,maxLines=1)
                }
            }
        }
        Text(current.detail,style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant,modifier=Modifier.padding(start=12.dp,top=6.dp,end=12.dp))
    }
}

/** Flat list row: the color-coded glyph carries the category, the trailing control shows what a tap does. */
@Composable
private fun SettingRow(entry:SettingEntry,tone:CategoryTone,glyph:@Composable (String,Color,Dp)->Unit,onClick:()->Unit){
    val scheme=MaterialTheme.colorScheme
    val interaction=if(entry.checked!=null)Modifier.toggleable(value=entry.checked,role=Role.Switch,onValueChange={onClick()})
        else Modifier.clickable(role=Role.Button,onClick=onClick)
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).then(interaction).heightIn(min=56.dp)
        .padding(horizontal=8.dp,vertical=9.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)){
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(tone.container),contentAlignment=Alignment.Center){
            glyph(settingGlyphs[entry.title]?:"settings",tone.ink,22.dp)
        }
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(1.dp)){
            Text(entry.title,style=MaterialTheme.typography.bodyLarge,fontWeight=FontWeight.Medium,color=scheme.onSurface)
            Text(entry.detail,style=MaterialTheme.typography.bodyMedium,color=scheme.onSurfaceVariant)
        }
        if(entry.checked!=null)Switch(checked=entry.checked,onCheckedChange=null)
        else glyph("forward",scheme.onSurfaceVariant.copy(alpha=.7f),18.dp)
    }
}

/** Jump navigation for the single settings list. It moves the list; it never hides settings. */
@Composable
private fun SettingsRail(titles:List<String>,current:String?,glyph:@Composable (String,Color,Dp)->Unit,onSelect:(String)->Unit){
    val scheme=MaterialTheme.colorScheme
    val state=rememberLazyListState()
    LaunchedEffect(current,titles){titles.indexOf(current).takeIf{it>=0}?.let{state.animateScrollToItem((it-1).coerceAtLeast(0))}}
    LazyRow(Modifier.fillMaxWidth().padding(top=8.dp,bottom=4.dp).selectableGroup(),state=state,
        contentPadding=PaddingValues(horizontal=4.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        items(titles.size,key={titles[it]}){i->
            val title=titles[i];val selected=title==current;val tone=CategoryTones.of(title,scheme)
            val ink=if(selected)tone.ink else scheme.onSurfaceVariant
            Row(Modifier.heightIn(min=48.dp).clip(CircleShape).selectable(selected=selected,role=Role.Tab,onClick={onSelect(title)})
                .semantics{contentDescription="Go to $title"}.padding(vertical=4.dp).clip(CircleShape)
                .background(if(selected)tone.container else Color.Transparent).heightIn(min=40.dp).padding(horizontal=14.dp),
                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
                glyph(SettingsCatalog.categories.firstOrNull{it.title==title}?.glyph?:"settings",ink,18.dp)
                Text(SettingsCatalog.short(title),style=MaterialTheme.typography.labelLarge,color=ink,modifier=Modifier.clearAndSetSemantics{})
            }
        }
    }
}

/** Shared settings toolbar, with optional explicit close control. */
@Composable
internal fun SettingsHeader(title:String,back:@Composable ()->Unit,trailing:(@Composable ()->Unit)?=null){
    Row(Modifier.fillMaxWidth().padding(bottom=8.dp,end=4.dp).heightIn(min=56.dp),
        verticalAlignment=Alignment.CenterVertically){
        back()
        Text(title,style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
internal fun SettingsSectionHeading(title:String,color:Color){
    Text(title,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold,color=color,
        modifier=Modifier.fillMaxWidth().padding(start=8.dp,end=8.dp,top=20.dp,bottom=6.dp).semantics{heading()})
}
