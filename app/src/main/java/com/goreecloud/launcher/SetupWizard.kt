package com.goreecloud.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Choices beyond plain preferences. Nothing is applied before the person finishes. A null wallpaper keeps the current one. */
internal data class SetupExtras(val workHome:Boolean=false,val workMode:String="frequent",val personalWallpaper:String?=null,val workWallpaper:String?=null,
    val weather:Boolean=false,val fahrenheit:Boolean=true,val counts:Boolean=false,val chooseDefault:Boolean=false){
    fun pack()=arrayListOf<Any>(workHome,workMode,personalWallpaper.orEmpty(),workWallpaper.orEmpty(),weather,fahrenheit,counts)
    companion object{
        fun unpack(v:List<Any>)=SetupExtras(v[0] as Boolean,v[1] as String,(v[2] as String).ifEmpty{null},(v[3] as String).ifEmpty{null},v[4] as Boolean,v[5] as Boolean,v[6] as Boolean)
    }
}
/** What the phone offers. [workReady] means a Work home already exists, [workFound] that one can be set up now. */
internal data class SetupState(val fresh:Boolean,val isDefaultLauncher:Boolean,val workFound:Boolean,val workReady:Boolean,val workCertain:Boolean,val personalWallpaper:String,val workWallpaper:String,val weatherReady:Boolean,val countsReady:Boolean,val workMode:String)

private val optionsSaver=Saver<SetupOptions,ArrayList<Any>>(
    save={ArrayList(it.values().flatMap{(k,v)->listOf(k,v)})},
    restore={SetupOptions.from(it.chunked(2).associate{entry->entry[0] as String to entry[1]})})
private val extrasSaver=Saver<SetupExtras,ArrayList<Any>>(save={it.pack()},restore={SetupExtras.unpack(it)})
internal val setupSteps=listOf("Welcome","Your homes","Wallpaper","Your apps","Look","At a glance","Gestures","Ready")
private fun modeLabel(mode:String)=when(mode){"frequent"->"Most used";"recent"->"Most recent";else->"Manual"}
private fun gestureLabel(action:String)=SetupOptions.gestureLabel(action)
private val soft=Color.White.copy(alpha=.88f)

