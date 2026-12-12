package com.goreecloud.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.launch
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val optionsSaver=Saver<SetupOptions,ArrayList<Any>>(
    save={ArrayList(it.values().flatMap{(k,v)->listOf(k,v)})},
    restore={SetupOptions.from(it.chunked(2).associate{entry->entry[0] as String to entry[1]})})
private val steps=listOf("Welcome","Home layout","App selection","Appearance","Wallpaper","App drawer","Gestures","Tips","Review")
private fun modeLabel(mode:String)=when(mode){"frequent"->"Most used";"recent"->"Recently used";else->"Manual"}
private fun gestureLabel(action:String)=SetupOptions.gestureLabel(action)

@Composable
internal fun SetupWizard(initial:SetupOptions,fresh:Boolean,isDefaultLauncher:Boolean,onSkip:()->Unit,onFinish:(SetupOptions,Boolean,Boolean)->Unit){
    var step by rememberSaveable{mutableIntStateOf(0)}
    var options by rememberSaveable(stateSaver=optionsSaver){mutableStateOf(initial)}
    var wallpaperChoice by rememberSaveable{mutableIntStateOf(-1)}
    var wallpaperApplied by rememberSaveable{mutableIntStateOf(-1)}
    var wallpaperApplying by remember{mutableStateOf(false)}
    var wallpaperError by remember{mutableStateOf(false)}
    val wallpaperScope=rememberCoroutineScope()
    val wallpaperContext=LocalContext.current
    var confirmSkip by rememberSaveable{mutableStateOf(false)}
    val scheme=MaterialTheme.colorScheme
    BackHandler {if(!wallpaperApplying){if(step>0)step-- else confirmSkip=true}}
    Column(Modifier.fillMaxSize()){
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            Text("Setup Wizard",style=MaterialTheme.typography.titleMedium,modifier=Modifier.weight(1f))
            TextButton(enabled=!wallpaperApplying,onClick={confirmSkip=true}){Text("Skip setup")}
        }
        LinearProgressIndicator(progress={(step+1)/steps.size.toFloat()},color=scheme.primary,trackColor=scheme.primaryContainer,modifier=Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(5.dp)))
        Text("STEP ${step+1} OF ${steps.size}",style=MaterialTheme.typography.labelMedium,color=scheme.primary,modifier=Modifier.padding(top=14.dp,bottom=8.dp))
        key(step){
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom=14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                when(step){
                    0->{
                        Image(painterResource(R.drawable.launcher_foreground),"GoreeCloud Launcher",Modifier.size(76.dp).clip(RoundedCornerShape(19.dp)).background(androidx.compose.ui.res.colorResource(R.color.launcher_brand_background)))
                        Text("Make it yours.",style=MaterialTheme.typography.headlineLarge,fontWeight=FontWeight.Bold)
                        Text("Welcome to GoreeCloud Launcher. A private, customizable home for your Android device.",style=MaterialTheme.typography.bodyLarge)
                        InfoCard("Your device. Your choices.","No account, advertising or analytics. Search stays on-device by default; optional AI sends only a question you explicitly approve. You choose whether to keep local app launch history.")
                        InfoCard(if(fresh)"A clean starting point" else "Keep your current home",if(fresh)"Two pages, 6 rows × 5 columns, up to ten apps above a five-app dock. Page two starts empty." else "Setup changes only the preferences you choose. Existing shortcuts, pages and widgets are not replaced.")
                        OutlinedButton(onClick={options=SetupOptions(light=initial.light,layoutMode=initial.layoutMode);step=steps.lastIndex},modifier=Modifier.fillMaxWidth()){Text("Review recommended settings")}
                        Text("Or continue through each step to customize your setup.",style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)
                    }
                    1->{
                        StepTitle("Design your home","Choose the grid that fits your screen. You can change it later.")
                        Text("Launcher layout mode",style=MaterialTheme.typography.titleMedium)
                        LauncherModePicker(options.layoutMode){options=options.copy(layoutMode=it)}
                        if(options.layoutMode!=LauncherLayoutMode.STANDARD)InfoCard("Standard layout is retained","Home shortcuts, folders, dock and widgets are preserved for Standard Mode. The settings below configure that saved layout.")
                        ToggleCard("Show dock","Keep essential apps within reach",options.dock){options=options.copy(dock=it)}
                        if(options.dock){
                            NumberChoices("Dock apps per page",DockLayout.slotRange.toList(),options.dockSlots){options=options.copy(dockSlots=it)}
                            Text("Up to ${options.dockSlots} apps per page. The dock automatically spaces the apps you pin.",style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)
                        }
                        NumberChoices("Home rows",HomeDefaults.rowRange.toList(),options.rows){options=options.copy(rows=it)}
                        NumberChoices("Home columns",HomeDefaults.columnRange.toList(),options.columns){options=options.copy(columns=it)}
                        HomePreview(options.columns,options.rows,options.dock,options.light,fresh,options.dockSlots)
                        Text(if(fresh)"Starts with ${HomeDefaults.homeCount(options.columns)} apps if available, and a second empty home screen." else "Existing shortcuts and page count stay intact. Grid density changes how they are displayed.",style=MaterialTheme.typography.bodySmall)
                    }
                    2->{
                        StepTitle("Choose your home apps","Select how the first page is populated.")
                        ChoiceCard("Manual · recommended for privacy","Keep a stable layout that you edit yourself.",options.homeMode=="manual"){options=options.copy(homeMode="manual")}
                        ChoiceCard("Most used","Rank apps by how frequently you launch them through this launcher.",options.homeMode=="frequent"){options=options.copy(homeMode="frequent")}
                        ChoiceCard("Recently used","Show apps most recently launched through this launcher.",options.homeMode=="recent"){options=options.copy(homeMode="recent")}
                        InfoCard("Local and optional","Automatic modes keep counts and timestamps on this device only. No system usage permission. Manual clears that history. Editing recommended shortcuts switches to Manual.")
                    }
                    3->{
                        StepTitle("Choose your style","Choose your launcher theme and icon appearance.")
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                            for(light in listOf(true,false)){
                                Column(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).selectable(selected=options.light==light,role=Role.RadioButton,onClick={options=options.copy(light=light)}).background(scheme.surfaceContainerHigh).padding(12.dp),horizontalAlignment=Alignment.CenterHorizontally){
                                    HomePreview(5,6,true,light,false,options.dockSlots)
                                    RadioButton(selected=options.light==light,onClick=null)
                                    Text(if(light)"Light" else "Dark")
                                }
                            }
                        }
                        NumberChoices("Icon size (dp)",SetupOptions.sizes,options.iconSize){options=options.copy(iconSize=it)}
                        OptionChips("Icon shape",SetupOptions.shapes,options.shape,{it.replaceFirstChar{c->c.uppercase()}}){options=options.copy(shape=it)}
                        ToggleCard("App labels","Show app names below icons",options.labels){options=options.copy(labels=it)}
                    }
                    4->{
                        StepTitle("Make it your wallpaper","Choose a design and apply it now, or continue without changing your wallpaper.")
                        LazyRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                            itemsIndexed(WallpaperCollection.designs){i,design->
                                val preview by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null,i){
                                    value=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default){WallpaperCollection.render(i,160,352).asImageBitmap()}
                                }
                                Column(Modifier.width(128.dp).selectable(selected=wallpaperChoice==i,enabled=!wallpaperApplying,role=Role.RadioButton,onClick={wallpaperChoice=i;wallpaperError=false}).padding(3.dp)){
                                    Box(Modifier.fillMaxWidth().aspectRatio(.62f).clip(RoundedCornerShape(14.dp)).background(scheme.surfaceVariant).border(if(wallpaperChoice==i)3.dp else 0.dp,if(wallpaperChoice==i)scheme.primary else Color.Transparent,RoundedCornerShape(14.dp))){preview?.let{Image(it,design.name,Modifier.fillMaxSize(),contentScale=androidx.compose.ui.layout.ContentScale.Crop)}}
                                    Text(design.name,style=MaterialTheme.typography.labelSmall,maxLines=2)
                                }
                            }
                        }
                        Text(if(wallpaperChoice>=0)"Selected: ${WallpaperCollection.designs[wallpaperChoice].name}" else "Select a design below to enable Apply.",style=MaterialTheme.typography.bodyMedium)

                    }
                    5->{
                        StepTitle("Keep your drawer clean","Choose grid density and optional tools.")
                        NumberChoices("Drawer rows",HomeDefaults.rowRange.toList(),options.drawerRows){options=options.copy(drawerRows=it)}
                        NumberChoices("Drawer columns",HomeDefaults.columnRange.toList(),options.drawerColumns){options=options.copy(drawerColumns=it)}
                        ToggleCard("Show categories","Off by default. Use the toolbar to categorize at any time.",options.categories){options=options.copy(categories=it)}
                        InfoCard("App search","Hidden when the drawer opens. Tap the search icon to filter installed apps.")
                        InfoCard("Quick access","Sort, favorites, categories, search and settings stay in the drawer toolbar.")
                    }
                    6->{
                        StepTitle("Navigate naturally","Set the actions for your home screen gestures.")
                        OptionChips("Swipe up",SetupOptions.gesturesFor("swipe_up"),options.up,::gestureLabel){options=options.copy(up=it)}
                        OptionChips("Swipe down",SetupOptions.gestures,options.down,::gestureLabel){options=options.copy(down=it)}
                        OptionChips("Double tap",SetupOptions.gesturesFor("double_tap"),options.doubleTap,::gestureLabel){options=options.copy(doubleTap=it)}
                        InfoCard("Recommended","Swipe up opens all apps. Swipe down on home pulls down Universal Search; swipe down at the top of the drawer closes it. Long-press empty home space opens Home Editor.")
                    }
                    7->{StepTitle("A few things to try","Practice gestures here without changing your actual home.");GesturePractice();LauncherTips()}
                    else->{
                        StepTitle("You're ready","Review your preferences before saving.")
                        InfoCard("Launcher layout mode",LauncherLayoutMode.labels.getValue(options.layoutMode))
                        InfoCard("Home"," ${options.rows} rows × ${options.columns} columns · ${modeLabel(options.homeMode)} · dock ${if(options.dock)"${options.dockSlots} apps" else "off"} · ${if(options.light)"Light" else "Dark"} theme")
                        InfoCard("App drawer","${options.drawerRows} rows × ${options.drawerColumns} columns · app search hidden by default · categories ${if(options.categories)"on" else "off"}")
                        InfoCard("Gestures","Swipe up: ${gestureLabel(options.up)} · Swipe down: ${gestureLabel(options.down)} · Double tap: ${gestureLabel(options.doubleTap)}")
                        InfoCard("Your layout",if(fresh)"Two home screens, second workspace empty; up to ${HomeDefaults.homeCount(options.columns)} apps seeded above the dock." else "Existing app shortcuts, pages and widgets are retained. Changing automatic/manual selection changes which shortcuts are displayed.")
                        if(options.homeMode=="manual")Text("Saving Manual removes any local launch history.",style=MaterialTheme.typography.bodySmall)
                        Text(if(wallpaperApplied>=0)"Wallpaper: ${WallpaperCollection.designs[wallpaperApplied].name}" else "Wallpaper: unchanged",style=MaterialTheme.typography.bodyMedium)
                        TextButton(onClick={step=4}){Text("Choose wallpaper") }
                        InfoCard("Default launcher",if(isDefaultLauncher)"GoreeCloud Launcher is already your default home." else "Set GoreeCloud Launcher as your default home to open it whenever you use Android’s Home gesture or button. Android opens Home app settings; choose GoreeCloud Launcher there. You can also keep your current launcher.")
                    }
                }
            }
        }
        HorizontalDivider()
        if(step==4){
                        if(wallpaperChoice<0){
                            Text("Select a wallpaper to apply it, or continue to keep your current wallpaper.",style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)
                        }else OutlinedButton(enabled=!wallpaperApplying,onClick={
                            val chosen=wallpaperChoice
                            if(chosen !in WallpaperCollection.designs.indices||wallpaperApplying)return@OutlinedButton
                            wallpaperApplying=true;wallpaperError=false
                            wallpaperScope.launch{
                                try{
                                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO){
                                        val wm=android.app.WallpaperManager.getInstance(wallpaperContext)
                                        check(wm.isWallpaperSupported&&wm.isSetWallpaperAllowed)
                                        val bitmap=WallpaperCollection.render(chosen,1440,3168)
                                        try{check(wm.setBitmap(bitmap,null,false,android.app.WallpaperManager.FLAG_SYSTEM)>0)}finally{bitmap.recycle()}
                                    }
                                    wallpaperApplied=chosen
                                }catch(e:kotlinx.coroutines.CancellationException){throw e}catch(e:Exception){wallpaperError=true}finally{wallpaperApplying=false}
                            }
                        },modifier=Modifier.fillMaxWidth().semantics{contentDescription="Apply selected wallpaper"}){Text(if(wallpaperApplying)"Applying…" else if(wallpaperApplied==wallpaperChoice&&wallpaperChoice>=0)"Applied · apply again" else "Apply to home screen")}
                        if(wallpaperError)Text("Could not apply wallpaper. Android may restrict wallpaper changes. Try again or keep your current wallpaper.",color=scheme.error,style=MaterialTheme.typography.bodySmall)
        }
        if(step==steps.lastIndex){
            Column(Modifier.fillMaxWidth().padding(top=12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                if(!isDefaultLauncher){
                    Button(onClick={onFinish(options,false,true)},modifier=Modifier.fillMaxWidth()){Text("Set as default launcher")}
                    OutlinedButton(onClick={onFinish(options,false,false)},modifier=Modifier.fillMaxWidth()){Text("Finish setup without changing default")}
                }else{
                    Button(onClick={onFinish(options,false,false)},modifier=Modifier.fillMaxWidth()){Text("Finish setup")}
                }
                TextButton(onClick={step--},modifier=Modifier.align(Alignment.CenterHorizontally)){Text("Back")}
            }
        }else{
            Row(Modifier.fillMaxWidth().padding(top=12.dp),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically){
                if(step>0)OutlinedButton(enabled=!wallpaperApplying,onClick={step--}){Text("Back")}
                Button(enabled=!wallpaperApplying,onClick={step++},modifier=Modifier.weight(1f)){Text(if(step==0)"Get started" else "Continue")}
            }
        }
    }
    if(confirmSkip)AlertDialog(onDismissRequest={confirmSkip=false},title={Text("Skip setup?")},text={Text("Unfinished preferences stay unchanged. Any wallpaper you already applied is kept. On a new installation the recommended defaults are used. You can reopen Setup Wizard in Launcher Settings.")},confirmButton={TextButton(onClick=onSkip){Text("Skip")}},dismissButton={TextButton(onClick={confirmSkip=false}){Text("Keep setting up")}})
}
@Composable private fun StepTitle(title:String,detail:String){
    Text(title,style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold)
    Text(detail,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
}
@Composable private fun InfoCard(title:String,detail:String){
    Column(Modifier.fillMaxWidth().padding(vertical=6.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){Text(title,style=MaterialTheme.typography.titleSmall);Text(detail,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)}
}
@Composable private fun ChoiceCard(title:String,detail:String,selected:Boolean,action:()->Unit){
    val scheme=MaterialTheme.colorScheme
    Surface(shape=RoundedCornerShape(12.dp),color=if(selected)scheme.primary.copy(alpha=.10f)else scheme.background,modifier=Modifier.fillMaxWidth().selectable(selected=selected,role=Role.RadioButton,onClick=action)){
        Row(Modifier.padding(14.dp),verticalAlignment=Alignment.CenterVertically){RadioButton(selected,null);Column(Modifier.weight(1f).padding(start=8.dp)){Text(title,style=MaterialTheme.typography.titleMedium);Text(detail,style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)}}
    }
}
@Composable private fun ToggleCard(title:String,detail:String,checked:Boolean,change:(Boolean)->Unit){
    Surface(color=MaterialTheme.colorScheme.background){
        Row(Modifier.fillMaxWidth().padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
            Column(Modifier.weight(1f)){Text(title,style=MaterialTheme.typography.titleSmall);Text(detail,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
            Switch(checked=checked,onCheckedChange=change,modifier=Modifier.semantics{contentDescription=title})
        }
    }
}
@Composable private fun NumberChoices(label:String,values:List<Int>,selected:Int,change:(Int)->Unit){
    Text(label,style=MaterialTheme.typography.titleSmall)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){values.forEach{n->FilterChip(selected=n==selected,onClick={change(n)},label={Text(n.toString())},modifier=Modifier.weight(1f).heightIn(min=48.dp).semantics{contentDescription="$label: $n"})}}
}
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun OptionChips(title:String,values:List<String>,selected:String,label:(String)->String,change:(String)->Unit){
    Text(title,style=MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){values.forEach{v->FilterChip(selected=v==selected,onClick={change(v)},label={Text(label(v))})}}
}
@Composable private fun HomePreview(columns:Int,rows:Int,dock:Boolean,light:Boolean,fresh:Boolean,dockSlots:Int){
    val scheme=MaterialTheme.colorScheme
    val preview=launcherColorScheme(LocalContext.current,light)
    val bg=preview.background
    val ink=preview.onSurface
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(bg).padding(12.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
        repeat(rows){r->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){repeat(columns){Box(Modifier.weight(1f).height(24.dp),contentAlignment=Alignment.Center){Box(Modifier.size(20.dp).clip(RoundedCornerShape(7.dp)).background(ink.copy(alpha=if(r>=rows-2).72f else .10f)))}}}}
        if(dock)Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(ink.copy(alpha=.10f)).padding(5.dp),horizontalArrangement=Arrangement.spacedBy(5.dp)){repeat(DockLayout.slots(dockSlots)){Box(Modifier.weight(1f).height(12.dp).clip(RoundedCornerShape(4.dp)).background(ink.copy(alpha=.65f)))}}
    }
    if(fresh)Text("Illustrative grid · two pages",style=MaterialTheme.typography.labelSmall,color=scheme.onSurfaceVariant)
}
@Composable internal fun LauncherTips(){
    listOf(
        "Open the drawer" to "Swipe up on the home screen, with the recommended gesture selected.",
        "Universal Search" to "Swipe down on empty home space to pull down the search panel, Search is separate from the drawer; tap the drawer search icon for app filtering only.",
        "Return home" to "Swipe down from the top of the app list, or use Android navigation.",
        "Customize a page" to "Long-press empty home space. Home Editor has Wallpapers, Launcher Settings, Widgets and a plus button.",
        "Organize your apps" to "Long-press an app for pinning, favorites, personalization and app info.",
        "Reorder pages" to "In Home Editor, drag the active preview after a long press, or use its arrow controls.",
        "Protect your layout" to "Settings → Privacy & recovery saves a local layout copy. Widgets and usage history are excluded."
    ).forEach{(title,detail)->InfoCard(title,detail)}
}
@Composable internal fun GesturePractice(){
    var up by rememberSaveable{mutableStateOf(false)}
    var down by rememberSaveable{mutableStateOf(false)}
    var hold by rememberSaveable{mutableStateOf(false)}
    val scheme=MaterialTheme.colorScheme
    Surface(shape=RoundedCornerShape(22.dp),color=scheme.primary.copy(alpha=.12f)){
        Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text("Gesture practice",style=MaterialTheme.typography.titleMedium)
            Box(Modifier.fillMaxWidth().height(144.dp).clip(RoundedCornerShape(16.dp)).background(scheme.surface)
                .semantics{contentDescription="Practice gestures"}
                .pointerInput(Unit){detectTapGestures(onLongPress={hold=true})}
                .pointerInput(Unit){var dy=0f;detectVerticalDragGestures(onDragStart={dy=0f},onVerticalDrag={change,amount->change.consume();dy+=amount},onDragEnd={if(dy< -40.dp.toPx())up=true;if(dy>40.dp.toPx())down=true})},contentAlignment=Alignment.Center){
                Text("Swipe up or down\nLong-press here",style=MaterialTheme.typography.titleSmall,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
            }
            // Buttons provide an equivalent accessible learning path; they do not navigate the launcher.
            listOf(Triple("Swipe up",up,{up=true}),Triple("Swipe down",down,{down=true}),Triple("Long press",hold,{hold=true})).forEach{(label,done,action)->
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(if(done)"✓  $label" else label,Modifier.weight(1f));TextButton(onClick=action){Text(if(done)"Done" else "Mark learned")}}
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
