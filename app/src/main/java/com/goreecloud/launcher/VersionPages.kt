package com.goreecloud.launcher

import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A small picture of a home: its wallpaper, icons and dock where they stand. */
internal class HomePicture(val columns:Int,val rows:Int,val cells:Map<Int,List<String>>,val dock:List<String>,val glance:Boolean=false){
    companion object{
        fun of(values:Map<String,*>,work:Boolean=false):HomePicture{
            val prefix=if(work)WorkSpace.PREFIX else "";val columns=HomePages.columns(values);val rows=HomePages.rows(values)
            val page=if(work)0 else HomeDefaults.primaryPage(values)
            val tiles=Workspace.decode(values[prefix+Workspace.pageKey(page)] as? String?:"")
            val cells=WorkspaceSlots.arrange(tiles,values[prefix+WorkspaceSlots.key(page)] as? String?:"",rows,columns)
            val shown=buildMap{cells.forEachIndexed{index,item->if(item!=null&&index<rows*columns)put(index,if(item.startsWith("folder:"))Workspace.decode(values["members_$item"] as? String?:"").take(4) else listOf(item))}}
            val glance=!work&&HomeCompanions.enabled(values,HomeCompanions.GLANCE)&&HomeCompanions.page(values,HomeCompanions.GLANCE)==page
            return HomePicture(columns,rows,shown,(values[if(work)WorkSpace.DOCK else "dock"] as? String).orEmpty().lines().filter{it.isNotBlank()}.take(DockLayout.slots(values["dock_slots"] as? Int?:DockLayout.DEFAULT_SLOTS)),glance)
        }
    }
}
@Composable internal fun HomePictureView(picture:HomePicture,wallpaper:ImageBitmap?,icon:(String)->ImageBitmap?,name:String,width:Dp){
    val scheme=MaterialTheme.colorScheme
    Column(Modifier.width(width).semantics(mergeDescendants=true){},horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)){
        Box(Modifier.fillMaxWidth().aspectRatio(.54f).clip(RoundedCornerShape(22.dp)).background(scheme.surfaceVariant)){
            if(wallpaper!=null)Image(wallpaper,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
            if(picture.glance&&(0 until minOf(2,picture.rows)*picture.columns).none{it in picture.cells})Row(Modifier.padding(9.dp).fillMaxWidth().height(width*.36f),horizontalArrangement=Arrangement.spacedBy(3.dp)){
                val tile=Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(Color.Black.copy(alpha=.30f))
                Box(Modifier.weight(1.3f).fillMaxHeight()){Box(tile)};Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(3.dp)){Box(Modifier.weight(1f)){Box(tile)};Box(Modifier.weight(1f)){Box(tile)}}
            }
            Column(Modifier.fillMaxSize().padding(8.dp)){
                for(row in 0 until picture.rows)Row(Modifier.weight(1f).fillMaxWidth()){
                    for(column in 0 until picture.columns)Box(Modifier.weight(1f).fillMaxHeight(),contentAlignment=Alignment.Center){
                        picture.cells[row*picture.columns+column]?.let{items->
                            if(items.size==1)icon(items[0])?.let{Image(it,null,Modifier.fillMaxWidth(.74f).aspectRatio(1f).clip(RoundedCornerShape(6.dp)))}
                            else Column(Modifier.fillMaxWidth(.78f).aspectRatio(1f).clip(RoundedCornerShape(6.dp)).background(Color.White.copy(alpha=.38f)).padding(1.5.dp)){
                                items.chunked(2).forEach{pair->Row(Modifier.weight(1f)){pair.forEach{key->Box(Modifier.weight(1f).fillMaxHeight(),contentAlignment=Alignment.Center){icon(key)?.let{Image(it,null,Modifier.fillMaxSize(.82f).clip(RoundedCornerShape(3.dp)))}}};if(pair.size==1)Spacer(Modifier.weight(1f))}}
                                if(items.size<3)Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
                if(picture.dock.isNotEmpty())Row(Modifier.fillMaxWidth().height(width*.21f).clip(RoundedCornerShape(11.dp)).background(Color.White.copy(alpha=.62f)).padding(horizontal=5.dp),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically){
                    picture.dock.forEach{key->icon(key)?.let{Image(it,null,Modifier.size(width*.125f).clip(RoundedCornerShape(5.dp)))}}
                }
            }
        }
        Text(name,style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.SemiBold,textAlign=TextAlign.Center)
    }
}
@Composable internal fun PageHead(title:String,detail:String,close:()->Unit,glyph:@Composable (String,Color,Dp)->Unit){
    val scheme=MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(vertical=4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
        IconButton(close,Modifier.semantics{contentDescription="Back from $title"}){glyph("back",scheme.onSurface,24.dp)}
        Column{Text(title,Modifier.semantics{heading()},style=MaterialTheme.typography.headlineSmall);Text(detail,style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)}
    }
}
@Composable private fun PageButtons(first:String,second:String,busy:Boolean,useful:Boolean,cancel:()->Unit,run:()->Unit){
    FlowRow(Modifier.fillMaxWidth().padding(vertical=12.dp),horizontalArrangement=Arrangement.spacedBy(10.dp,Alignment.End),verticalArrangement=Arrangement.spacedBy(8.dp)){
        OutlinedButton(cancel,Modifier.heightIn(min=52.dp).weight(1f),enabled=!busy){Text(first)}
        Button(run,Modifier.heightIn(min=52.dp).weight(1.5f),enabled=!busy&&useful){Text(second,textAlign=TextAlign.Center)}
    }
}
@Composable private fun Line(kind:String,words:String,strong:Boolean,glyph:@Composable (String,Color,Dp)->Unit){
    val scheme=MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
        glyph(kind,if(strong)scheme.primary else scheme.onSurfaceVariant,20.dp);Text(words,style=MaterialTheme.typography.bodyMedium)
    }
}

/** Reset to my setup: what it looks like now and after, before anything happens. */
@Composable internal fun ResetPage(two:Boolean,now:HomePicture,nowWallpaper:ImageBitmap?,setup:HomePicture?,setupWallpaper:ImageBitmap?,notes:List<String>,busy:Boolean,icon:(String)->ImageBitmap?,
    close:()->Unit,reset:()->Unit,choose:()->Unit,again:()->Unit,glyph:@Composable (String,Color,Dp)->Unit){
    androidx.activity.compose.BackHandler(onBack=close)
    val scheme=MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize()){
        PageHead("Reset to my setup",if(setup==null)"No starting point yet" else if(two)"Personal and Work" else "Your home",close,glyph)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal=8.dp),horizontalAlignment=Alignment.CenterHorizontally){
            if(setup!=null){
                Row(Modifier.padding(top=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    HomePictureView(now,nowWallpaper,icon,"Now",136.dp);glyph("forward",scheme.primary,26.dp);HomePictureView(setup,setupWallpaper,icon,"Your setup",136.dp)
                }
                Column(Modifier.fillMaxWidth().padding(top=18.dp,start=8.dp,end=8.dp)){
                    Text("Goes back",Modifier.semantics{heading()},style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.SemiBold)
                    Line("grid","Icons, folders, dock and pages",true,glyph);Line("image","Wallpapers and look",true,glyph);Line("widgets","Grid, gestures and widgets",true,glyph)
                    notes.forEach{Line("info",it,true,glyph)}
                    Text("Stays as it is",Modifier.padding(top=12.dp).semantics{heading()},style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.SemiBold)
                    Line("lock","Your apps, their data and App Lock",false,glyph);Line("eye-off","Hidden apps stay hidden",false,glyph)
                }
            }else{
                Spacer(Modifier.height(16.dp));HomePictureView(now,nowWallpaper,icon,"How it looks now",150.dp)
                Text("Choose your starting point",Modifier.padding(top=24.dp).semantics{heading()},style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.SemiBold,textAlign=TextAlign.Center)
                Text("This phone was set up before the launcher remembered your choices. Pick it once, and you can always come back to it.",Modifier.padding(top=8.dp,start=12.dp,end=12.dp),style=MaterialTheme.typography.bodyMedium,color=scheme.onSurfaceVariant,textAlign=TextAlign.Center)
            }
        }
        if(setup!=null){
            Text("How it looks now is saved first.",Modifier.fillMaxWidth().padding(top=8.dp),style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant,textAlign=TextAlign.Center)
            PageButtons("Cancel","Reset to my setup",busy,true,close,reset)
        }else Column(Modifier.fillMaxWidth().padding(vertical=12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
            Button(choose,Modifier.fillMaxWidth().heightIn(min=52.dp),enabled=!busy){Text("Use how it looks now")}
            OutlinedButton(again,Modifier.fillMaxWidth().heightIn(min=52.dp),enabled=!busy){Text("Go through setup again")}
        }
    }
}

internal object VersionWords{
    fun why(copy:SavedLayout.Copy)=when(copy.why){
        SavedLayout.Why.SETUP->"Your setup";SavedLayout.Why.CHOSEN->"Your starting point";SavedLayout.Why.RESET->"Before a reset";SavedLayout.Why.EARLIER->"Before an earlier version was used"
        SavedLayout.Why.FILE->"Before a layout file was loaded";SavedLayout.Why.PAGE->"Before a page changed";SavedLayout.Why.UPDATE->"Before the update to Build ${copy.build}"
    }
    val NOTHING=listOf("Nothing. It looks the same as now.")
    /** Said only when it is true. */
    fun changes(d:SavedLayout.Difference):List<String> =if(!d.other)NOTHING else buildList{
        if(d.apps>0)add(if(d.apps==1)"1 app returns to its old place" else "${d.apps} apps return to their old places")
        d.folders.forEach{add("The folder “$it” comes back")}
        d.wallpapers.forEach{add("Wallpaper: "+if(it==HomeWallpaper.PHOTO)"your photo" else if(it==HomeWallpaper.ANDROID)"the one of your phone" else it)}
        if(d.lostWidgets>0)add(if(d.lostWidgets==1)"1 widget must be added again" else "${d.lostWidgets} widgets must be added again")
        if(isEmpty())add("Settings of your homes")
    }
}
/** Earlier versions: choose one, read what changes, then use it. */
@Composable internal fun VersionsPage(copies:List<SavedLayout.Copy>,wallpaper:@Composable (SavedLayout.Copy)->ImageBitmap?,changes:(SavedLayout.Copy)->List<String>,busy:Boolean,close:()->Unit,use:(SavedLayout.Copy)->Unit,glyph:@Composable (String,Color,Dp)->Unit){
    androidx.activity.compose.BackHandler(onBack=close)
    val scheme=MaterialTheme.colorScheme;val context=LocalContext.current
    var chosen by remember(copies.firstOrNull()?.time){mutableStateOf(copies.firstOrNull()?.time)}
    Column(Modifier.fillMaxSize()){
        PageHead("Earlier versions","Saved on this phone before big changes",close,glyph)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal=4.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            if(copies.isEmpty())Text("Nothing saved yet. The launcher saves a version by itself before a reset, a layout file, an update or a change of pages.",Modifier.padding(16.dp),style=MaterialTheme.typography.bodyMedium,color=scheme.onSurfaceVariant)
            copies.forEach{copy->
                val on=copy.time==chosen
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(scheme.surfaceVariant.copy(alpha=.45f)).then(if(on)Modifier.border(2.dp,scheme.primary,RoundedCornerShape(24.dp)) else Modifier)
                    .selectable(on,role=Role.RadioButton){chosen=copy.time}.padding(10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
                    Box(Modifier.size(44.dp,60.dp).clip(RoundedCornerShape(10.dp)).background(scheme.surfaceVariant)){wallpaper(copy)?.let{Image(it,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)}}
                    Column(Modifier.weight(1f)){
                        val day=if(DateUtils.isToday(copy.time))"Today" else if(DateUtils.isToday(copy.time+DateUtils.DAY_IN_MILLIS))"Yesterday" else DateUtils.formatDateTime(context,copy.time,DateUtils.FORMAT_SHOW_DATE)
                        Text(day+", "+DateFormat.getTimeFormat(context).format(copy.time),style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.SemiBold)
                        Text(VersionWords.why(copy),style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)
                    }
                    if(on)glyph("check",scheme.primary,22.dp)
                }
            }
            copies.firstOrNull{it.time==chosen}?.let{copy->
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(scheme.surfaceVariant.copy(alpha=.45f)).padding(18.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                    Text("What changes",Modifier.semantics{heading()},style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.SemiBold);remember(copy,busy){changes(copy)}.forEach{Text(it,style=MaterialTheme.typography.bodyMedium)}
                }
                Row(Modifier.padding(horizontal=6.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){glyph("clock",scheme.primary,20.dp);Text("How it looks now is saved first, so you can return to it.",style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)}
            }
        }
        copies.firstOrNull{it.time==chosen}?.let{copy->PageButtons("Cancel","Use this version",busy,changes(copy)!=VersionWords.NOTHING,close){use(copy)}}
    }
}