/** First-run setup: one continuous picture that already shows the chosen wallpaper, with plain rows instead of cards. */
@Composable
internal fun SetupWizard(initial:SetupOptions,state:SetupState,onSkip:()->Unit,onFinish:(SetupOptions,SetupExtras)->Unit){
    var step by rememberSaveable{mutableIntStateOf(0)}
    var options by rememberSaveable(stateSaver=optionsSaver){mutableStateOf(initial)}
    var extras by rememberSaveable(stateSaver=extrasSaver){mutableStateOf(SetupExtras(workHome=state.workFound&&state.workCertain&&!state.workReady,workMode=state.workMode,personalWallpaper=HomeWallpaper.DEFAULT_PERSONAL.takeIf{state.fresh}))}
    var workTab by rememberSaveable{mutableStateOf(false)}
    var confirmSkip by rememberSaveable{mutableStateOf(false)}
    val context=LocalContext.current
    val hasWork=state.workReady||extras.workHome
    val showWork=hasWork&&workTab&&step in 2..3
    val shownName=if(showWork)extras.workWallpaper?:state.workWallpaper else extras.personalWallpaper?:state.personalWallpaper
    val design=HomeWallpaper.design(shownName,showWork).takeIf{it>=0}?:HomeWallpaper.design(HomeWallpaper.default(showWork),showWork)
    val picture by produceState<ImageBitmap?>(null,design){value=withContext(Dispatchers.IO){runCatching{WallpaperCollection.load(context,design,540,1200).asImageBitmap()}.getOrNull()}}
    BackHandler{if(step>0)step-- else confirmSkip=true}
    MaterialTheme(colorScheme=launcherColorScheme(context,false),typography=MaterialTheme.typography,shapes=MaterialTheme.shapes){
    CompositionLocalProvider(LocalContentColor provides Color.White){
    Box(Modifier.fillMaxSize().background(Color(0xFF0B141B))){
        picture?.let{Image(it,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)}
        val shade=when(step){0->listOf(Color(0x33060B10),Color(0x66060B10),Color(0xE6060B10));2->listOf(Color(0x99060B10),Color(0x40060B10),Color(0xD9060B10));else->listOf(Color(0xCC060B10),Color(0xD1060B10),Color(0xEB060B10))}
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(shade)))
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal=24.dp,vertical=8.dp)){
            Row(Modifier.fillMaxWidth().heightIn(min=48.dp),verticalAlignment=Alignment.CenterVertically){
                Row(Modifier.weight(1f).semantics{contentDescription="Step ${step+1} of ${setupSteps.size}: ${setupSteps[step]}"},horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    setupSteps.indices.forEach{i->Box(Modifier.size(width=if(i==step)24.dp else 8.dp,height=6.dp).clip(CircleShape).background(Color.White.copy(alpha=if(i<=step)1f else .35f)))}
                }
                TextButton(onClick={confirmSkip=true}){Text("Skip setup",color=Color.White)}
            }
            AnimatedContent(step,Modifier.weight(1f).fillMaxWidth(),transitionSpec={fadeIn(tween(240)) togetherWith fadeOut(tween(140))},label="Setup step"){now->
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical=12.dp),verticalArrangement=if(now==0)Arrangement.spacedBy(14.dp,Alignment.Bottom) else Arrangement.spacedBy(14.dp)){
                    when(now){
                        0->{
                            LauncherMark(84.dp)
                            Text("GoreeCloud Launcher",style=MaterialTheme.typography.displaySmall,fontWeight=FontWeight.SemiBold,modifier=Modifier.semantics{heading()})
                            Text("One launcher. A home for your life and a home for your work.",style=MaterialTheme.typography.titleMedium,color=soft)
                            Text("No account, ads or analytics. Search stays on this phone; optional AI sends only a question you explicitly approve.",style=MaterialTheme.typography.bodyMedium,color=soft)
                        }
                        1->{
                            StepTitle("Your homes",when{state.workReady->"Personal and Work each have their own home.";state.workFound->"This phone has a Work profile. Give it its own home."; else->"You have one profile, so you get one Personal home with up to ${Workspace.PAGE_LIMIT} pages."})
                            HomesPreview(hasWork,extras.personalWallpaper?:state.personalWallpaper,extras.workWallpaper?:state.workWallpaper)
                            if(state.workFound&&!state.workReady)SwitchRow("Set up a Work home","Its own apps, dock, drawer, widgets and wallpaper. Swipe sideways to switch.",extras.workHome){extras=extras.copy(workHome=it)}
                            if(state.workFound&&!state.workReady&&!state.workCertain)Text("This Android version cannot confirm the profile type. Turn it on only if it is your Work profile.",style=MaterialTheme.typography.bodySmall,color=soft)
                            Text(if(hasWork)"Apps never cross between the two. Universal Search finds both." else "If you add a Work profile later, the launcher offers to set up its home.",style=MaterialTheme.typography.bodyMedium,color=soft)
                        }
                        2->{
                            StepTitle("Pick a wallpaper",if(hasWork)"Each home has ten of its own. Your lock screen does not change." else "Ten originals. Your lock screen does not change.")
                            if(hasWork)HomeSwitch(workTab){workTab=it}
                            Spacer(Modifier.weight(1f,fill=false).heightIn(min=120.dp))
                            Text(WallpaperCollection.designs[design].name,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.SemiBold)
                            LazyRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                                val designs=WallpaperCollection.forProfile(showWork)
                                items(designs.size,key={designs[it]}){position->
                                    val i=designs[position];val chosen=i==design;val name=WallpaperCollection.designs[i].name
                                    val preview by produceState<ImageBitmap?>(null,i){value=withContext(Dispatchers.IO){runCatching{WallpaperCollection.load(context,i,135,300).asImageBitmap()}.getOrNull()}}
                                    Box(Modifier.size(76.dp,136.dp).clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha=.12f)).then(if(chosen)Modifier.border(3.dp,Color.White,RoundedCornerShape(18.dp)) else Modifier)
                                        .selectable(selected=chosen,role=Role.RadioButton,onClick={extras=if(showWork)extras.copy(workWallpaper=name) else extras.copy(personalWallpaper=name)}).semantics{contentDescription="Wallpaper $name"}){
                                        preview?.let{Image(it,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)}
                                    }
                                }
                            }
                        }
                        3->{
                            StepTitle("Your apps","Choose which apps the home screen shows. Ranking counts only what you open here, on this phone.")
                            if(hasWork)HomeSwitch(workTab){workTab=it}
                            val mode=if(showWork)extras.workMode else options.homeMode
                            listOf("frequent" to "The apps you open most come first.","recent" to "The apps you opened last come first.","manual" to "You place every app yourself.").forEach{(id,detail)->
                                ChoiceRow(modeLabel(id),detail,mode==id){if(showWork)extras=extras.copy(workMode=id) else options=options.copy(homeMode=id)}
                            }
                        }
                        4->{
                            StepTitle("Look","Change any of this later in Launcher Settings.")
                            NumberChoices("Home columns",HomeDefaults.columnRange.toList(),options.columns){options=options.copy(columns=it)}
                            NumberChoices("Home rows",HomeDefaults.rowRange.toList(),options.rows){options=options.copy(rows=it)}
                            SwitchRow("Dock","Frosted glass at the bottom of each home",options.dock){options=options.copy(dock=it)}
                            if(options.dock)NumberChoices("Dock apps per page",DockLayout.slotRange.toList(),options.dockSlots){options=options.copy(dockSlots=it)}
                            NumberChoices("Icon size (dp)",SetupOptions.sizes,options.iconSize){options=options.copy(iconSize=it)}
                            OptionChoices("Icon shape",SetupOptions.shapes,options.shape,{it.replaceFirstChar{c->c.uppercase()}}){options=options.copy(shape=it)}
                            SwitchRow("App names","Below the icons",options.labels){options=options.copy(labels=it)}
                            OptionChoices("Menus and settings",listOf("light","dark"),if(options.light)"light" else "dark",{if(it=="light")"Light" else "Dark"}){options=options.copy(light=it=="light")}
                        }
                        5->{
                            StepTitle("At a glance","GoreeCloud Glance is on Personal"+if(hasWork)", Work Brief on Work." else ".")
                            if(state.weatherReady)Text("Local weather is on.",style=MaterialTheme.typography.bodyLarge)
                            else{
                                SwitchRow("Local weather","Android asks for approximate location. Open-Meteo gets a rounded position only while Home is visible.",extras.weather){extras=extras.copy(weather=it)}
                                if(extras.weather)OptionChoices("Temperature",listOf("f","c"),if(extras.fahrenheit)"f" else "c",{if(it=="f")"Fahrenheit" else "Celsius"}){extras=extras.copy(fahrenheit=it=="f")}
                            }
                            if(state.countsReady)Text("Notification counts are on.",style=MaterialTheme.typography.bodyLarge)
                            else SwitchRow("Notification counts","Shows how many wait in each app. Android opens its own access page afterwards. Messages are never read.",extras.counts){extras=extras.copy(counts=it)}
                        }
                        6->{
                            StepTitle("Try the gestures","Practice here. Nothing opens.")
                            GesturePractice()
                            Text("Swipe up on your real home for all apps, down for Universal Search. Hold an empty spot to edit.",style=MaterialTheme.typography.bodyMedium,color=soft)
                        }
                        else->{
                            StepTitle("Ready","This is what you chose.")
                            SummaryRow("Homes",if(hasWork)"Personal and Work" else "Personal")
                            SummaryRow("Wallpaper",(extras.personalWallpaper?:if(state.personalWallpaper==HomeWallpaper.ANDROID)"Unchanged" else state.personalWallpaper)+if(hasWork)" · "+(extras.workWallpaper?:state.workWallpaper) else "")
                            SummaryRow("Apps",modeLabel(options.homeMode)+if(hasWork)" · Work: ${modeLabel(extras.workMode)}" else "")
                            SummaryRow("Grid","${options.rows} rows × ${options.columns} columns · ${if(options.dock)"${options.dockSlots} apps in the dock" else "no dock"}")
                            SummaryRow("Glance",listOfNotNull("Local weather".takeIf{extras.weather||state.weatherReady},"Notification counts".takeIf{extras.counts||state.countsReady}).joinToString(" and ").ifEmpty{"Time and date"})
                            SummaryRow("Your layout",if(state.fresh)"Starts with your essential apps" else "Existing apps, pages and widgets stay")
                            if(options.homeMode=="manual")Text("Manual removes the local launch history.",style=MaterialTheme.typography.bodySmall,color=soft)
                        }
                    }
                }
            }
            SetupActions(step,state,{step=it},{options=SetupOptions(light=initial.light);extras=extras.copy(workMode="frequent");step=setupSteps.lastIndex}){choose->onFinish(options,extras.copy(chooseDefault=choose))}
        }
    }}}
    if(confirmSkip)GlassDialog(onDismissRequest={confirmSkip=false},title={Text("Skip setup?")},text={Text("Nothing you chose here is applied. A new installation starts with the recommended defaults. You can open Setup Wizard again in Launcher Settings.")},
        confirmButton={TextButton(onClick={confirmSkip=false;onSkip()}){Text("Skip")}},dismissButton={TextButton(onClick={confirmSkip=false}){Text("Keep going")}})
}
@Composable private fun SetupActions(step:Int,state:SetupState,go:(Int)->Unit,recommended:()->Unit,finish:(Boolean)->Unit){
    val main=ButtonDefaults.buttonColors(containerColor=Color.White,contentColor=Color(0xFF0B141B))
    Column(Modifier.fillMaxWidth().padding(top=10.dp),verticalArrangement=Arrangement.spacedBy(2.dp),horizontalAlignment=Alignment.CenterHorizontally){
        when(step){
            0->{
                Button(onClick={go(1)},modifier=Modifier.fillMaxWidth().heightIn(min=54.dp),colors=main){Text("Get started")}
                TextButton(onClick=recommended){Text("Review recommended settings",color=Color.White)}
            }
            setupSteps.lastIndex->{
                Button(onClick={finish(!state.isDefaultLauncher)},modifier=Modifier.fillMaxWidth().heightIn(min=54.dp),colors=main){Text(if(state.isDefaultLauncher)"Finish setup" else "Set as default launcher")}
                Row{
                    TextButton(onClick={go(step-1)}){Text("Back",color=Color.White)}
                    if(!state.isDefaultLauncher)TextButton(onClick={finish(false)}){Text("Finish setup without changing default",color=Color.White)}
                }
            }
            else->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically){
                TextButton(onClick={go(step-1)},modifier=Modifier.heightIn(min=54.dp)){Text("Back",color=Color.White)}
                Button(onClick={go(step+1)},modifier=Modifier.weight(1f).heightIn(min=54.dp),colors=main){Text("Continue")}
            }
        }
    }
}
@Composable private fun StepTitle(title:String,detail:String){
    Text(title,style=MaterialTheme.typography.displaySmall,fontWeight=FontWeight.SemiBold,modifier=Modifier.semantics{heading()})
    Text(detail,style=MaterialTheme.typography.bodyLarge,color=soft)
}
/** Two small pictures of the homes, with the wallpapers they really use. */
@Composable private fun HomesPreview(work:Boolean,personalName:String,workName:String){
    val context=LocalContext.current
    Row(Modifier.fillMaxWidth().padding(vertical=6.dp),horizontalArrangement=Arrangement.spacedBy(16.dp,Alignment.CenterHorizontally)){
        for(isWork in if(work)listOf(false,true) else listOf(false)){
            val name=if(isWork)workName else personalName
            val design=HomeWallpaper.design(name,isWork).takeIf{it>=0}?:HomeWallpaper.design(HomeWallpaper.default(isWork),isWork)
            val image by produceState<ImageBitmap?>(null,design){value=withContext(Dispatchers.IO){runCatching{WallpaperCollection.load(context,design,270,540).asImageBitmap()}.getOrNull()}}
            Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){
                Box(Modifier.size(118.dp,220.dp).clip(RoundedCornerShape(24.dp)).background(Color.White.copy(alpha=.12f)).border(1.5.dp,Color.White.copy(alpha=.55f),RoundedCornerShape(24.dp))){
                    image?.let{Image(it,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)}
                    Column(Modifier.fillMaxSize().padding(10.dp)){
                        Box(Modifier.fillMaxWidth().height(if(isWork)34.dp else 26.dp).clip(RoundedCornerShape(9.dp)).background(Color.White.copy(alpha=.42f)))
                        Spacer(Modifier.weight(1f))
                        repeat(2){Row(Modifier.fillMaxWidth().padding(bottom=7.dp),horizontalArrangement=Arrangement.SpaceBetween){repeat(4){Box(Modifier.size(17.dp).clip(RoundedCornerShape(5.dp)).background(Color.White.copy(alpha=.82f)))}}}
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha=.42f)).padding(5.dp),horizontalArrangement=Arrangement.SpaceBetween){repeat(4){Box(Modifier.size(15.dp).clip(RoundedCornerShape(5.dp)).background(Color.White.copy(alpha=.92f)))}}
                    }
                }
                Text(if(isWork)"Work" else "Personal",style=MaterialTheme.typography.titleSmall)
            }
        }
    }
}
@Composable private fun HomeSwitch(work:Boolean,select:(Boolean)->Unit)=OptionChoices(null,listOf("p","w"),if(work)"w" else "p",{if(it=="w")"Work" else "Personal"}){select(it=="w")}
@Composable private fun ChoiceRow(title:String,detail:String,chosen:Boolean,action:()->Unit){
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).selectable(selected=chosen,role=Role.RadioButton,onClick=action).padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
        Column(Modifier.weight(1f)){Text(title,style=MaterialTheme.typography.titleLarge,fontWeight=if(chosen)FontWeight.SemiBold else FontWeight.Normal);Text(detail,style=MaterialTheme.typography.bodyMedium,color=soft)}
        RadioButton(chosen,null,colors=RadioButtonDefaults.colors(selectedColor=Color.White,unselectedColor=soft))
    }
}
@Composable private fun SwitchRow(title:String,detail:String,checked:Boolean,change:(Boolean)->Unit){
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).toggleable(checked,role=Role.Switch,onValueChange=change).semantics{contentDescription=title;stateDescription=if(checked)"On" else "Off"}.padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
        Column(Modifier.weight(1f)){Text(title,style=MaterialTheme.typography.titleMedium);Text(detail,style=MaterialTheme.typography.bodyMedium,color=soft)}
        Switch(checked,null,colors=SwitchDefaults.colors(checkedTrackColor=Color.White,checkedThumbColor=Color(0xFF0B141B),uncheckedTrackColor=Color.Transparent,uncheckedThumbColor=Color.White,uncheckedBorderColor=Color.White))
    }
}
@Composable private fun Pill(label:String,chosen:Boolean,description:String,modifier:Modifier,action:()->Unit){
    Box(modifier.heightIn(min=48.dp).clip(CircleShape).selectable(selected=chosen,role=Role.RadioButton,onClick=action).semantics{contentDescription=description}.padding(vertical=4.dp).clip(CircleShape)
        .background(if(chosen)Color.White else Color.White.copy(alpha=.14f)).heightIn(min=40.dp).padding(horizontal=16.dp),contentAlignment=Alignment.Center){
        Text(label,color=if(chosen)Color(0xFF0B141B) else Color.White,style=MaterialTheme.typography.labelLarge,maxLines=1)
    }
}
@Composable private fun NumberChoices(label:String,values:List<Int>,selected:Int,change:(Int)->Unit){
    Column(verticalArrangement=Arrangement.spacedBy(2.dp)){
        Text(label,style=MaterialTheme.typography.titleSmall)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){values.forEach{n->Pill(n.toString(),n==selected,"$label: $n",Modifier.weight(1f)){change(n)}}}
    }
}
@Composable private fun OptionChoices(title:String?,values:List<String>,selected:String,label:(String)->String,change:(String)->Unit){
    Column(verticalArrangement=Arrangement.spacedBy(2.dp)){
        if(title!=null)Text(title,style=MaterialTheme.typography.titleSmall)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){values.forEach{v->Pill(label(v),v==selected,if(title==null)label(v) else "$title: ${label(v)}",Modifier){change(v)}}}
    }
}
@Composable private fun SummaryRow(title:String,detail:String){
    Row(Modifier.fillMaxWidth().padding(vertical=4.dp),horizontalArrangement=Arrangement.spacedBy(16.dp)){
        Text(title,Modifier.width(96.dp),style=MaterialTheme.typography.titleSmall,color=soft);Text(detail,Modifier.weight(1f),style=MaterialTheme.typography.bodyLarge)
    }
}
@Composable private fun InfoCard(title:String,detail:String){
    Column(Modifier.fillMaxWidth().padding(vertical=6.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){Text(title,style=MaterialTheme.typography.titleSmall);Text(detail,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)}
}
@Composable internal fun LauncherTips(){
    listOf(
        "Open the drawer" to "Swipe up on the home screen, with the recommended gesture selected.",
        "Universal Search" to "Swipe down on empty home space to search apps, shortcuts, contacts, settings and the web in one place. The search key opens the first result.",
        "Return home" to "Swipe down from the top of the app list, or use Android navigation.",
        "Customize a page" to "Long-press empty home space. Home Editor has GoreeCloud AI, Wallpapers, Widgets and Settings.",
        "Organize your apps" to "Long-press an app for pinning, favorites, personalization and app info.",
        "Reorder pages" to "In Home Editor, drag the active preview after a long press, or use its arrow controls.",
        "Protect your layout" to "Settings → Privacy & recovery saves a local layout copy. Widgets and usage history are excluded."
    ).forEach{(title,detail)->InfoCard(title,detail)}
}
@Composable internal fun GesturePractice(){
    var up by rememberSaveable{mutableStateOf(false)}
    var down by rememberSaveable{mutableStateOf(false)}
    var hold by rememberSaveable{mutableStateOf(false)}
    val ink=LocalContentColor.current
    run{
        Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Box(Modifier.fillMaxWidth().height(168.dp).clip(RoundedCornerShape(28.dp)).background(ink.copy(alpha=.08f)).border(1.dp,ink.copy(alpha=.28f),RoundedCornerShape(28.dp))
                .semantics{contentDescription="Practice gestures"}
                .pointerInput(Unit){detectTapGestures(onLongPress={hold=true})}
                .pointerInput(Unit){var dy=0f;detectVerticalDragGestures(onDragStart={dy=0f},onVerticalDrag={change,amount->change.consume();dy+=amount},onDragEnd={if(dy< -40.dp.toPx())up=true;if(dy>40.dp.toPx())down=true})},contentAlignment=Alignment.Center){
                Text("Swipe up or down\nLong-press here",style=MaterialTheme.typography.titleSmall,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
            }
            // Buttons provide an equivalent accessible learning path; they do not navigate the launcher.
            listOf(Triple("Swipe up",up,{up=true}),Triple("Swipe down",down,{down=true}),Triple("Long press",hold,{hold=true})).forEach{(label,done,action)->
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(if(done)"✓  $label" else label,Modifier.weight(1f));TextButton(onClick=action,colors=ButtonDefaults.textButtonColors(contentColor=ink)){Text(if(done)"Done" else "Mark learned")}}
            }
        }
    }
}
@Composable internal fun TipsPage(close:()->Unit){
    BackHandler(onBack=close)
    Column(Modifier.fillMaxSize()){
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text("Launcher Tips",style=MaterialTheme.typography.headlineSmall,modifier=Modifier.weight(1f));TextButton(onClick=close){Text("Close")}}
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)){GesturePractice();LauncherTips()}
    }
}
/** The approved app icon, from the same files as the installed icon. Like Android, it shows the middle 72 of the 108 units. */
@Composable internal fun LauncherMark(size:Dp){
    Box(Modifier.size(size).clip(RoundedCornerShape(size*2/7)),contentAlignment=Alignment.Center){
        val whole=Modifier.requiredSize(size*1.5f)
        Image(painterResource(R.drawable.launcher_background),null,whole)
        Image(painterResource(R.drawable.launcher_foreground),"GoreeCloud Launcher",whole)
    }
}
