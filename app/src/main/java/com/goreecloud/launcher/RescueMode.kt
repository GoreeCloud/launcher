package com.goreecloud.launcher

import android.graphics.drawable.Drawable
import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** An app in Rescue Mode, read straight from Android. [space] names the profile of apps that are not personal. */
internal class RescueApp(val key:String,val label:String,val space:String?,val icon:()->Drawable?)

/** A simple home for when the normal one failed to start several times. It never needs the layout, a wallpaper, a widget or a network. */
internal object Rescue {
    /** Widgets stay in the layout but are not loaded until the person turns them on again. */
    const val NO_WIDGETS="widgets_off_since_rescue"
    const val FIRST=8
    /** The person's own apps in the order of the dock and Home, and always Android's settings. Broken values count as empty. */
    fun firstApps(values:Map<String,*>,available:List<String>,settings:String?):List<String>{
        val own=available.filterNot(WorkSpace::isWork);val known=own.toSet()
        fun tiles(key:String)=Workspace.decode(values[key] as? String?:"")
        val placed=(listOf("dock")+(0 until Workspace.MAX_PAGES).map(Workspace::pageKey)).flatMap(::tiles).flatMap{if(it.startsWith("folder:"))tiles("members_$it") else listOf(it)}
        val last=settings?.takeIf{it in known}
        return (placed+own).filter{it in known&&it!=last}.distinct().take(FIRST-if(last==null)0 else 1)+listOfNotNull(last)
    }
    fun search(apps:List<RescueApp>,words:String)=words.trim().let{w->if(w.isEmpty())apps else apps.filter{it.label.contains(w,true)}.sortedByDescending{it.label.startsWith(w,true)}}
    /** Is there anything that could be left out? */
    fun hasWidgets(values:Map<String,*>)=SavedLayout.widgets(values).isNotEmpty()||(listOf(HomeCompanions.GLANCE)+if(WorkSpace.serial(values)==null)emptyList() else WorkSpace.widgets.toList()).any{HomeCompanions.enabled(values,it)}
}

/** The lighthouse over the sea of the launcher's icon, drawn in code so that no picture can be missing or broken. */
private object Lighthouse {
    const val WIDTH=390f
    fun path(d:String)=PathParser().parsePathString(d).toPath()
    val night=Brush.verticalGradient(0f to Color(0xFF0B1233),.6f to Color(0xFF1D2460),1f to Color(0xFF4A3AA0),startY=0f,endY=226f)
    val dawn=Brush.verticalGradient(0f to Color(0xFF6D5BE8),.5f to Color(0xFFF0719B),1f to Color(0xFFFFC36B),startY=0f,endY=226f)
    val sea=Brush.verticalGradient(listOf(Color(0xFF1B5C86),Color(0xFF072640)),223f,322f)
    val seaDawn=Brush.verticalGradient(listOf(Color(0xFF2BA6B8),Color(0xFF0C4A73)),223f,322f)
    val light=Brush.horizontalGradient(0f to Color(0x00FFE6A6),.55f to Color(0x57FFE6A6),1f to Color(0xEBFFF1C4),startX=-60f,endX=292f)
    val stone=Brush.horizontalGradient(0f to Color.White,.55f to Color(0xFFE4E8FF),1f to Color(0xFF9AA3D4),startX=276f,endX=308f)
    val band=Brush.horizontalGradient(listOf(Color(0xFFFF8FAE),Color(0xFFB23462)),276f,308f)
    val lamp=Brush.radialGradient(0f to Color(0xFFFFF6D8),.35f to Color(0xB3FFE08A),1f to Color(0x00FFE08A),center=Offset(292f,118f),radius=38f)
    val glow=Brush.verticalGradient(listOf(Color(0xF2FFE9B0),Color(0x00FFE9B0)),223f,300f)
    val stars=listOf(38f to 44f,84f to 82f,121f to 36f,163f to 98f,196f to 52f,236f to 30f,349f to 46f,366f to 104f,58f to 128f,18f to 96f)
    val hills by lazy{path("M0 224V205C34 196 58 190 92 197C132 205 158 210 204 203C240 198 262 207 298 212C330 216 362 207 390 199V224Z")}
    val beam by lazy{path("M292 118L-60 52V176Z")}
    val shine by lazy{path("M100 223H156L142 300H114Z")}
    val rock by lazy{path("M238 232C250 216 268 212 280 211C296 208 318 212 330 220C340 224 348 229 352 233C316 240 268 240 238 232Z")}
    val tower by lazy{path("M282 132H302L308 212H276Z")}
    val bands by lazy{path("M280.4 152H303.6L304.8 168H279.2ZM278.1 184H305.9L307.1 200H276.9Z")}
    val roof by lazy{path("M279 110L292 97L305 110Z")}
    fun DrawScope.scene(dawning:Float,sweep:Float){
        val dark=1f-dawning
        drawRect(night,size=Size(WIDTH,226f))
        stars.forEachIndexed{i,(x,y)->drawCircle(Color.White,1f+i%3*.15f,Offset(x,y),alpha=.5f+i%4*.12f)}
        if(dawning>0f)clipRect(0f,0f,WIDTH,224f){drawRect(dawn,size=Size(WIDTH,226f),alpha=dawning);drawCircle(Color(0xFFFFF3CB),40f,Offset(128f,206f+70f*dark),alpha=dawning)}
        drawPath(hills,Color(0xFF2A2470))
        drawRect(sea,Offset(0f,223f),Size(WIDTH,99f));if(dawning>0f){drawRect(seaDawn,Offset(0f,223f),Size(WIDTH,99f),alpha=dawning);drawPath(shine,glow,alpha=dawning)}
        if(dark>0f){
            val spark=(.45f+.5f*sweep)*dark
            listOf(Triple(264f,312f,236f) to 1f,Triple(272f,300f,246f) to .7f,Triple(258f,288f,257f) to .5f,Triple(276f,296f,268f) to .35f).forEach{(l,a)->drawLine(Color(0xFFFFE9B0),Offset(l.first,l.third),Offset(l.second,l.third),2f,StrokeCap.Round,alpha=a*spark)}
            rotate(-9f+22f*sweep,Offset(292f,118f)){drawPath(beam,light,alpha=dark)};drawCircle(lamp,38f,Offset(292f,118f),alpha=dark)
        }
        drawPath(rock,Color(0xFF101A3E));drawPath(tower,stone);drawPath(bands,band)
        drawRoundRect(Color(0xFF39438A),Offset(276f,127f),Size(32f,6f),androidx.compose.ui.geometry.CornerRadius(2f))
        drawRoundRect(Color(0xFFFFF3CB),Offset(283f,109f),Size(18f,18f),androidx.compose.ui.geometry.CornerRadius(2f))
        for(x in listOf(288f,296f))drawLine(Color(0xFF39438A),Offset(x,109f),Offset(x,127f),1.6f)
        drawPath(roof,Color(0xFFB23462));drawCircle(Color(0xFFFFD884),2.4f,Offset(292f,96f))
        for((a,b,y)in listOf(Triple(18f,66f,250f),Triple(150f,212f,262f),Triple(44f,92f,280f),Triple(318f,366f,272f)))drawLine(Color.White,Offset(a,y),Offset(b,y),1.5f,StrokeCap.Round,alpha=.16f)
    }
}
/** [base] is the line of the picture that stands at the lower edge: 322 shows the sea, 262 mostly the tower. */
@Composable private fun LighthouseView(dawning:()->Float,still:Boolean,base:Float,modifier:Modifier){
    // The light stops turning with the screen, and rests when the device asks for less movement.
    val sweep=if(still)null else rememberInfiniteTransition(label="Lighthouse").animateFloat(0f,1f,infiniteRepeatable(tween(9000,easing=FastOutSlowInEasing),RepeatMode.Reverse),label="Light")
    Canvas(modifier){
        val s=maxOf(size.width/Lighthouse.WIDTH,size.height/base)
        clipRect{withTransform({translate(size.width-Lighthouse.WIDTH*s,size.height-base*s);scale(s,s,Offset.Zero)}){with(Lighthouse){scene(dawning().coerceIn(0f,1f),sweep?.value?:.4f)}}}
    }
}
/** The scene above, or beside on a wide screen, and the page that lies over it. */
@Composable private fun RescueFrame(dawning:()->Float,still:Boolean,base:Float,share:Float,page:@Composable ColumnScope.()->Unit){
    val scheme=MaterialTheme.colorScheme;val large=LocalDensity.current.fontScale>1.3f
    BoxWithConstraints(Modifier.fillMaxSize().background(scheme.background)){
        if(maxWidth>maxHeight)Row(Modifier.fillMaxSize()){
            LighthouseView(dawning,still,322f,Modifier.weight(.4f).fillMaxHeight())
            Column(Modifier.weight(.6f).fillMaxHeight().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal=22.dp,vertical=12.dp),content=page)
        }else{
            val height=minOf(maxWidth*(share/Lighthouse.WIDTH),maxHeight*if(large).22f else .40f)
            LighthouseView(dawning,still,base,Modifier.fillMaxWidth().height(height))
            Column(Modifier.fillMaxSize().padding(top=height-30.dp).clip(RoundedCornerShape(topStart=30.dp,topEnd=30.dp)).background(scheme.background)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal+WindowInsetsSides.Bottom)).padding(start=22.dp,end=22.dp,top=24.dp,bottom=6.dp),content=page)
        }
    }
}
@Composable private fun RescueIcon(app:RescueApp,size:Dp){
    val px=with(LocalDensity.current){size.roundToPx()}.coerceIn(1,384)
    val picture by produceState<ImageBitmap?>(null,app,px){value=withContext(Dispatchers.IO){runCatching{app.icon()?.toBitmap(px,px)?.asImageBitmap()}.getOrNull()}}
    Box(Modifier.size(size)){picture?.let{Image(it,null,Modifier.fillMaxSize())}}
}
/** The first page. [back] is what is said when Home works again; then nothing on it can be used any more. */
@Composable private fun RescueFirst(apps:List<RescueApp>,back:String?,starting:Boolean,open:(RescueApp)->Unit,search:()->Unit,again:()->Unit,more:()->Unit,dawning:()->Float,still:Boolean,glyph:@Composable (String,Color,Dp)->Unit){
    val scheme=MaterialTheme.colorScheme
    RescueFrame(dawning,still,322f,322f){
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())){
            Column(Modifier.semantics{if(back!=null)liveRegion=LiveRegionMode.Polite}){
                Text(if(back!=null)"Your Home is back" else "Rescue Mode",Modifier.semantics{heading()},style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.SemiBold)
                Text(back?:"Your Home stopped three times while starting. Your layout is saved, and your apps work as always.",Modifier.padding(top=6.dp),style=MaterialTheme.typography.bodyLarge,color=scheme.onSurfaceVariant)
            }
            Column(Modifier.padding(top=24.dp).heightIn(min=180.dp).then(if(back!=null)Modifier.clearAndSetSemantics{} else Modifier),verticalArrangement=Arrangement.spacedBy(20.dp)){
                apps.chunked(4).forEach{line->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    line.forEach{app->Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).clickable(enabled=back==null&&!starting,role=Role.Button){open(app)}.semantics(mergeDescendants=true){},horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(6.dp)){
                        RescueIcon(app,58.dp);Text(app.label,style=MaterialTheme.typography.labelLarge,fontWeight=FontWeight.Normal,maxLines=1,overflow=TextOverflow.Ellipsis,textAlign=TextAlign.Center)
                    }}
                    repeat(4-line.size){Spacer(Modifier.weight(1f))}
                }}
            }
            Row(Modifier.padding(top=24.dp,bottom=12.dp).fillMaxWidth().heightIn(min=54.dp).clip(RoundedCornerShape(27.dp)).background(scheme.surfaceVariant).then(if(back==null)Modifier.clickable(enabled=!starting,role=Role.Button,onClick=search) else Modifier.clearAndSetSemantics{}).padding(horizontal=18.dp),
                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){glyph("search",scheme.onSurfaceVariant,21.dp);Text("Search all apps",style=MaterialTheme.typography.bodyLarge,color=scheme.onSurfaceVariant)}
        }
        if(back==null){
            Button(again,Modifier.fillMaxWidth().heightIn(min=54.dp),enabled=!starting){Text(if(starting)"Starting your Home" else "Start my Home again",style=MaterialTheme.typography.titleMedium,textAlign=TextAlign.Center)}
            TextButton(more,Modifier.fillMaxWidth().heightIn(min=48.dp),enabled=!starting){Text("More ways back",style=MaterialTheme.typography.titleSmall)}
        }else Spacer(Modifier.height(102.dp))
    }
}
@Composable private fun RescueSearch(apps:List<RescueApp>?,close:()->Unit,open:(RescueApp)->Unit,glyph:@Composable (String,Color,Dp)->Unit){
    BackHandler(onBack=close)
    val scheme=MaterialTheme.colorScheme;var words by remember{mutableStateOf("")};val focus=remember{FocusRequester()}
    val found=remember(apps,words){Rescue.search(apps.orEmpty(),words)}
    LaunchedEffect(Unit){runCatching{focus.requestFocus()}}
    Column(Modifier.fillMaxSize().background(scheme.background).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal=16.dp)){
        Row(Modifier.padding(vertical=10.dp).fillMaxWidth().heightIn(min=54.dp).clip(RoundedCornerShape(27.dp)).background(scheme.surfaceVariant).padding(start=4.dp,end=18.dp),verticalAlignment=Alignment.CenterVertically){
            IconButton(close,Modifier.semantics{contentDescription="Back to Rescue Mode"}){glyph("back",scheme.onSurface,23.dp)}
            BasicTextField(words,{words=it.take(80)},Modifier.weight(1f).focusRequester(focus).semantics{contentDescription="Search all apps"},singleLine=true,textStyle=MaterialTheme.typography.bodyLarge.copy(color=scheme.onSurface),cursorBrush=SolidColor(scheme.primary),
                keyboardOptions=KeyboardOptions(imeAction=ImeAction.Go),keyboardActions=KeyboardActions(onGo={if(words.isNotBlank())found.firstOrNull()?.let(open)}),
                decorationBox={field->Box(contentAlignment=Alignment.CenterStart){if(words.isEmpty())Text("Search all apps",style=MaterialTheme.typography.bodyLarge,color=scheme.onSurfaceVariant);field()}})
        }
        if(apps!=null&&found.isEmpty())Text("No app has this name.",Modifier.padding(16.dp).semantics{liveRegion=LiveRegionMode.Polite},style=MaterialTheme.typography.bodyLarge,color=scheme.onSurfaceVariant)
        LazyColumn(Modifier.weight(1f)){items(found,key={it.key}){app->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(role=Role.Button){open(app)}.padding(horizontal=8.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)){
                RescueIcon(app,42.dp);Column(Modifier.weight(1f)){Text(app.label,style=MaterialTheme.typography.bodyLarge,maxLines=1,overflow=TextOverflow.Ellipsis);app.space?.let{Text(it,style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)}}
            }
        }}
    }
}
@Composable private fun WayBack(kind:String,title:String,detail:String,line:Boolean,glyph:@Composable (String,Color,Dp)->Unit,action:()->Unit){
    val scheme=MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clickable(role=Role.Button,onClick=action).padding(vertical=11.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)){
        glyph(kind,scheme.primary,25.dp);Column(Modifier.weight(1f)){Text(title,style=MaterialTheme.typography.bodyLarge,fontWeight=FontWeight.Medium);Text(detail,style=MaterialTheme.typography.bodyMedium,color=scheme.onSurfaceVariant)}
    }
    if(line)HorizontalDivider(color=scheme.outlineVariant)
}
/** What can be done. A way that does not exist on this phone is not listed. */
internal class RescueWays(val widgets:Boolean,val newest:SavedLayout.Copy?,val setup:Boolean,val last:Long?)
@Composable private fun RescueMore(ways:RescueWays,close:()->Unit,again:()->Unit,without:()->Unit,versions:()->Unit,reset:()->Unit,other:()->Unit,still:Boolean,glyph:@Composable (String,Color,Dp)->Unit){
    BackHandler(onBack=close)
    val scheme=MaterialTheme.colorScheme;val context=LocalContext.current
    @Composable fun Head(text:String,top:Dp)=Text(text,Modifier.padding(top=top).semantics{heading()},style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.SemiBold,color=scheme.primary)
    Box(Modifier.fillMaxSize()){
        RescueFrame({0f},still,262f,216f){
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())){
                Text("More ways back",Modifier.padding(bottom=14.dp).semantics{heading()},style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.SemiBold)
                Head("Keeps your layout",0.dp)
                WayBack("home","Start my Home again","Nothing changes",ways.widgets,glyph,again)
                if(ways.widgets)WayBack("widgets","Start without widgets","They stay saved until you turn them on again",false,glyph,without)
                if(ways.newest!=null||ways.setup)Head("Changes your layout, with Undo",16.dp)
                ways.newest?.let{copy->
                    val day=if(DateUtils.isToday(copy.time))"today" else if(DateUtils.isToday(copy.time+DateUtils.DAY_IN_MILLIS))"yesterday" else DateUtils.formatDateTime(context,copy.time,DateUtils.FORMAT_SHOW_DATE)
                    WayBack("clock","Use an earlier version","Newest: $day, "+VersionWords.why(copy).replaceFirstChar{it.lowercase()},ways.setup,glyph,versions)
                }
                if(ways.setup)WayBack("reset","Reset to my setup","How it looks now is saved first",false,glyph,reset)
                Head("Outside the launcher",16.dp)
                WayBack("launch","Choose another Home app","Opens Android’s settings",false,glyph,other)
            }
            Text((ways.last?.let{"Stopped three times, last at "+DateFormat.getTimeFormat(context).format(it)+"."}?:"Stopped three times.")+" This stays on your phone. Nothing was sent.",Modifier.padding(vertical=12.dp),style=MaterialTheme.typography.bodyMedium,color=scheme.onSurfaceVariant)
        }
        IconButton(close,Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top+WindowInsetsSides.Start)).padding(8.dp).size(48.dp).semantics{contentDescription="Back to Rescue Mode"}){glyph("back",Color.White,25.dp)}
    }
}
/** "", "search", "more", "versions" or "reset". [versionPage] draws the last two with the launcher's own pages. */
@Composable internal fun RescueScreen(page:String,show:(String)->Unit,all:List<RescueApp>?,first:List<RescueApp>,ways:RescueWays,still:Boolean,open:(RescueApp)->Unit,start:()->Unit,without:()->Unit,other:()->Unit,versionPage:@Composable (String)->Unit,glyph:@Composable (String,Color,Dp)->Unit){
    var starting by remember{mutableStateOf<(()->Unit)?>(null)};val dawn=remember{Animatable(0f)}
    // The night gives way to morning, then the real Home starts.
    LaunchedEffect(starting){starting?.let{then->if(still)dawn.snapTo(1f) else dawn.animateTo(1f,tween(900,easing=FastOutSlowInEasing));then()}}
    when(page){
        "search"->RescueSearch(all,{show("")},open,glyph)
        "more"->RescueMore(ways,{show("")},{show("");starting=start},{show("");starting=without},{show("versions")},{show("reset")},other,still,glyph)
        "versions","reset"->Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal=16.dp,vertical=8.dp)){versionPage(page)}
        else->{BackHandler{};RescueFirst(first,null,starting!=null,open,{show("search")},{starting=start},{show("more")},{dawn.value},still,glyph)}
    }
}
/** Shown over the real Home once it has been drawn. A tap ends it at once. */
@Composable internal fun Homecoming(words:String,first:List<RescueApp>,still:Boolean,done:()->Unit,glyph:@Composable (String,Color,Dp)->Unit){
    val gone=remember{Animatable(0f)};val end by rememberUpdatedState(done)
    // The time begins when Home stands behind it, also on a slow phone.
    LaunchedEffect(Unit){repeat(3){withFrameNanos{}};delay(2200);if(!still)gone.animateTo(1f,tween(560,easing=FastOutSlowInEasing));end()}
    BackHandler{end()}
    Box(Modifier.fillMaxSize().graphicsLayer{alpha=1f-gone.value;translationY=if(still)0f else gone.value*48.dp.toPx()}.clickable(remember{MutableInteractionSource()},null,onClickLabel="Show Home"){end()}){
        RescueFirst(first,words,false,{},{},{},{},{1f},true,glyph)
    }
}
