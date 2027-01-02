package com.goreecloud.launcher

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import android.app.ActivityOptions
import kotlinx.coroutines.flow.first
import android.app.Activity
import com.goreecloud.ui.material3.GoreeAccent
import com.goreecloud.ui.material3.GoreeCloudExpressiveTheme
import android.app.WallpaperManager
import androidx.compose.ui.layout.ContentScale
import android.app.role.RoleManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.*
import android.content.pm.PackageManager
import android.content.pm.ApplicationInfo
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.core.view.WindowInsetsControllerCompat
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import kotlin.math.abs
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeoutOrNull
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.drawable.toDrawable
import androidx.core.content.edit
import androidx.core.net.toUri
import android.util.AtomicFile
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.CancellationException
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.Collator
import java.text.DateFormat
import java.util.*

private data class InstalledApp(val key: String, val label: String, val plain: Drawable, val originalLabel:String, val category:String){
    private var shaped:Pair<String,Drawable>?=null
    /** The app's picture, in one shape with the others when Icon masking is on. */
    val icon:Drawable get(){
        val shape=IconMask.shape
        if(shape==IconMask.OFF)return plain
        return shaped?.takeIf{it.first==shape}?.second?:MaskedIcon(plain,shape).also{shaped=shape to it}
    }
}
private data class SearchApp(val app:InstalledApp,val entry:SearchDiscovery.Entry)
private data class RelatedApps(val profiles:Set<String>,val available:Set<String>,val entries:List<SearchApp>)
/** Where security problems of every GoreeCloud app go until GoreeCloud Support runs by itself. */
internal const val SECURITY_FORM="https://github.com/GoreeCloud/support/security/advisories/new"
private const val HOST_ID = 7401
private const val BIND = 41
private const val CONFIGURE = 42
private const val FOLDER_STYLE_NOTE="Style choices apply to every folder."

class HomeActivity : ComponentActivity() {
    private val rawPrefs by lazy { getSharedPreferences("local_home", MODE_PRIVATE) }
    /** Personal and Work are pages 0 and 1 of this view while a Work home exists. */
    private val prefs by lazy { ScopedPreferences(rawPrefs) }
    private data class DragTarget(val key:String,val source:String,val bounds:Rect)
    private data class DragHooks(val accepts:(String)->Boolean,val start:(String,String,androidx.compose.ui.geometry.Offset,Rect)->Unit,
        val move:(androidx.compose.ui.geometry.Offset)->Unit,val end:()->Unit,val cancel:()->Unit,
        val acceptsSwipe:(String)->Boolean)
    private val dragTargets=mutableMapOf<Any,DragTarget>()
    private var dragHooks:DragHooks?=null
    private var touchTarget:DragTarget?=null
    /** A finger can drift slightly before the hold completes; the item stays available once its menu opens. */
    private var driftTarget:DragTarget?=null
    private var touchPoint=androidx.compose.ui.geometry.Offset.Zero
    private fun beginHold(){
        if(touchTarget==null&&driftTarget!=null){touchTarget=driftTarget;touchOrigin=touchPoint}
        iconHoldActive=touchTarget!=null
    }
    private var touchOrigin=androidx.compose.ui.geometry.Offset.Zero
    private var touchTime=0L
    private var dragCaptured=false
    private var iconHoldActive by mutableStateOf(false)
    private var iconSwipeGate:IconSwipeGate?=null
    private var iconSwipeCaptured=false
    private fun iconSwipeAction(key:String):String?{
        val target=prefs.getString("app_swipe_up:$key",null)?:return null
        if(!Personalization.valid("app_swipe_up:$key",target))return null
        if(app(key)==null||app(target)==null||appLocked(key)||key in list("hidden")||target in list("hidden"))return null
        return target
    }
    private fun layoutLocked()=prefs.getBoolean(WorkspaceEditLock.KEY,false)
    private fun allowLayoutEdit():Boolean {
        if(!layoutLocked())return true
        toast("Home and dock editing is locked. Unlock in Launcher Settings.")
        return false
    }
    private fun resetIconSwipe(){iconSwipeGate=null;iconSwipeCaptured=false}

    override fun dispatchTouchEvent(event:android.view.MotionEvent):Boolean {
        val point=androidx.compose.ui.geometry.Offset(event.x,event.y)
        val hooks=dragHooks
        touchPoint=point
        when(event.actionMasked){
            android.view.MotionEvent.ACTION_DOWN->{
                if(dragCaptured||iconHoldActive)hooks?.cancel()
                dragCaptured=false;iconHoldActive=false
                touchOrigin=point;touchTime=event.eventTime
                driftTarget=null;touchTarget=dragTargets.values.firstOrNull{hooks?.accepts(it.source)==true&&it.bounds.contains(point)}
                resetIconSwipe()
                val target=touchTarget
                if(target!=null&&hooks?.acceptsSwipe(target.source)==true&&iconSwipeAction(target.key)!=null){
                    iconSwipeGate=IconSwipeGate(android.view.ViewConfiguration.get(this).scaledTouchSlop.toFloat(),52f*resources.displayMetrics.density,android.view.ViewConfiguration.getLongPressTimeout().toLong())
                }
            }
            android.view.MotionEvent.ACTION_MOVE->{
                if(dragCaptured){hooks?.move(point);return true}
                val target=touchTarget
                if(iconSwipeCaptured){
                    if(event.pointerCount!=1||target==null||hooks?.acceptsSwipe(target.source)!=true)iconSwipeGate?.cancel()
                    else iconSwipeGate?.move(point.x-touchOrigin.x,point.y-touchOrigin.y,event.eventTime-touchTime)
                    return true
                }
                if(target!=null&&hooks?.acceptsSwipe(target.source)==true&&iconSwipeGate?.move(point.x-touchOrigin.x,point.y-touchOrigin.y,event.eventTime-touchTime,event.pointerCount!=1)==true){
                    val cancel=android.view.MotionEvent.obtain(event)
                    cancel.action=android.view.MotionEvent.ACTION_CANCEL
                    try{super.dispatchTouchEvent(cancel)}finally{cancel.recycle()}
                    iconSwipeCaptured=true
                    return true
                }
                if(target!=null&&hooks!=null){
                    val slop=android.view.ViewConfiguration.get(this).scaledTouchSlop.toFloat()
                    when(DragTouchGate(android.view.ViewConfiguration.getLongPressTimeout().toLong(),slop)
                        .move(event.eventTime-touchTime,point.x-touchOrigin.x,point.y-touchOrigin.y,event.pointerCount!=1)){
                        DragTouchGate.Result.CANCEL->{driftTarget=target.takeIf{event.pointerCount==1};touchTarget=null;resetIconSwipe()}
                        DragTouchGate.Result.CAPTURE->{
                            if(layoutLocked()||!hooks.accepts(target.source)){touchTarget=null;return super.dispatchTouchEvent(event)}
                            val cancel=android.view.MotionEvent.obtain(event)
                            cancel.action=android.view.MotionEvent.ACTION_CANCEL
                            try{super.dispatchTouchEvent(cancel)}finally{cancel.recycle()}
                            dragCaptured=true;touchTarget=null;resetIconSwipe();iconHoldActive=false
                            window.decorView.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                            hooks.start(target.key,target.source,point,target.bounds.translate(point-touchOrigin))
                            return true
                        }
                        DragTouchGate.Result.WAIT->Unit
                    }
                }
            }
            android.view.MotionEvent.ACTION_UP->{
                val target=touchTarget
                val held=iconHoldActive
                touchTarget=null;iconHoldActive=false
                if(held&&!dragCaptured){
                    // A stationary hold opened the menu, not the app. End the original
                    // gesture without allowing its release to become a launch.
                    resetIconSwipe()
                    val cancel=android.view.MotionEvent.obtain(event)
                    cancel.action=android.view.MotionEvent.ACTION_CANCEL
                    try{super.dispatchTouchEvent(cancel)}finally{cancel.recycle()}
                    return true
                }
                if(iconSwipeCaptured){
                    val action=if(target!=null&&hooks?.acceptsSwipe(target.source)==true){
                        iconSwipeGate?.move(point.x-touchOrigin.x,point.y-touchOrigin.y,event.eventTime-touchTime)
                        if(iconSwipeGate?.release()==true)iconSwipeAction(target.key) else null
                    }else null
                    resetIconSwipe()
                    if(action!=null)launchApp(action)
                    return true
                }
                resetIconSwipe()
                if(dragCaptured){dragCaptured=false;hooks?.move(point);hooks?.end();return true}
            }
            android.view.MotionEvent.ACTION_CANCEL,android.view.MotionEvent.ACTION_POINTER_DOWN->{
                touchTarget=null
                if(iconSwipeCaptured){
                    iconSwipeGate?.cancel()
                    if(event.actionMasked==android.view.MotionEvent.ACTION_CANCEL)resetIconSwipe()
                    return true
                }
                resetIconSwipe()
                if(dragCaptured||iconHoldActive){
                    if(iconHoldActive){
                        val cancel=android.view.MotionEvent.obtain(event)
                        cancel.action=android.view.MotionEvent.ACTION_CANCEL
                        try{super.dispatchTouchEvent(cancel)}finally{cancel.recycle()}
                    }
                    hooks?.cancel();dragCaptured=false;iconHoldActive=false;return true
                }
            }
        }
        return super.dispatchTouchEvent(event)
    }
    private fun cancelCapturedDrag(){touchTarget=null;driftTarget=null;dragHooks?.cancel();dragCaptured=false;iconHoldActive=false;resetIconSwipe()}
    private val pinStore by lazy{AppPinStore(this)}
    private val openRouterVault by lazy{OpenRouterVault(this)}
    private var searchSessionAi by mutableStateOf<SearchAi.Config?>(null)
    private var aiConfigVersion by mutableIntStateOf(0)
    private data class PinRequest(val key:String,val mode:String)
    private var pinRequest by mutableStateOf<PinRequest?>(null)
    private val manager by lazy { AppWidgetManager.getInstance(this) }
    private val widgetHost by lazy { LauncherWidgetHost(this, HOST_ID) }
    private var apps by mutableStateOf<List<InstalledApp>>(emptyList())
    private val appIndex by derivedStateOf { apps.associateBy{it.key} }
    private var workSerial by mutableStateOf<Long?>(null)
    private var workAvailable by mutableStateOf(true)
    /** The home on screen. The dock, drawer and app choices follow it. */
    private var activeWork by mutableStateOf(false)
    /** Set while a setting of one home is changed, whichever home is on screen. */
    private var scopeWork by mutableStateOf<Boolean?>(null)
    private var workPrompt by mutableStateOf("")
    private val workIndex by derivedStateOf { workSerial?.let{serial->relatedCatalog?.entries.orEmpty().filter{WorkSpace.owns(it.entry.key,serial)}.associate{it.entry.key to it.app}}.orEmpty() }
    private fun twoHomes()=workSerial!=null
    private fun isWorkPage(page:Int)=twoHomes()&&page==WorkSpace.PAGE
    private fun activePage()=if(isWorkPage(WorkSpace.PAGE)&&(scopeWork?:activeWork))WorkSpace.PAGE else WorkSpace.PERSONAL_PAGE
    private fun dockKey(page:Int=activePage())=if(isWorkPage(page))WorkSpace.DOCK else "dock"
    private fun modeKey(page:Int)=if(isWorkPage(page))WorkSpace.MODE else "home_mode"
    /** Apps that may be placed on the home on screen. */
    private fun homeApps(page:Int=activePage()):List<InstalledApp> =if(isWorkPage(page))workIndex.values.toList() else apps
    private fun pageTitle(index:Int)=if(twoHomes())(if(index==WorkSpace.PAGE)"Work" else "Personal")
        else HomePageSettings.title(index,prefs.getString(HomePageSettings.nameKey(index),null),primaryHomePage())
    private fun crossesHome(item:String?,from:Int?,to:Int):Boolean{
        if(!twoHomes()||WorkSpace.sameHome(item?.takeUnless{it.startsWith("folder:")||isBlock(it)}?.let(WorkSpace::isWork),from?.let(::isWorkPage),isWorkPage(to)))return false
        toast("Personal and Work items stay in their own home");return true
    }
    private fun workUser()=workSerial?.let{getSystemService(android.os.UserManager::class.java).getUserForSerialNumber(it)}
    private data class WorkCandidate(val serial:Long,val certain:Boolean)
    /** Android 15 and later name the profile type. Earlier versions need the person to confirm it. */
    private fun workCandidate():WorkCandidate?=runCatching{
        val launcher=getSystemService(android.content.pm.LauncherApps::class.java);val users=getSystemService(android.os.UserManager::class.java)
        launcher.profiles.filter{it!=android.os.Process.myUserHandle()&&profileAvailable(launcher,it)}.mapNotNull{user->
            val serial=users.getSerialNumberForUser(user)
            when(profileLabel(launcher,user)){
                SearchDiscovery.WORK->WorkCandidate(serial,true)
                SearchDiscovery.OTHER->if(Build.VERSION.SDK_INT<35)WorkCandidate(serial,false) else null
                else->null
            }
        }.let{found->found.filter{it.certain}.ifEmpty{found}.singleOrNull()}
    }.getOrNull()?.takeIf{it.serial>=0}
    private fun applyWork(change:WorkSpace.Change):Boolean{
        val editor=rawPrefs.edit();change.remove.forEach{editor.remove(it)}
        for((key,value)in change.put)when(value){is String->editor.putString(key,value);is Int->editor.putInt(key,value);is Long->editor.putLong(key,value);is Boolean->editor.putBoolean(key,value)}
        return editor.commit()
    }
    private fun createWorkHome(done:()->Unit){
        if(!allowLayoutEdit())return
        if(prefs.getInt("pending_widget",-1)>=0){toast("Finish the current widget first");return}
        val candidate=workCandidate()?:run{toast("Work profile is not available. Turn it on and try again.");return}
        lifecycleScope.launch{
            val found=withContext(Dispatchers.IO){relatedApps()}
            val available=found.entries.map{it.entry.key}.filter{WorkSpace.owns(it,candidate.serial)}
            val saved=!twoHomes()&&applyWork(WorkSpace.create(rawPrefs.all,candidate.serial,available,WorkSpace.preferredDock(available),prefs.getInt("dock_slots",DockLayout.DEFAULT_SLOTS)))
            if(!saved){toast("Could not set up the Work home");return@launch}
            rawPrefs.edit{putString(TipGuide.WAITING,TipGuide.with(rawPrefs.getString(TipGuide.WAITING,null),Tip.WORK))}
            workSerial=candidate.serial;workAvailable=true;profileRevision++;revision++;done()
        }
    }
    /** [gone] is true only when Android confirms the profile no longer exists. Pausing Work never comes here. */
    private fun eraseWorkHome(gone:Boolean){
        val serial=workSerial?:return
        if(prefs.getInt("pending_widget",-1)>=0&&prefs.getInt("pending_page",-1)==WorkSpace.PAGE)clearPending(true)
        val before=rawPrefs.all;val erased=WorkSpace.erase(before,serial)
        val change=if(gone)erased else WorkSpace.Change(erased.put-WorkSpace.REMOVED+(WorkSpace.ASKED to true),erased.remove-WorkSpace.ASKED+WorkSpace.REMOVED)
        if(!applyWork(change)){toast("Could not remove the Work home");return}
        java.io.File(filesDir,HomeWallpaper.photoFile(true)).delete();java.io.File(filesDir,HomeWallpaper.draftFile(true)).delete()
        if(photoPlacing?.work==true)photoPlacing=null
        WorkSpace.widgetIds(before).forEach{runCatching{widgetHost.deleteAppWidgetId(it)}}
        workSerial=null;activeWork=false;profileRevision++;revision++
        if(undoVersion!=null)undoVersion=null
        lifecycleScope.launch{savedVersions=withContext(Dispatchers.IO){versions.forgetWork();versions.all()}}
        if(gone)workPrompt="removed"
    }
    private fun workGone():Boolean{
        val serial=workSerial?:return false
        return runCatching{getSystemService(android.os.UserManager::class.java).getUserForSerialNumber(serial)==null}.getOrDefault(false)
    }
    /** An unknown answer counts as existing, so a failed lookup never erases history. */
    private fun forgetGoneProfiles(){
        val users=getSystemService(android.os.UserManager::class.java)
        val changes=WorkSpace.forgetGone(rawPrefs.all){serial->runCatching{users.getUserForSerialNumber(serial)!=null}.getOrDefault(true)}
        if(changes.isNotEmpty())rawPrefs.edit{changes.forEach{(key,value)->putString(key,value)}}
    }
    private fun pauseWork(pause:Boolean){
        val user=workUser()
        if(user==null||Build.VERSION.SDK_INT<28||!runCatching{getSystemService(android.os.UserManager::class.java).requestQuietModeEnabled(pause,user)}.getOrDefault(false))
            toast(if(isDefaultHome())"Use Android settings to ${if(pause)"pause" else "turn on"} Work" else "Set GoreeCloud Launcher as your default home first")
    }
    private val weatherSession=GlanceWeather.Session()
    private val weatherPermission=registerForActivityResult(ActivityResultContracts.RequestPermission()){granted->
        if(!granted){weatherSession.clear();toast("Allow approximate location to get local weather")}
        revision++
    }
    private fun saveWeather(enabled:Boolean,fahrenheit:Boolean):Boolean{
        val editor=prefs.edit()
        GlanceWeather.keys.forEach{editor.remove(it)}
        editor.putBoolean(GlanceWeather.ENABLED,enabled)
        if(enabled){editor.putBoolean(GlanceWeather.CONSENT,true);editor.putBoolean(GlanceWeather.FAHRENHEIT,fahrenheit)}
        if(!editor.commit()){toast("Could not save weather settings");return false}
        weatherSession.clear();revision++
        if(enabled&&!WeatherLocation.granted(this))weatherPermission.launch(android.Manifest.permission.ACCESS_COARSE_LOCATION)
        return true
    }
    private data class WeatherDisplay(val reading:GlanceWeather.Reading?=null,val stale:Boolean=false,val status:String="Updating…")
    @Composable private fun automaticWeather(visible:Boolean,authorized:Boolean,fahrenheit:Boolean):State<WeatherDisplay>{
        LaunchedEffect(authorized){if(!authorized)weatherSession.clear()}
        return produceState(WeatherDisplay(),visible,authorized,fahrenheit){
            if(visible&&authorized)lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED){
                try{
                    while(GlanceWeather.authorized(prefs.all,WeatherLocation.granted(this@HomeActivity))){
                        weatherSession.recent(fahrenheit,android.os.SystemClock.elapsedRealtime())?.let{value=WeatherDisplay(it,true)}
                        val place=WeatherLocation.resolve(this@HomeActivity,fahrenheit)
                        val config=(place as? WeatherLocation.Result.Found)?.config
                        if(config!=null&&GlanceWeather.authorized(prefs.all,WeatherLocation.granted(this@HomeActivity))){
                            val now=android.os.SystemClock.elapsedRealtime()
                            val ticket=weatherSession.begin(config,now)
                            if(ticket!=null){
                                var result:GlanceWeather.Reading?=null
                                try{result=GlanceWeather.fetch(config)}
                                finally{
                                    // Also runs when leaving Home cancels the request, so it cannot hold the full interval.
                                    if(GlanceWeather.authorized(prefs.all,WeatherLocation.granted(this@HomeActivity))){
                                        weatherSession.finish(ticket,result,android.os.SystemClock.elapsedRealtime())
                                        result?.let{WidgetWeather.save(this@HomeActivity,it)}
                                    }
                                    else weatherSession.clear()
                                }
                            }
                            val elapsed=android.os.SystemClock.elapsedRealtime()
                            value=if(GlanceWeather.authorized(prefs.all,WeatherLocation.granted(this@HomeActivity)))
                                WeatherDisplay(weatherSession.reading(config,elapsed),weatherSession.stale(config,elapsed),"No connection")
                            else WeatherDisplay()
                        }else value=if(GlanceWeather.authorized(prefs.all,WeatherLocation.granted(this@HomeActivity)))
                            WeatherDisplay(weatherSession.recent(fahrenheit,android.os.SystemClock.elapsedRealtime()),true,
                                if(place==WeatherLocation.Result.Off)"Turn on location" else "Finding location") else WeatherDisplay()
                        delay(if(config==null)GlanceWeather.RETRY_MS else weatherSession.nextDelay(android.os.SystemClock.elapsedRealtime()))
                    }
                }finally{
                    // Opening a menu or leaving Home pauses requests; it must not blank the visible reading.
                    if(!GlanceWeather.authorized(prefs.all,WeatherLocation.granted(this@HomeActivity))){weatherSession.clear();value=WeatherDisplay()}
                }
            }
        }
    }
    private var revision by mutableIntStateOf(0)
    private var appLoad:Job?=null
    private var lastAppsLoadedAt=0L
    private var hasPersonalCatalog by mutableStateOf(false)
    private var appsLoading by mutableStateOf(true)
    private var appsLoadFailed by mutableStateOf(false)
    private val recoveryFile by lazy { AtomicFile(java.io.File(filesDir,"layout-recovery.properties")) }
    private var recoveryAvailable by mutableStateOf(false)
    private var recoveryBusy by mutableStateOf(false)
    private var drawer by mutableStateOf(false)
    private var homeRequest by mutableIntStateOf(0)
    private var homeSettingsPending=false
    private val contactPermission=registerForActivityResult(ActivityResultContracts.RequestPermission()){revision++}
    /** Asked only after the person turned the next Work meeting on. A refusal turns it off again. */
    private val calendarPermission=registerForActivityResult(ActivityResultContracts.RequestPermission()){granted->
        if(!granted){prefs.edit{putBoolean(WorkMeeting.ENABLED,false)};toast("Work meetings stay off without calendar access")}
        revision++
    }
    private fun showWorkMeeting(on:Boolean){
        prefs.edit{putBoolean(WorkMeeting.ENABLED,on)};revision++
        if(on&&!WorkMeeting.granted(this))calendarPermission.launch(android.Manifest.permission.READ_CALENDAR)
    }
    private val homeRoleRequest=registerForActivityResult(ActivityResultContracts.StartActivityForResult()){
        revision++
        toast(if(isDefaultHome())"GoreeCloud Launcher is your default home" else "Default home unchanged. Choose Launcher in Android Settings → Default apps → Home app.")
    }
    private var importCandidate by mutableStateOf<Map<String,Any>?>(null)
    private var exportBytes: ByteArray? = null
    private val exportPicker=registerForActivityResult(ActivityResultContracts.CreateDocument("text/plain")){ uri ->
        val bytes=exportBytes;exportBytes=null
        if(uri!=null&&bytes!=null) lifecycleScope.launch {
            runCatching { withContext(Dispatchers.IO) {
                contentResolver.openOutputStream(uri,"w")?.use { it.write(bytes) } ?: error("Cannot open destination")
            } }.onSuccess{toast("Layout backup saved")}.onFailure{toast("Could not save backup")}
        } else if(uri!=null) toast("Export interrupted; please retry")
    }
    private var wallpaperPhotoWork=false
    /** The Android photo picker shares only the chosen photo and needs no storage permission. */
    private val wallpaperPicker=registerForActivityResult(ActivityResultContracts.PickVisualMedia()){uri->
        if(uri!=null){val work=wallpaperPhotoWork;lifecycleScope.launch{
            val saved=runCatching{withContext(Dispatchers.IO){WallpaperLoader.savePhoto(this@HomeActivity,uri,work)}}.isSuccess
            if(!saved||!placePhoto(work,true))toast("Could not use that photo")
        }}
    }
    private var photoPlacing by mutableStateOf<PhotoPlacing?>(null)
    /** Opens the photo on its own home, to move and zoom it. [fresh] is a photo that was just picked. */
    private suspend fun placePhoto(work:Boolean,fresh:Boolean):Boolean{
        val picture=runCatching{withContext(Dispatchers.IO){WallpaperLoader.whole(this@HomeActivity,work,fresh)}}.getOrNull()?:return false
        if(work&&!twoHomes())return false
        photoPlacing=PhotoPlacing(work,fresh,picture,if(fresh)PhotoPlace() else PhotoPlace.parse(rawPrefs.getString(HomeWallpaper.placeKey(work),null)));return true
    }
    private fun usePlacedPhoto(placing:PhotoPlacing){
        val draft=java.io.File(filesDir,HomeWallpaper.draftFile(placing.work))
        if(placing.fresh&&!draft.renameTo(java.io.File(filesDir,HomeWallpaper.photoFile(placing.work)))){toast("Could not use that photo");return}
        rawPrefs.edit{putString(HomeWallpaper.placeKey(placing.work),placing.place.encode())}
        useWallpaper(HomeWallpaper.PHOTO,placing.work);photoPlacing=null
    }
    private fun leavePhoto(){photoPlacing?.let{if(it.fresh)java.io.File(filesDir,HomeWallpaper.draftFile(it.work)).delete()};photoPlacing=null}
    private fun useWallpaper(choice:String,work:Boolean,quiet:Boolean=false){
        if(work&&!twoHomes())return
        val version=rawPrefs.getInt(HomeWallpaper.versionKey(work),0)
        rawPrefs.edit{putString(HomeWallpaper.key(work),choice);if(choice==HomeWallpaper.PHOTO)putInt(HomeWallpaper.versionKey(work),version+1) else remove(HomeWallpaper.placeKey(work))}
        if(choice!=HomeWallpaper.PHOTO)java.io.File(filesDir,HomeWallpaper.photoFile(work)).delete()
        revision++;if(!quiet)toast(if(!twoHomes())"Wallpaper changed" else if(work)"Work wallpaper changed" else "Personal wallpaper changed")
    }
    private val importPicker=registerForActivityResult(ActivityResultContracts.OpenDocument()){ uri ->
        if(uri!=null) lifecycleScope.launch {
            runCatching { withContext(Dispatchers.IO) {
                val bytes=contentResolver.openInputStream(uri)?.use { stream ->
                    val out=java.io.ByteArrayOutputStream()
                    val buffer=ByteArray(8192)
                    while(true){val n=stream.read(buffer);if(n<0)break;require(out.size()+n<=LayoutBackup.LIMIT);out.write(buffer,0,n)}
                    out.toByteArray()
                } ?: error("Cannot read backup")
                LayoutBackup.decode(bytes)
            } }.onSuccess{importCandidate=it}.onFailure{toast("Invalid or unreadable layout backup")}
        }
    }
    private fun widgetsPresent()=rawPrefs.all.let{all->(0 until Workspace.MAX_PAGES).any{page->(0 until WidgetSlots.CAPACITY).any{(all[WidgetSlots.idKey(page,it)] as? Int?:-1)>=0}}}||prefs.getInt("pending_widget",-1)>=0
    private fun saveRecovery(bytes:ByteArray){
        val stream=recoveryFile.startWrite()
        try{stream.write(bytes);recoveryFile.finishWrite(stream)}catch(e:Exception){recoveryFile.failWrite(stream);throw e}
    }
    private fun readRecovery():Map<String,Any>{
        val bytes=recoveryFile.openRead().use{input->
            val out=java.io.ByteArrayOutputStream();val buffer=ByteArray(8192)
            while(true){val n=input.read(buffer);if(n<0)break;require(out.size()+n<=LayoutBackup.LIMIT);out.write(buffer,0,n)}
            out.toByteArray()
        }
        return LayoutBackup.decode(bytes)
    }
    private fun writeLayout(values:Map<String,Any>):Boolean {
        val editor=rawPrefs.edit()
        rawPrefs.all.keys.filter(LayoutBackup::ownedKey).forEach{editor.remove(it)}
        for((key,value)in values)when(value){is String->editor.putString(key,value);is Int->editor.putInt(key,value);is Boolean->editor.putBoolean(key,value)}
        return editor.putBoolean("seeded",true).commit()
    }
    private fun restoreLayout(candidate:Map<String,Any>){
        if(!allowLayoutEdit()||recoveryBusy)return
        if(widgetsPresent()){toast("Remove widgets and finish pending binding before restoring");return}
        recoveryBusy=true
        val snapshot=rawPrefs.all
        lifecycleScope.launch{
            try{
                val previous=withContext(Dispatchers.IO){
                    val bytes=LayoutBackup.encode(snapshot);saveRecovery(bytes)
                    versions.save(snapshot,SavedLayout.Why.FILE,buildNumber(),System.currentTimeMillis())
                    // Portable recovery omits work identities, but a failed restore must roll back exact local page membership.
                    LayoutBackup.decode(bytes).toMutableMap().apply{
                        for(index in 0 until HomeDefaults.pageCount(snapshot)){
                            val key=Workspace.pageKey(index)
                            val raw=snapshot[key] as? String?:continue
                            if(raw.lineSequence().any(ProfileHomePins::valid)){
                                put(key,raw)
                                (snapshot[WorkspaceSlots.key(index)] as? String)?.let{put(WorkspaceSlots.key(index),it)}
                            }
                        }
                    }
                }
                recoveryAvailable=true;savedVersions=withContext(Dispatchers.IO){versions.all()}
                if(widgetsPresent()||rawPrefs.all!=snapshot){toast("Layout changed; retry restore");return@launch}
                val saved=writeLayout(candidate)
                if(saved){
                    
                    loadApps();revision++;drawer=false;homeRequest++;toast("Layout restored; previous layout saved locally")
                }else{
                    val rolledBack=writeLayout(previous);revision++;loadApps()
                    toast(if(rolledBack)"Restore failed; previous layout recovered" else "Restore failed; use the recovery copy")
                }
            }catch(e:CancellationException){throw e}catch(e:Exception){toast("Could not save a recovery copy; restore cancelled")}
            finally{recoveryBusy=false}
        }
    }
    private val versions by lazy{VersionStore(filesDir)}
    private var savedVersions by mutableStateOf<List<SavedLayout.Copy>>(emptyList())
    /** Offered for a short time after a reset or an earlier version. */
    private var undoVersion by mutableStateOf<SavedLayout.Copy?>(null)
    /** Keeps a copy of how Home looks now. A copy that cannot be written stops the change that asked for it. */
    private suspend fun saveVersion(why:SavedLayout.Why):SavedLayout.Copy{
        val snapshot=rawPrefs.all;val now=System.currentTimeMillis()
        val copy=withContext(Dispatchers.IO){versions.save(snapshot,why,buildNumber(),now)}
        savedVersions=withContext(Dispatchers.IO){versions.all()};freeWidgets();return copy
    }
    private fun buildNumber()=runCatching{androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(packageManager.getPackageInfo(packageName,0)).toInt()}.getOrDefault(0)
    /** A widget that neither Home nor a saved copy refers to is given back to Android. */
    private fun freeWidgets(){
        if(rawPrefs.getInt("pending_widget",-1)>=0)return
        val used=(SavedLayout.widgets(rawPrefs.all).values+savedVersions.flatMap{SavedLayout.widgets(it.values).values}).toSet()
        runCatching{widgetHost.appWidgetIds}.getOrNull()?.filter{it !in used}?.forEach{runCatching{widgetHost.deleteAppWidgetId(it)}}
    }
    /** Read once at the start. The first start of a new build keeps how Home looked before it. */
    private fun startVersions(){
        val build=buildNumber();val last=rawPrefs.getInt("versions_build",-1)
        lifecycleScope.launch{
            savedVersions=withContext(Dispatchers.IO){versions.all()}
            if(last!=build&&(last>=0||!SetupOptions.shouldShow(rawPrefs.all)))runCatching{saveVersion(SavedLayout.Why.UPDATE)}
            if(last!=build)rawPrefs.edit{putInt("versions_build",build)}
        }
    }
    /** Sorting pages in one go is one change. */
    private fun savePageVersion(){
        if(savedVersions.firstOrNull()?.let{it.why==SavedLayout.Why.PAGE&&System.currentTimeMillis()-it.time in 0..600_000L}==true)return
        lifecycleScope.launch{runCatching{saveVersion(SavedLayout.Why.PAGE)}}
    }
    private fun goneApp(key:String):Boolean=if(!homeOpen)!WorkSpace.isWork(key)&&rescueApps?.none{it.key==key}==true else if(WorkSpace.isWork(key))relatedCatalog?.available?.contains(SearchDiscovery.WORK)==true&&key !in workIndex else hasPersonalCatalog&&key !in appIndex
    private fun versionChange(copy:SavedLayout.Copy)=SavedLayout.restore(rawPrefs.all,copy,::goneApp){id->runCatching{manager.getAppWidgetInfo(id)}.getOrNull()!=null}
    private fun versionNotes(copy:SavedLayout.Copy)=VersionWords.changes(SavedLayout.difference(rawPrefs.all,copy,versionChange(copy)))
    /** Makes Home look like [copy]. How it looks now is saved first unless this is the undo of that. */
    private fun useVersion(copy:SavedLayout.Copy,why:SavedLayout.Why?,done:()->Unit={}){
        // A locked layout must not keep anybody in Rescue Mode.
        if(homeOpen&&!allowLayoutEdit()||recoveryBusy)return
        if(!homeOpen)clearPending(true)
        if(rawPrefs.getInt("pending_widget",-1)>=0){toast("Finish the current widget first");return}
        recoveryBusy=true
        lifecycleScope.launch{
            try{
                val before=why?.let{saveVersion(it)};val raw=rawPrefs.all;val change=versionChange(copy);val then=raw-change.remove+change.put
                val put=change.put.toMutableMap();val remove=change.remove.toMutableSet()
                withContext(Dispatchers.IO){for(work in listOf(false,true)){
                    if(HomeWallpaper.key(work) !in put&&HomeWallpaper.key(work) !in remove||HomeWallpaper.choice(then,work)!=HomeWallpaper.PHOTO)continue
                    // Without its photo a copy shows the first wallpaper of that home.
                    if(versions.usePhoto(copy,work))put[HomeWallpaper.versionKey(work)]=(raw[HomeWallpaper.versionKey(work)] as? Int?:0)+1
                    else if(!java.io.File(filesDir,HomeWallpaper.photoFile(work)).isFile){put[HomeWallpaper.key(work)]=HomeWallpaper.default(work);put.remove(HomeWallpaper.placeKey(work))}
                }}
                if(!applyWork(WorkSpace.Change(put,remove))){toast("Could not save; nothing was changed");return@launch}
                for(work in listOf(false,true))if(HomeWallpaper.choice(rawPrefs.all,work)!=HomeWallpaper.PHOTO)java.io.File(filesDir,HomeWallpaper.photoFile(work)).delete()
                if(before==null){withContext(Dispatchers.IO){versions.delete(copy)};savedVersions=withContext(Dispatchers.IO){versions.all()}}
                undoVersion=before;if(homeOpen)loadApps();revision++;homeRequest++;done()
                if(before==null)toast("Everything is as it was")
            }catch(e:CancellationException){throw e}catch(e:Exception){toast("Could not save a copy first; nothing was changed")}
            finally{recoveryBusy=false}
        }
    }
    /** Earlier versions and Reset to my setup, from the settings or from Rescue Mode. [used] runs once Home looks different. */
    @Composable private fun VersionRoute(page:String,iconOf:(String)->Drawable?,close:()->Unit,used:()->Unit,again:(()->Unit)?){
        val start=SavedLayout.start(savedVersions);val two=twoHomes()
        @Composable fun picture(values:Map<String,Any?>,copy:SavedLayout.Copy?):androidx.compose.ui.graphics.ImageBitmap?{
            val choice=HomeWallpaper.choice(values,false)
            return produceState<androidx.compose.ui.graphics.ImageBitmap?>(null,choice,copy?.time,revision){value=withContext(Dispatchers.IO){runCatching{WallpaperLoader.small(this@HomeActivity,choice,copy?.let{versions.photoOf(it,false)}?:java.io.File(filesDir,HomeWallpaper.photoFile(false)))}.getOrNull()}}.value
        }
        val icons=remember(appIndex,workIndex,rescueApps){HashMap<String,androidx.compose.ui.graphics.ImageBitmap?>()}
        val icon={key:String->icons.getOrPut(key){iconOf(key)?.let{runCatching{it.toBitmap(72,72).asImageBitmap()}.getOrNull()}}}
        val glyph:@Composable (String,Color,Dp)->Unit={kind,ink,size->Glyph(kind,ink,size)}
        if(page=="reset"){
            val now=remember(revision){SavedLayout.values(rawPrefs.all)}
            val after=remember(start,revision){start?.let{val change=versionChange(it);now-change.remove+change.put}}
            ResetPage(two,remember(now){HomePicture.of(now)},picture(now,null),after?.let{HomePicture.of(it)},after?.let{picture(it,start)},
                remember(start,revision){start?.let{SavedLayout.difference(rawPrefs.all,it,versionChange(it)).lostWidgets}?.takeIf{it>0}?.let{listOf(if(it==1)"1 widget must be added again" else "$it widgets must be added again")}.orEmpty()},recoveryBusy,icon,
                close,{start?.let{useVersion(it,SavedLayout.Why.RESET,used)}},::chooseStart,{again?.invoke()},glyph)
        }else VersionsPage(savedVersions,{copy->picture(copy.values,copy)},::versionNotes,recoveryBusy,close,{useVersion(it,SavedLayout.Why.EARLIER,used)},glyph)
    }
    private fun chooseStart(){
        if(recoveryBusy)return
        recoveryBusy=true
        lifecycleScope.launch{try{saveVersion(SavedLayout.Why.CHOSEN);toast("This is your starting point now")}catch(e:CancellationException){throw e}catch(e:Exception){toast("Could not save it")}finally{recoveryBusy=false}}
    }
    private fun createRecovery(){
        if(recoveryBusy)return
        recoveryBusy=true
        val snapshot=rawPrefs.all
        lifecycleScope.launch{
            try{withContext(Dispatchers.IO){saveRecovery(LayoutBackup.encode(snapshot))};recoveryAvailable=true;toast("Local recovery copy saved")}
            catch(e:CancellationException){throw e}catch(e:Exception){toast("Could not save recovery copy")}
            finally{recoveryBusy=false}
        }
    }
    private fun restoreRecovery(){
        if(recoveryBusy||widgetsPresent()){toast("Finish pending recovery or remove widgets first");return}
        recoveryBusy=true
        lifecycleScope.launch{
            try{importCandidate=withContext(Dispatchers.IO){readRecovery()}}
            catch(e:CancellationException){throw e}catch(e:Exception){toast("No valid local recovery copy")}
            finally{recoveryBusy=false}
        }
    }
    private fun exportLayout(){
        runCatching{LayoutBackup.encode(rawPrefs.all)}.onSuccess{exportBytes=it;exportPicker.launch("GoreeCloud-Launcher-layout.properties")}
            .onFailure{toast("Layout could not be exported")}
    }
    private var profileRevision by mutableIntStateOf(0)
    private var relatedCatalog by mutableStateOf<RelatedApps?>(null)
    private var relatedCatalogRevision by mutableIntStateOf(-1)
    private fun currentRelated()=relatedCatalog.takeIf{relatedCatalogRevision==profileRevision}
    private var profileCallbackRegistered=false
    private var lastResumeProfileScope:Set<Triple<Long,String,Boolean>>?=null
    private fun resumeProfileScope():Set<Triple<Long,String,Boolean>>?=runCatching{
        val launcher=getSystemService(android.content.pm.LauncherApps::class.java)
        val users=getSystemService(android.os.UserManager::class.java)
        launcher.profiles.filter{it!=android.os.Process.myUserHandle()}.mapNotNull{user->
            val kind=profileLabel(launcher,user)?:return@mapNotNull null
            val serial=users.getSerialNumberForUser(user)
            check(serial>=0)
            Triple(serial,kind,profileAvailable(launcher,user))
        }.toSet()
    }.getOrNull()
    private val profileCallback=object:android.content.pm.LauncherApps.Callback(){
        private fun changed(user:android.os.UserHandle){if(user==android.os.Process.myUserHandle())loadApps() else profileRevision++}
        override fun onPackageAdded(packageName:String,user:android.os.UserHandle)=changed(user)
        override fun onPackageRemoved(packageName:String,user:android.os.UserHandle){
            if(user==android.os.Process.myUserHandle()){
                loadApps()
            }else{
                // A related profile can be temporarily inaccessible, or still expose an archived app.
                // Reconcile only while Android confirms the profile is available and no launcher entry remains.
                val serial=runCatching{
                    val launcher=getSystemService(android.content.pm.LauncherApps::class.java)
                    if(!profileAvailable(launcher,user)||launcher.getActivityList(packageName,user).isNotEmpty())null
                    else getSystemService(android.os.UserManager::class.java).getSerialNumberForUser(user)
                }.getOrNull()
                if(serial!=null&&serial>=0)reconcileRemovedPackage(packageName,serial)
                changed(user)
            }
        }
        override fun onPackageChanged(packageName:String,user:android.os.UserHandle)=changed(user)
        override fun onPackagesAvailable(packageNames:Array<out String>,user:android.os.UserHandle,replacing:Boolean)=changed(user)
        override fun onShortcutsChanged(packageName:String,shortcuts:MutableList<android.content.pm.ShortcutInfo>,user:android.os.UserHandle){if(pins.orEmpty().any{it.record.pkg==packageName})loadPins()}
        override fun onPackagesUnavailable(packageNames:Array<out String>,user:android.os.UserHandle,replacing:Boolean)=changed(user)
    }
    private val profileChanges=object:BroadcastReceiver(){
        override fun onReceive(context:Context,intent:Intent){profileRevision++}
    }
    private val changes = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if(intent.action==Intent.ACTION_PACKAGE_REMOVED&&RemovedApps.confirmed(intent.getBooleanExtra(Intent.EXTRA_REPLACING,false),
                Build.VERSION.SDK_INT>=35&&intent.getBooleanExtra(Intent.EXTRA_ARCHIVAL,false))){
                intent.data?.schemeSpecificPart?.let{reconcileRemovedPackage(it,null)}
            }
            loadApps()
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // First of all, so that a failure in anything below is noticed at the next start.
        if(StartGuard.begin(this,buildNumber()))openRescue() else openHome(savedInstanceState)
    }
    /** False while Rescue Mode takes the place of the normal Home. Then nothing of Home has been loaded. */
    private var homeOpen=false
    private var rescuePage by mutableStateOf("")
    private var rescueApps by mutableStateOf<List<RescueApp>?>(null)
    /** What is said over Home when it works again after Rescue Mode. */
    private var homecoming by mutableStateOf<String?>(null)
    private fun openRescue(){
        enableEdgeToEdge(statusBarStyle=SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),navigationBarStyle=SystemBarStyle.auto(android.graphics.Color.TRANSPARENT,android.graphics.Color.TRANSPARENT){!rescueLight()})
        if(Build.VERSION.SDK_INT>=29){window.isStatusBarContrastEnforced=false;window.isNavigationBarContrastEnforced=false}
        workSerial=runCatching{WorkSpace.serial(rawPrefs.all)}.getOrNull()
        lifecycleScope.launch{savedVersions=withContext(Dispatchers.IO){runCatching{versions.all()}.getOrDefault(emptyList())}}
        setContent{RescueRoot()}
    }
    private fun rescueValues():Map<String,*> =runCatching{rawPrefs.all}.getOrDefault(emptyMap<String,Any?>())
    private fun rescueLight()=rescueValues()["light_drawer"] as? Boolean?:true
    /** Every app that Android shows, without the launcher's own names, icons or order. */
    private fun rescueCatalog():List<RescueApp>{
        val launcher=getSystemService(android.content.pm.LauncherApps::class.java);val users=getSystemService(android.os.UserManager::class.java);val me=android.os.Process.myUserHandle()
        return runCatching{launcher.profiles}.getOrDefault(listOf(me)).flatMap{user->runCatching{
            val own=user==me;val serial=users.getSerialNumberForUser(user)
            if(!own&&(serial<0||!profileAvailable(launcher,user)))return@runCatching emptyList<RescueApp>()
            val space=if(own)null else if(serial==workSerial)SearchDiscovery.WORK else profileLabel(launcher,user)
            launcher.getActivityList(null,user).filter{it.componentName.packageName!=packageName}.mapNotNull{info->runCatching{
                val component=info.componentName.flattenToString()
                RescueApp(if(own)component else SearchDiscovery.profileKey(component,serial),info.label.toString(),space){info.getIcon(0)}
            }.getOrNull()}
        }.getOrDefault(emptyList())}.distinctBy{it.key}.sortedBy{it.label.lowercase(Locale.ROOT)}
    }
    private fun rescueOpen(app:RescueApp){if(appLocked(app.key))pinRequest=PinRequest(app.key,"launch") else rescueLaunch(app.key)}
    /** Opens an app without touching the launch history. */
    private fun rescueLaunch(key:String){
        val started=runCatching{
            val component=checkNotNull(ComponentName.unflattenFromString(SearchDiscovery.component(key)))
            val user=SearchDiscovery.serial(key)?.let{checkNotNull(getSystemService(android.os.UserManager::class.java).getUserForSerialNumber(it))}?:android.os.Process.myUserHandle()
            getSystemService(android.content.pm.LauncherApps::class.java).startMainActivity(component,user,null,null)
        }.isSuccess
        if(!started)toast("App is unavailable")
    }
    /** From Rescue Mode to the normal Home, in the same window. If this fails, the next start is Rescue Mode again. */
    private fun leaveRescue(words:String){
        if(homeOpen)return
        StartGuard.again(this);homecoming=words;openHome(null)
        if(lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))runCatching{widgetHost.startListening()}
        if(lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED))resumeHome()
    }
    private fun setWidgetsOff(off:Boolean):Boolean{
        val saved=rawPrefs.edit().apply{if(off)putBoolean(Rescue.NO_WIDGETS,true) else remove(Rescue.NO_WIDGETS)}.commit()
        if(!saved)toast("Could not save; nothing was changed")
        revision++;return saved
    }
    @Composable private fun RescueRoot(){
        val rev=revision;val light=remember(rev){rescueLight()};val values=remember(rev,rescueApps,savedVersions){rescueValues()}
        val still=remember(rev){runCatching{Settings.Global.getFloat(contentResolver,Settings.Global.ANIMATOR_DURATION_SCALE,1f)==0f}.getOrDefault(false)}
        val glyph:@Composable (String,Color,Dp)->Unit={kind,ink,size->Glyph(kind,ink,size)}
        // Hidden apps stay hidden here, too.
        val shown=remember(rescueApps,values){rescueApps?.let{all->
            val hidden=(values["hidden"] as? String).orEmpty().lines().filter{it.isNotBlank()}.toSet()
            val seen=SearchDiscovery.visible(all.map{SearchDiscovery.Entry(it.key,SearchDiscovery.component(it.key),it.space.orEmpty(),0)},hidden).map{it.key}.toSet();all.filter{it.key in seen}
        }}
        val first=remember(shown,values){rescueFirst(shown.orEmpty(),values)}
        val ways=remember(savedVersions,values){RescueWays(Rescue.hasWidgets(values)&&values[Rescue.NO_WIDGETS]!=true,savedVersions.firstOrNull(),SavedLayout.start(savedVersions)!=null,StartGuard.lastFailure(this))}
        MaterialTheme(colorScheme=launcherColorScheme(this,light)){CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface){
            RescueScreen(rescuePage,{rescuePage=it},shown,first,ways,still,::rescueOpen,{leaveRescue("Everything is where you left it.")},
                {if(setWidgetsOff(true))leaveRescue("Widgets are off. Tap one to turn them on again.")},
                {runCatching{startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))}.onFailure{toast("Home app settings are unavailable")}},
                {page->VersionRoute(page,{key->rescueApps?.firstOrNull{it.key==key}?.icon?.invoke()},{rescuePage="more"},{leaveRescue(if(page=="reset")"It looks the way you set it up." else "It looks like the version you chose.")},null)},glyph)
            pinRequest?.let{PinDialog(it)}
        }}
    }
    private fun rescueFirst(shown:List<RescueApp>,values:Map<String,*>):List<RescueApp>{
        val settings=runCatching{packageManager.resolveActivity(Intent(Settings.ACTION_SETTINGS),PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName}.getOrNull()
        val index=shown.associateBy{it.key}
        return Rescue.firstApps(values,shown.map{it.key},shown.firstOrNull{it.space==null&&it.key.substringBefore('/')==settings}?.key).mapNotNull(index::get)
    }
    private fun openHome(savedInstanceState:Bundle?){
        homeOpen=true
        if(!prefs.getBoolean("swipe_down_default_v2",false)){
            val migrated=SearchPresentation.migratedSwipeDown(prefs.getString("swipe_down",null),false)
            prefs.edit{
                if(migrated!=null)putString("swipe_down",migrated)
                putBoolean("swipe_down_default_v2",true)
            }
        }
        // The dock is frosted unless another look is chosen after this update.
        if(!rawPrefs.getBoolean(FolderPreferences.MORE_APPS,false))rawPrefs.edit{if(rawPrefs.getInt(FolderPreferences.COLUMNS,0)==3)remove(FolderPreferences.COLUMNS);putBoolean(FolderPreferences.MORE_APPS,true)}
        if(!rawPrefs.getBoolean("dock_frosted_v1",false))rawPrefs.edit{if(rawPrefs.getString("dock_style",null)=="glass")remove("dock_style");putBoolean("dock_frosted_v1",true)}
        // The new Work widgets join an existing Work home only where they fit without moving anything.
        if(!rawPrefs.getBoolean("three_widgets_for_work_v1",false)){
            val out=HomePages.withoutRoom(prefs.all)
            prefs.edit{out.forEach{putBoolean(it,false)};putBoolean("three_widgets_for_work_v1",true)}
        }
        enableEdgeToEdge(statusBarStyle=SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle=SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        if(Build.VERSION.SDK_INT>=29){window.isStatusBarContrastEnforced=false;window.isNavigationBarContrastEnforced=false}
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED); addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED); addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(changes, filter, Context.RECEIVER_NOT_EXPORTED)
        else registerReceiver(changes, filter)
        val profileFilter=IntentFilter().apply{
            addAction(Intent.ACTION_MANAGED_PROFILE_ADDED)
            addAction(Intent.ACTION_MANAGED_PROFILE_REMOVED)
            addAction(Intent.ACTION_MANAGED_PROFILE_AVAILABLE)
            addAction(Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE)
            addAction(Intent.ACTION_MANAGED_PROFILE_UNLOCKED)
        }
        if(Build.VERSION.SDK_INT>=33)registerReceiver(profileChanges,profileFilter,Context.RECEIVER_NOT_EXPORTED)
        else registerReceiver(profileChanges,profileFilter)
        profileCallbackRegistered=runCatching{
            getSystemService(android.content.pm.LauncherApps::class.java).registerCallback(profileCallback,android.os.Handler(android.os.Looper.getMainLooper()))
        }.isSuccess
        workSerial=WorkSpace.serial(rawPrefs.all)
        if(rawPrefs.getBoolean(WorkSpace.REMOVED,false))workPrompt="removed"
        recoveryAvailable=recoveryFile.baseFile.exists()
        rawPrefs.registerOnSharedPreferenceChangeListener(widgetPrefs);pinStore.watch(widgetPrefs)
        if(savedInstanceState==null)widgetRequest=fromWidget(intent)
        // A photo that was never used does not stay on the phone.
        for(work in listOf(false,true))java.io.File(filesDir,HomeWallpaper.draftFile(work)).delete()
        startVersions();loadApps()
        setContent {
            Launcher()
            homecoming?.let{words->
                val light=remember{rescueLight()};val still=remember{runCatching{Settings.Global.getFloat(contentResolver,Settings.Global.ANIMATOR_DURATION_SCALE,1f)==0f}.getOrDefault(false)}
                MaterialTheme(colorScheme=launcherColorScheme(this,light)){CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface){
                    Homecoming(words,remember{rescueFirst(rescueApps.orEmpty().filter{it.key !in list("hidden")},rescueValues())},still,{homecoming=null;rescueApps=null}){kind,ink,size->Glyph(kind,ink,size)}
                }}
            }
        }
    }
    override fun onStart() { super.onStart(); if(homeOpen)runCatching { widgetHost.startListening() } }
    /** Home was in front when the screen went dark. Its lights wait until it is seen again. */
    private var homeDark by mutableStateOf(false)
    private var homeEvenings by mutableIntStateOf(0)
    private var iconsMove=false
    /** The icon that was tapped and where it is, so that its app can grow out of it. */
    private var tappedIcon:Pair<String,Rect>?=null
    private fun opening(key:String):Bundle?{
        val at=tappedIcon?.takeIf{it.first==key}?.second;tappedIcon=null
        if(at==null||!iconsMove||at.width<1f||at.height<1f)return null
        return ActivityOptions.makeScaleUpAnimation(window.decorView,at.left.toInt(),at.top.toInt(),at.width.toInt(),at.height.toInt()).toBundle()
    }
    override fun onStop() {
        if(!homeOpen){super.onStop();return}
        if(getSystemService(android.os.PowerManager::class.java)?.isInteractive==false){homeEvenings++;homeDark=true}
        // Who can leave Home has a Home that works.
        if(!isChangingConfigurations)StartGuard.steady(this)
        cancelCapturedDrag();pinRequest=null;runCatching { widgetHost.stopListening() }; super.onStop() }
    override fun onResume() {
        super.onResume()
        if(homeOpen)resumeHome() else{revision++;lifecycleScope.launch{rescueApps=withContext(Dispatchers.IO){rescueCatalog()}}}
    }
    private fun resumeHome(){
        loadPins();homeDark=false
        lifecycleScope.launch{kotlinx.coroutines.delay(StartGuard.STEADY_MS);StartGuard.steady(this@HomeActivity)}
        if(AppRefreshPolicy.shouldRefresh(appLoad?.isActive==true,hasPersonalCatalog,appsLoadFailed,android.os.SystemClock.elapsedRealtime()-lastAppsLoadedAt))loadApps()
        revision++
        val scope=resumeProfileScope()
        if(AppRefreshPolicy.invalidateRelatedOnResume(profileCallbackRegistered,lastResumeProfileScope,scope))profileRevision++
        if(workGone())profileRevision++
        forgetGoneProfiles()
        lastResumeProfileScope=scope
        NotificationBadges.refreshBinding(this,prefs.getBoolean(NotificationBadges.ENABLED,false))
        if(homeSettingsPending){
            homeSettingsPending=false
            toast(if(isDefaultHome())"GoreeCloud Launcher is your default home" else "Default home unchanged. Select Launcher in Home app settings.")
        }
    }
    override fun onDestroy() {
        if(!homeOpen){super.onDestroy();return}
        if(profileCallbackRegistered)runCatching{getSystemService(android.content.pm.LauncherApps::class.java).unregisterCallback(profileCallback)}
        rawPrefs.unregisterOnSharedPreferenceChangeListener(widgetPrefs);pinStore.unwatch(widgetPrefs)
        unregisterReceiver(profileChanges);unregisterReceiver(changes);super.onDestroy()
    }
    override fun onNewIntent(intent: Intent) { if(!homeOpen){super.onNewIntent(intent);setIntent(intent);rescuePage="";return};cancelCapturedDrag();super.onNewIntent(intent); setIntent(intent); drawer=false; widgetRequest=fromWidget(intent); homeRequest++ }
    /** What one of our Android widgets asked for, once. Any app can start this screen, so an app key counts only for a visible favorite. */
    private var widgetRequest:Pair<String,String>?=null
    private fun fromWidget(intent:Intent?):Pair<String,String>?{
        val action=intent?.action?.takeIf{it in LauncherWidgets.requests}?:return null
        val key=intent.getStringExtra(LauncherWidgets.KEY).orEmpty()
        intent.setAction(Intent.ACTION_MAIN)
        return if(action==LauncherWidgets.PIN&&key !in LauncherWidgets.favorites(this,rawPrefs.all))null else action to key
    }
    /** Keeps our Android widgets in step with favorites, hidden apps, icons, names, app PINs and weather settings. */
    private val widgetPrefs=android.content.SharedPreferences.OnSharedPreferenceChangeListener{changed,key->
        // A null key means that everything was cleared.
        if(key==null||key.startsWith("pin:")||WidgetFacts.shows(key))LauncherWidgets.refresh(this)
        if(key in GlanceWeather.keys&&!GlanceWeather.authorized(rawPrefs.all,WeatherLocation.granted(this)))WidgetWeather.forget(this)
    }
    private fun reconcileRemovedPackage(packageName:String,serial:Long?){
        // System package-removal callback, independent of the user-facing edit lock.
        // Never infer an uninstall from a failed or incomplete catalog query.
        val updates=RemovedApps.changes(rawPrefs.all,packageName,serial)
        if(updates.isNotEmpty())rawPrefs.edit{updates.forEach{(key,value)->putString(key,value)}}
        if(serial!=null&&serial==workSerial){
            val workKeys=setOf(Workspace.pageKey(WorkSpace.PAGE),WorkspaceSlots.key(WorkSpace.PAGE))
            val work=RemovedApps.changes(prefs.all,packageName,serial).filterKeys{it in workKeys}
            val dock=list(WorkSpace.DOCK);val kept=dock.filterNot{RemovedApps.matches(it,packageName,serial)}
            prefs.edit{work.forEach{(key,value)->putString(key,value)};if(kept!=dock)putString(WorkSpace.DOCK,kept.joinToString("\n"))}
        }
        if(serial==null)apps=apps.filterNot{RemovedApps.matches(it.key,packageName,null)}
        revision++
    }
    private fun loadApps() {
        appLoad?.cancel()
        val snapshot=prefs.all
        appsLoading=true;appsLoadFailed=false
        appLoad=lifecycleScope.launch{
            try{
                val loaded=withContext(Dispatchers.IO){
                    val query=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                    val collator=Collator.getInstance()
                    val packName=(snapshot["icon_pack"] as? String).orEmpty()
                    val pack=if(packName.isBlank())null else IconPack.open(packageManager,packName)
                    val packs=mutableMapOf<String,IconPack?>()
                    if(packName.isNotBlank())packs[packName]=pack
                    packageManager.queryIntentActivities(query,0).mapNotNull{entry->
                        ensureActive()
                        val info=entry.activityInfo?:return@mapNotNull null
                        if(info.packageName==packageName)return@mapNotNull null
                        val component=ComponentName(info.packageName,info.name);val key=component.flattenToString()
                        try{
                            val original=entry.loadLabel(packageManager).toString()
                            val label=snapshot["app_label:$key"] as? String?:original
                            val category=snapshot["app_category:$key"] as? String?:categoryName(info.applicationInfo.category)
                            val choice=(snapshot["app_icon:$key"] as? String).orEmpty()
                            val override=Personalization.packParts(choice)?.let{(pkg,name)->
                                if(!packs.containsKey(pkg))packs[pkg]=IconPack.open(packageManager,pkg)
                                packs[pkg]?.drawable(name)
                            }
                            val systemIcon={
                                if(info.icon==0&&info.applicationInfo.icon!=0)info.applicationInfo.loadIcon(packageManager)
                                else entry.loadIcon(packageManager)
                            }
                            val icon=if(choice=="system")systemIcon() else override?:pack?.icon(component)?:systemIcon()
                            InstalledApp(key,label,icon,original,category)
                        }catch(e:CancellationException){throw e}catch(e:Exception){
                            val label=info.packageName
                            InstalledApp(key,label,packageManager.defaultActivityIcon,label,categoryName(info.applicationInfo.category))
                        }
                    }.distinctBy{it.key}.sortedWith{a,b->collator.compare(a.label,b.label).takeIf{it!=0}?:a.key.compareTo(b.key)}
                }
                ensureActive();apps=loaded;hasPersonalCatalog=true;lastAppsLoadedAt=android.os.SystemClock.elapsedRealtime();seed();appsLoading=false;revision++
            }catch(e:CancellationException){throw e}catch(e:Exception){appsLoading=false;appsLoadFailed=true;revision++}
        }
    }
    private fun categoryName(category:Int)=when(category){
        ApplicationInfo.CATEGORY_GAME->"Games"
        ApplicationInfo.CATEGORY_AUDIO->"Audio"
        ApplicationInfo.CATEGORY_VIDEO->"Video"
        ApplicationInfo.CATEGORY_IMAGE->"Images"
        ApplicationInfo.CATEGORY_SOCIAL->"Social"
        ApplicationInfo.CATEGORY_NEWS->"News"
        ApplicationInfo.CATEGORY_MAPS->"Maps"
        ApplicationInfo.CATEGORY_PRODUCTIVITY->"Productivity"
        else->"Uncategorized"
    }
    private fun setAppPreference(key:String,value:String?){
        if(value!=null && (!Personalization.valid(key,value) ||
                (!prefs.contains(key)&&prefs.all.keys.count(Personalization::owns)>=Personalization.MAX_OVERRIDES))){
            toast("Invalid preference or customization limit reached");return
        }
        prefs.edit { if(value==null)remove(key) else putString(key,value) }
        loadApps();revision++
    }
    private fun list(key: String): List<String> = if(key=="favorites")DrawerOrganization.favorites(prefs.getString(key,"").orEmpty()) else if (key == "hidden") prefs.getString(key,"").orEmpty().lineSequence().filter { it.isNotBlank() }.distinct().toList()
        else if(key=="dock"||key==WorkSpace.DOCK)DockLayout.decode(prefs.getString(key,"").orEmpty()) else Workspace.decode(prefs.getString(key,"").orEmpty())
    private fun put(key: String, items: List<String>) { if(WorkspaceEditLock.protectedList(key)&&!allowLayoutEdit())return; prefs.edit { putString(key,items.joinToString("\n")) }; revision++ }
    private fun pages() = HomeDefaults.pageCount(prefs.all)
    private fun primaryHomePage() = HomeDefaults.primaryPage(prefs.all)
    private fun homeMode(page:Int=WorkSpace.PERSONAL_PAGE)=prefs.getString(modeKey(page),null).takeIf{it in UsageRank.modes}?:if(isWorkPage(page))"frequent" else "manual"
    private fun homeColumns()=prefs.getInt("columns",HomeDefaults.COLUMNS).coerceIn(HomeDefaults.columnRange)
    private fun homeGap()=prefs.getInt(HomeLayout.GAP_KEY,HomeLayout.DEFAULT_GAP).coerceIn(HomeLayout.gapRange)
    private fun homeRowGap()=prefs.getInt(HomeLayout.ROW_GAP_KEY,HomeLayout.DEFAULT_ROW_GAP).coerceIn(HomeLayout.gapRange)
    private var homeViewport=0f
    private fun homeIconSize()=prefs.getInt("icon_size",48).coerceIn(40,56)
    private fun homeCapacity()=prefs.getInt("rows",HomeDefaults.ROWS).coerceIn(HomeDefaults.rowRange)*homeColumns()
    private fun orderedFolderMembers(members:List<String>):List<String> =
        FolderPreferences.visible(members,(apps+workIndex.values+pinIndex.values).associate{it.key to it.label},list("hidden").toSet(),localUsageRecords(),FolderPreferences.from(prefs.all).sort)
    private fun companionMembers(folder:String):List<String> =
        if(folder==WorkSpace.FOLDER)list("hidden").toSet().let{hidden->workIndex.keys.filter{HomeCompanions.native(SearchDiscovery.component(it).substringBefore('/'))&&it !in hidden}}
        else HomeCompanions.members(apps.map{HomeCompanions.Entry(it.key,it.category)},list("hidden").toSet(),folder)
    /** A GoreeCloud folder leaves Home while its profile has no GoreeCloud app, and comes back to its place with the first one. */
    private fun checkOwnFolders(){
        val known=buildMap{
            if(hasPersonalCatalog)put(HomeCompanions.GC,companionMembers(HomeCompanions.GC).isEmpty())
            if(twoHomes()&&relatedCatalog?.available?.contains(SearchDiscovery.WORK)==true)put(WorkSpace.FOLDER,companionMembers(WorkSpace.FOLDER).isEmpty())
        }
        val saved=rawPrefs.all;val next=HomeCompanions.remember(saved,known)
        if(next!=(saved[HomeCompanions.EMPTY] as? String).orEmpty()){rawPrefs.edit{putString(HomeCompanions.EMPTY,next)};revision++}
    }
    private fun ownFolderDetail(key:String,home:String)=if(key in HomeCompanions.empty(prefs.all))"Appears when $home has GoreeCloud apps" else "On your $home home"
    private fun setHomeCompanion(key:String,visible:Boolean){
        if(key !in HomeCompanions.titles||!allowLayoutEdit())return
        val editor=prefs.edit().putBoolean(key,visible)
        keepBlocks(editor,HomeCompanions.page(prefs.all,key))
        if(editor.commit())revision++ else toast("Could not save Home preference")
    }
    private fun moveCompanionFolder(folder:String,destination:Int):Boolean{
        if(!allowLayoutEdit()||folder !in HomeCompanions.titles||!HomeCompanions.enabled(prefs.all,folder)||
            destination !in 0 until pages()||HomeCompanions.page(prefs.all,folder)==destination)return false
        return saveBlock(folder,HomeCompanions.page(prefs.all,folder),destination,null)
    }
    private fun rankedHome(columns:Int,pinned:Set<String>,page:Int):List<String>{
        val excluded=(list(dockKey(page))+list("hidden")).toSet()
        val eligible=when{
            isWorkPage(page)->workIndex.keys.toList()
            twoHomes()->apps.map{it.key}
            else->{
                val profileEntries=currentRelated()?.entries.orEmpty().filter{ProfileHomePins.eligible(it.entry.profile,Build.VERSION.SDK_INT)}
                apps.map{it.key}+SearchDiscovery.visible(profileEntries.map{it.entry},list("hidden").toSet()).map{it.key}
            }
        }
        return UsageRank.recommendations(eligible,excluded+pinned,localUsageRecords(),homeMode(page),HomeDefaults.homeCount(columns))
    }
    private fun rankingReady(page:Int)=if(isWorkPage(page))workAvailable&&relatedCatalog!=null else AppRefreshPolicy.automaticHomeReady(hasPersonalCatalog,relatedCatalog!=null)
    /** Saving a ranked page needs the current catalog; a stale one may miss apps and would be kept for good. */
    private fun rankingSavable(page:Int)=if(isWorkPage(page))workAvailable&&currentRelated()!=null else AppRefreshPolicy.automaticHomeReady(hasPersonalCatalog,currentRelated()!=null)
    private fun displayedTiles(page:Int,columns:Int):List<String> {
        val manual=list(Workspace.pageKey(page))
        if(!autoPage(page))return manual
        // Keep explicit folders/profile pins, but never substitute manual app shortcuts
        // while the automatic catalog is still being admitted. Leave the saved manual list intact.
        val visibleProfiles=if(twoHomes())emptySet() else SearchDiscovery.visible(currentRelated()?.entries.orEmpty().map{it.entry},list("hidden").toSet()).map{it.key}.toSet()
        val pinned=manual.filter{it.startsWith("folder:")||PinnedShortcuts.isPin(it)||(ProfileHomePins.valid(it)&&it in visibleProfiles)}
        if(!rankingReady(page))return pinned
        return (rankedHome(columns,pinned.toSet(),page)+pinned).take(Workspace.MAX_TILES)
    }
    private fun pageTiles(page:Int)=displayedTiles(page,homeColumns())
    private fun autoPage(page:Int)=(isWorkPage(page)||page==primaryHomePage())&&homeMode(page)!="manual"
    /** Changing a ranked page turns ranking off, so the person agrees first and the same change then runs. */
    private var rankingExit by mutableStateOf<(()->Unit)?>(null)
    private var rankingExitAgreed=false
    private fun allowAutomaticPageEdit(vararg pages:Int?,retry:()->Unit):Boolean{
        if(pages.none{it!=null&&autoPage(it)})return true
        if(pages.filterNotNull().filter(::autoPage).all{rankingSavable(it)}){
            if(!rankingExitAgreed)rankingExit=retry
            return rankingExitAgreed
        }
        toast("Home recommendations are loading. Try again or choose Manual in Launcher Settings.")
        return false
    }
    @Composable private fun WorkPausedNote(ink:Color){
        Column(Modifier.fillMaxWidth().padding(24.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)){
            Glyph("briefcase",ink,32.dp)
            Text("Work is paused",color=ink,style=MaterialTheme.typography.titleMedium)
            Text("Your Work home is kept. Turn Work on to use its apps.",color=ink,style=MaterialTheme.typography.bodyMedium,textAlign=TextAlign.Center)
            Button(onClick={pauseWork(false)}){Text("Turn on Work")}
        }
    }
    /** Setup, management and removal of the Work home. [show] opens a home by its page. */
    @Composable private fun WorkProfileDialog(show:(Int)->Unit){
        observeSettings()
        fun close(){workPrompt=""}
        when(workPrompt){
            "setup"->{
                val candidate=remember{workCandidate()}
                val hidden=WorkSpace.hiddenPages(rawPrefs.all)
                fun later(){rawPrefs.edit{putBoolean(WorkSpace.ASKED,true)};close()}
                GlassDialog(onDismissRequest=::later,title={Text("Set up your Work home?")},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
                    Text("Work gets its own home screen, dock and app drawer. Swipe sideways to switch. Universal Search still finds everything.")
                    Text("Your main Personal page stays as it is."+if(hidden>0)" Your other ${if(hidden==1)"Personal page is" else "$hidden Personal pages are"} saved and hidden while Work is set up." else "")
                    if(candidate?.certain==false)Text("This Android version cannot confirm the profile type. Continue only if it is your Work profile.")
                }},confirmButton={TextButton(onClick={close();createWorkHome{show(WorkSpace.PAGE)}}){Text("Set up Work home")}},dismissButton={TextButton(onClick=::later){Text("Not now")}})
            }
            "single"->GlassDialog(onDismissRequest=::close,title={Text("One profile")},text={
                Text("Android shows no Work profile that is turned on. When you add or turn on one, you can set up its home here. You can use up to ${Workspace.PAGE_LIMIT} Personal pages until then.")
            },confirmButton={TextButton(onClick=::close){Text("Close")}})
            "manage"->Menu("Work home",::close,listOf(
                (if(workAvailable)"Pause Work" else "Turn on Work") to {close();pauseWork(workAvailable)},
                "Remove Work home" to {workPrompt="turnOff"}))
            "turnOff"->GlassDialog(onDismissRequest=::close,title={Text("Remove the Work home?")},text={
                Text("The Work home, its dock, folders and widgets are erased from this launcher. Your Work profile and its apps are not changed. Your other Personal pages return.")
            },confirmButton={TextButton(onClick={if(allowLayoutEdit()){close();eraseWorkHome(false);show(WorkSpace.PERSONAL_PAGE)}}){Text("Remove",color=glassScheme().error)}},dismissButton={TextButton(onClick=::close){Text("Cancel")}})
            "removed"->{
                fun done(){rawPrefs.edit{remove(WorkSpace.REMOVED)};close()}
                val pages=pages()
                GlassDialog(onDismissRequest=::done,title={Text("Work profile removed")},text={
                    Text("Android removed your Work profile, so its home, dock, widgets and app history were erased from this launcher. "+if(pages>1)"Your $pages Personal pages are back." else "Your Personal page is unchanged.")
                },confirmButton={TextButton(onClick=::done){Text("OK")}})
            }
        }
    }
    @Composable private fun RankingExitPrompt(){
        val change=rankingExit?:return
        val mode=if(homeMode(activePage())=="recent")"Recently used" else "Most used"
        GlassDialog(onDismissRequest={rankingExit=null},title={Text("Switch to manual?")},text={
            Text("This page is ranked by $mode. Changing it turns ranking off and keeps the apps you see now. You can turn ranking back on in Launcher Settings under Home app selection."+if(twoHomes())" It is set for Personal and Work separately." else "")
        },confirmButton={TextButton(onClick={
            rankingExit=null;rankingExitAgreed=true
            try{change()}finally{rankingExitAgreed=false}
        }){Text("Switch to manual")}},dismissButton={TextButton(onClick={rankingExit=null}){Text("Keep ranking")}})
    }
    private fun pageCells(page:Int):List<String?>{
        val tiles=pageTiles(page)
        val raw=if(autoPage(page))"" else prefs.getString(WorkspaceSlots.key(page),"").orEmpty()
        val cells=WorkspaceSlots.arrange(tiles,raw,prefs.getInt("rows",HomeDefaults.ROWS),homeColumns())
        return if(autoPage(page))HomeGrid.flow(tiles,cells,homeColumns(),homeBlocks(page).mapNotNull{it.saved}) else cells
    }
    private fun widgetBlock(slot:Int)=HomePages.widgetBlock(slot)
    private fun blockSlot(key:String)=HomePages.blockSlot(key)
    private fun isBlock(key:String)=key.startsWith("widget:")||key in HomeCompanions.titles
    private fun blockPref(page:Int,key:String)=HomePages.blockKey(page,key)
    private fun homeBlocks(page:Int):List<HomeGrid.Block> =HomePages.blocks(prefs.all,page)
    private fun homeGrid(page:Int)=HomeGrid.arrange(homeColumns(),pageCells(page),homeBlocks(page))
    /** Record where everything already is, so an edit cannot shift an item nobody touched. */
    private fun keepBlocks(editor:SharedPreferences.Editor,page:Int){
        homeGrid(page).positions.forEach{(key,span)->editor.putString(blockPref(page,key),span.encode())}
    }
    /** Pins whose app is missing keep their place but are not drawn. */
    private fun unseenTiles(page:Int):Set<String> =
        if(!hasPersonalCatalog||AppRefreshPolicy.pendingCatalog(appsLoading,appsLoadFailed))emptySet()
        else pageTiles(page).filter{!it.startsWith("folder:")&&(!ProfileHomePins.valid(it)||(isWorkPage(page)&&workAvailable&&currentRelated()!=null))&&app(it)==null}.toSet()
    private fun placeBlock(key:String,from:Int,to:Int,row:Int,column:Int):Boolean{
        if(!allowLayoutEdit()||from !in 0 until pages()||to !in 0 until pages())return false
        val current=homeGrid(from).blocks[key]?:return false
        val span=HomeGrid.landBlock(homeGrid(to),key.takeIf{from==to},current.w,current.h,row,column)
        if(span==null){toast("Not enough space on this page");return false}
        if(from==to&&span==homeGrid(from).positions[key]&&(row!=current.row||column!=current.col)){toast("No room there. Move something first or make this smaller.");return false}
        return saveBlock(key,from,to,span)
    }
    private fun saveBlock(key:String,from:Int,to:Int,span:HomeGrid.Span?):Boolean{
        if(!allowLayoutEdit())return false
        // Only GoreeCloud Glance may be moved to Work, and only by an explicit choice.
        if(from!=to&&twoHomes()&&key!=HomeCompanions.GLANCE){toast("Personal and Work items stay in their own home");return false}
        val slot=blockSlot(key)
        if(slot!=null&&prefs.getInt("pending_widget",-1)>=0){toast("Finish the current widget first");return false}
        val editor=prefs.edit();keepBlocks(editor,from);if(from!=to)keepBlocks(editor,to)
        var destination=key
        if(from!=to){
            editor.remove(blockPref(from,key))
            if(slot!=null){
                val id=widgetId(from,slot)
                val next=WidgetSlots.transferSlot(WidgetTarget(from,slot,id),widgetIds(from),widgetIds(to),to)
                if(next==null){toast("This page cannot hold another widget");return false}
                val height=prefs.getInt(WidgetSlots.heightKey(from,slot),120)
                editor.remove(WidgetSlots.idKey(from,slot)).remove(WidgetSlots.heightKey(from,slot))
                    .putInt(WidgetSlots.idKey(to,next),id).putInt(WidgetSlots.heightKey(to,next),height)
                destination=widgetBlock(next)
            }else if(to==primaryHomePage())editor.remove(HomeCompanions.pageKey(key)) else editor.putInt(HomeCompanions.pageKey(key),to)
        }
        if(span==null)editor.remove(blockPref(to,destination)) else editor.putString(blockPref(to,destination),span.encode())
        if(!editor.commit()){toast("Could not save Home position");return false}
        revision++;return true
    }
    private fun changeHomeGrid(rows:Int,columns:Int){
        val old=homeColumns()
        val editor=prefs.edit()
        for(page in 0 until pages())if(!autoPage(page)&&pageTiles(page).isNotEmpty()){
            val next=HomeGrid.regrid(pageCells(page),old,rows,columns)
            finishTiles(editor,page,next)
        }
        editor.putInt("rows",rows).putInt("columns",columns)
        if(editor.commit())revision++ else toast("Could not save Home grid")
    }
    private fun finishTiles(editor:SharedPreferences.Editor,page:Int,cells:List<String?>){
        editor.putString(Workspace.pageKey(page),cells.filterNotNull().joinToString("\n")).putString(WorkspaceSlots.key(page),WorkspaceSlots.encode(cells))
    }
    private fun finishManualEdit(editor:SharedPreferences.Editor,page:Int,tiles:List<String>,cells:List<String?>?=null) {
        keepBlocks(editor,page)
        editor.putString(Workspace.pageKey(page),tiles.joinToString("\n"))
        if(cells!=null)editor.putString(WorkspaceSlots.key(page),WorkspaceSlots.encode(cells))
        else {
            // Pin, remove and reorder change only the items involved.
            val positions=WorkspaceSlots.retain(pageCells(page),tiles,homeColumns(),homeGrid(page).blocked)
            if(positions!=null)editor.putString(WorkspaceSlots.key(page),positions.joinToString(",")) else editor.remove(WorkspaceSlots.key(page))
        }
        if(autoPage(page)){
            editor.putString(modeKey(page),"manual")
        }
    }
    private fun editPage(page:Int,tiles:List<String>){
        if(!allowLayoutEdit()||!allowAutomaticPageEdit(page){editPage(page,tiles)})return
        val automatic=autoPage(page)
        val editor=prefs.edit();finishManualEdit(editor,page,tiles);editor.apply();revision++
    }
    /** An added icon stands on a ranked page beside the ranked apps, so taking it away does not end the ranking. */
    private fun removeAdded(page:Int,key:String){
        if(!allowLayoutEdit())return
        val editor=prefs.edit();HomePages.remove(prefs.all,page,key).forEach{(name,value)->editor.putString(name,value)}
        if(editor.commit())revision++ else toast("Could not save Home")
    }
    private fun togglePage(page:Int,item:String){
        if(crossesHome(item,null,page))return
        val old=pageTiles(page);val next=Workspace.toggle(old,item,homeCapacity())
        if(next==old)toast("Page is full; add another home screen") else editPage(page,next)
    }
    private fun changePageOrder(order:List<Int>,preservePrimary:Boolean=false):Boolean {
        if(!allowLayoutEdit())return false
        if(twoHomes()){toast("Personal and Work each have one home");return false}
        if(prefs.getInt("pending_widget",-1)>=0){toast("Finish or cancel the pending widget first");return false}
        val primary=primaryHomePage()
        val automatic=!preservePrimary&&autoPage(primary)&&order.indexOf(primary)!=primary
        if(automatic&&!allowAutomaticPageEdit(primary){changePageOrder(order,preservePrimary)})return false
        val source=prefs.all.toMutableMap()
        if(automatic)source[Workspace.pageKey(primary)]=pageTiles(primary).joinToString("\n")
        if(preservePrimary){
            source[HomePageSettings.PRIMARY_KEY]=primary
            source[HomePageSettings.DEFAULT_KEY]=HomeDefaults.defaultPage(prefs.all)
        }
        savePageVersion()
        val mapped=PageOrder.remap(source,order)
        val editor=prefs.edit()
        (0 until Workspace.MAX_PAGES).flatMap(PageOrder::keys).forEach{editor.remove(it)}
        for((key,value)in mapped)when(value){is String->editor.putString(key,value);is Int->editor.putInt(key,value);is Boolean->editor.putBoolean(key,value)}
        if(automatic)editor.putString("home_mode","manual")
        if(!editor.commit()){toast("Could not save page order");return false}
        if(automatic)toast("Page order changed; home app selection is now Manual")
        revision++;return true
    }
    private fun deletePage(index:Int):Boolean {
        if(pages()<=1)return false
        if(widgetIds(index).any{it>=0}){toast("Remove widgets before deleting this page");return false}
        val folders=list(Workspace.pageKey(index)).filter{it.startsWith("folder:")}
        if(!changePageOrder(PageOrder.delete(pages(),index)))return false
        prefs.edit{folders.forEach{remove("name_$it");remove("members_$it")}}
        return true
    }
    private fun recommendedLayout(rows:Int,columns:Int){
        if(!allowLayoutEdit())return
        val intents=listOf(
            Intent(Intent.ACTION_DIAL,"tel:".toUri()),
            Intent(Intent.ACTION_SENDTO,"smsto:".toUri()),
            Intent(Intent.ACTION_SENDTO,"mailto:".toUri()),
            Intent(Intent.ACTION_VIEW,"https://example.invalid/".toUri()),
            Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
            Intent(Intent.ACTION_VIEW,"geo:0,0".toUri())
        )
        val hidden=list("hidden").toSet()
        val candidates=intents.map{intent->
            val resolved=runCatching{packageManager.resolveActivity(intent,PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName}.getOrNull()
            val packages=runCatching{packageManager.queryIntentActivities(intent,PackageManager.MATCH_DEFAULT_ONLY).mapNotNull{it.activityInfo?.packageName}.distinct()}.getOrDefault(emptyList())
            val ordered=listOfNotNull(resolved)+packages
            ordered.firstNotNullOfOrNull{pkg->apps.firstOrNull{it.key.substringBefore('/')==pkg&&it.key !in hidden}?.key}
        }
        val dockSlots=DockLayout.slots(prefs.getInt("dock_slots",DockLayout.DEFAULT_SLOTS))
        val (dock,home)=HomeDefaults.select(candidates,apps.map{it.key},hidden,columns,dockSlots)
        val firstSeed=!prefs.getBoolean("seeded",false)
        val snapshot=prefs.all
        val pageSeed=HomeDefaults.seedPages(snapshot,home)
        prefs.edit {
            putString("dock",dock.joinToString("\n"))
            remove(WorkspaceSlots.key(HomeDefaults.primaryPage(snapshot)))
            for((key,value)in pageSeed)when(value){is String->putString(key,value);is Int->putInt(key,value)}
            putInt("rows",rows);putInt("columns",columns);putBoolean("seeded",true)
            if(firstSeed&&!snapshot.containsKey("show_dock"))putBoolean("show_dock",true)
            if(firstSeed&&!snapshot.containsKey("swipe_up"))putString("swipe_up","drawer")
        }
        revision++
        if(dock.size<dockSlots)toast("Some dock app types are unavailable; pin a replacement from the drawer")
    }
    private fun seed() {
        val snapshot=prefs.all
        if(prefs.getBoolean("seeded",false)||apps.isEmpty())return
        // Do not seed a fresh workspace until the user has finished or skipped setup.
        if(SetupOptions.fresh(snapshot)&&SetupOptions.shouldShow(snapshot))return
        if(!SetupOptions.fresh(snapshot)){prefs.edit{putBoolean("seeded",true)};return}
        recommendedLayout(prefs.getInt("rows",HomeDefaults.ROWS),prefs.getInt("columns",HomeDefaults.COLUMNS))
    }
    private fun completeSetup(options:SetupOptions?):Boolean {
        if(!allowLayoutEdit())return false
        val snapshot=prefs.all
        val editor=prefs.edit()
        options?.values()?.forEach{(key,value)->when(value){is String->editor.putString(key,value);is Boolean->editor.putBoolean(key,value);is Int->editor.putInt(key,value)}}
        // The tips follow the first setup. Going through setup again, or an update, does not bring them back.
        if(snapshot["home_onboarding_done"]!=true)editor.putString(TipGuide.WAITING,TipGuide.encode(TipGuide.series(options?.up?:prefs.getString("swipe_up","drawer")!!,options?.down?:prefs.getString("swipe_down",SearchPresentation.DEFAULT_SWIPE_DOWN)!!)))
        editor.putBoolean("setup_to_remember",true)
        if(!editor.putBoolean("home_onboarding_done",true).commit()){toast("Could not save setup; try again");return false}
        if(SetupOptions.fresh(snapshot))seed()
        revision++
        return true
    }
    private fun launcherVersion()=runCatching{packageManager.getPackageInfo(packageName,0).versionName}.getOrNull().orEmpty()
    private fun toast(message: String) = Toast.makeText(this,message,Toast.LENGTH_SHORT).show()
    private fun app(key: String) = appIndex[key]?:workIndex[key]?:pinIndex[key]
    /** Icons that other apps added with the person's agreement. Null until they were read once. */
    private var pins by mutableStateOf<List<PinnedShortcuts.Shown>?>(null)
    private val pinIndex by derivedStateOf{pins.orEmpty().associate{it.record.key to InstalledApp(it.record.key,it.record.label,it.icon?.toDrawable(resources)?:packageManager.defaultActivityIcon,it.record.label,"")}}
    private var pinLoad:Job?=null
    private fun loadPins(){
        pinLoad?.cancel()
        pinLoad=lifecycleScope.launch{val read=withContext(Dispatchers.IO){PinnedShortcuts.load(applicationContext,rawPrefs)};ensureActive();if(read!=pins)pins=read}
    }
    private fun launchPin(key:String){
        val pin=pins.orEmpty().firstOrNull{it.record.key==key}
        when{
            pin==null->toast("Shortcut is unavailable")
            pin.off!=null->toast(pin.off)
            !PinnedShortcuts.start(this,pin.record)->{toast(if(isDefaultHome())"Shortcut is unavailable" else "Make GoreeCloud Launcher your home app to open this shortcut");loadPins()}
        }
    }
    /** Icons the measured dock width can hold; only narrow displays lower it. */
    private var dockWidthFit=DockLayout.MAX_APPS
    private fun dockRoom()=DockLayout.room(prefs.getInt("dock_pages",1),minOf(DockLayout.slots(prefs.getInt("dock_slots",DockLayout.DEFAULT_SLOTS)),dockWidthFit))
    private fun dockAccepts(key:String):Boolean{
        if(DockLayout.fits(dockShown(),key,dockRoom()))return true
        toast(if(DockLayout.paged(prefs.getInt("dock_pages",1)))"Dock is full" else "Dock is full. Remove an app or turn on Dock pages.")
        return false
    }
    private fun dockShown():List<String> =
        DockLayout.shown(list(dockKey()),if(activePage()==WorkSpace.PAGE)workAvailable&&currentRelated()!=null else hasPersonalCatalog&&!AppRefreshPolicy.pendingCatalog(appsLoading,appsLoadFailed)){app(it)!=null}
    private fun packageOf(key:String)=ComponentName.unflattenFromString(SearchDiscovery.component(key))?.packageName
    private fun profileLabel(launcher:android.content.pm.LauncherApps,user:android.os.UserHandle):String? {
        val current=user==android.os.Process.myUserHandle()
        if(Build.VERSION.SDK_INT>=35){
            val type=launcher.getLauncherUserInfo(user)?.userType
            if(type==SearchDiscovery.MANAGED_TYPE)return SearchDiscovery.WORK
            if(current&&type!="android.os.usertype.profile.PRIVATE")return SearchDiscovery.STANDARD
            return SearchDiscovery.otherProfileLabel(type,true)
        }
        return if(current){
            if(Build.VERSION.SDK_INT>=30&&getSystemService(android.os.UserManager::class.java).isManagedProfile)SearchDiscovery.WORK
            else SearchDiscovery.STANDARD
        }else SearchDiscovery.OTHER
    }
    private fun profileAvailable(launcher:android.content.pm.LauncherApps,user:android.os.UserHandle):Boolean{
        val users=getSystemService(android.os.UserManager::class.java)
        return user in launcher.profiles&&!users.isQuietModeEnabled(user)&&users.isUserUnlocked(user)&&profileLabel(launcher,user)!=null
    }
    private fun searchCatalog(allApps:List<InstalledApp>):List<SearchApp>{
        val launcher=getSystemService(android.content.pm.LauncherApps::class.java)
        val users=getSystemService(android.os.UserManager::class.java)
        val current=android.os.Process.myUserHandle()
        val label=runCatching{profileLabel(launcher,current)}.getOrNull()?:SearchDiscovery.STANDARD
        val own=allApps.map{a->
            val changed=runCatching{packageManager.getPackageInfo(a.key.substringBefore('/'),0).let{maxOf(it.firstInstallTime,it.lastUpdateTime)}}.getOrDefault(0L)
            SearchApp(a,SearchDiscovery.Entry(a.key,a.key,label,changed))
        }
        return (own+relatedApps().entries).sortedBy{it.app.label.lowercase(Locale.ROOT)}.distinctBy{it.entry.key}
    }
    /** Only Android-visible related profiles. Do not request private-space access or persist their catalog. */
    private fun relatedApps():RelatedApps{
        val launcher=getSystemService(android.content.pm.LauncherApps::class.java)
        val users=getSystemService(android.os.UserManager::class.java)
        val current=android.os.Process.myUserHandle()
        val profiles=mutableSetOf<String>()
        val available=mutableSetOf<String>()
        val entries=runCatching{launcher.profiles}.getOrDefault(emptyList()).filter{it!=current}.flatMap{user->
            runCatching{
                val confirmed=workSerial!=null&&users.getSerialNumberForUser(user)==workSerial
                val kind=if(confirmed)SearchDiscovery.WORK else profileLabel(launcher,user)?:return@runCatching emptyList<SearchApp>()
                profiles+=kind
                if(!profileAvailable(launcher,user))return@runCatching emptyList<SearchApp>()
                val serial=users.getSerialNumberForUser(user)
                if(serial<0)return@runCatching emptyList<SearchApp>()
                val activities=launcher.getActivityList(null,user)
                available+=kind
                activities.filter{it.componentName.packageName!=packageName}.mapNotNull{info->
                    runCatching{
                        val component=info.componentName.flattenToString()
                        val id=SearchDiscovery.profileKey(component,serial)
                        val name=info.label.toString()
                        val icon=if(kind==SearchDiscovery.OTHER)info.getBadgedIcon(0) else info.getIcon(0)
                        SearchApp(InstalledApp(id,name,icon,name,categoryName(info.applicationInfo.category)),
                            SearchDiscovery.Entry(id,component,kind,info.firstInstallTime))
                    }.getOrNull()
                }
            }.getOrDefault(emptyList())
        }
        return RelatedApps(profiles,available,entries.sortedBy{it.app.label.lowercase(Locale.ROOT)}.distinctBy{it.entry.key})
    }
    private fun localUsageRecords()=UsageRank.decode(prefs.getString("local_launch_history","").orEmpty())
    private fun searchHistoryEnabled()=prefs.getBoolean(SearchDiscovery.HISTORY_ENABLED,SearchDiscovery.DEFAULT_HISTORY_ENABLED)
    private fun setSearchHistory(enabled:Boolean):Boolean{
        // Persist the consent flag and deletion together before acknowledging a change.
        // Starting a fresh opt-in session cannot resurrect an earlier history.
        val editor=prefs.edit().putBoolean(SearchDiscovery.HISTORY_ENABLED,enabled)
        if(!enabled||!searchHistoryEnabled())editor.remove(SearchDiscovery.HISTORY_KEY)
        val saved=editor.commit()
        revision++
        if(!saved){toast("Could not save search privacy setting");return false}
        return true
    }
    /** Local, non-credential preferences share the main settings catalog. */
    private fun localSearchSettings(open:(String)->Unit):List<SettingEntry>{
        fun toggleEntry(title:String,detail:String,key:String,default:Boolean=true):SettingEntry{
            val enabled=prefs.getBoolean(key,default)
            return SettingEntry(title,detail,enabled){
                if(prefs.edit().putBoolean(key,!prefs.getBoolean(key,default)).commit())revision++
                else toast("Could not save search setting")
            }
        }
        return listOf(
            toggleEntry("Search installed apps","Visible apps only","search_apps_enabled"),
            toggleEntry("Search contacts","Local contacts · requires Android permission","search_contacts_enabled"),
            toggleEntry("Search app shortcuts","Requires default launcher access","search_shortcuts_enabled"),
            toggleEntry("Search calculator","Offline arithmetic","search_calculator_enabled"),
            toggleEntry("Search unit conversions","Offline conversions",SearchConversions.ENABLED),
            toggleEntry("Search device actions","Android settings shortcuts","search_actions_enabled"),
            toggleEntry("Search result filters","Filter typed searches by category","search_result_filters"),
            toggleEntry("Limit search apps to one row","Expand results when needed",SearchConversions.COMPACT,false),
            toggleEntry("Search keyboard automatically","Focus query when opening search",SearchConversions.KEYBOARD),
            SettingEntry("Search result order",SearchOrder.labels.getValue(SearchOrder.sanitize(prefs.getString("search_result_order",null)))){open("searchResultOrder")},
            SettingEntry("Allow contacts access",if(NativeSearchSources.contactsGranted(this))"Allowed · manage in Android settings" else "Android permission required"){
                if(!NativeSearchSources.contactsGranted(this))contactPermission.launch(android.Manifest.permission.READ_CONTACTS)
                else runCatching{startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+packageName)))}
            },
            prefs.getString(WebSearchEngine.ORIGIN_KEY,null).let{server->
                SettingEntry("GoreeCloud Search server",WebSearchEngine.status(server)){open("searchServer")}
            },
            prefs.getBoolean(WebSearchEngine.ENABLED_KEY,true).let{on->
                SettingEntry("Web search",if(on)WebSearchEngine.label(prefs.getString(WebSearchEngine.ORIGIN_KEY,null))+" · opens in your browser when you tap it" else "Off",on){
                    if(prefs.edit().putBoolean(WebSearchEngine.ENABLED_KEY,!on).commit())revision++
                    else toast("Could not save web search preference")
                }
            },
            SettingEntry("Configure AI Support","OpenRouter · encrypted or one search session"){open("searchAiCredentials")},
            toggleEntry("Send AI questions directly","Explicit Ask OpenRouter only · web AI always asks","search_ai_direct",false)
        )
    }
    private fun searchRecords():Map<String,UsageRank.Record>{
        if(!searchHistoryEnabled())return emptyMap()
        // Consent for Universal Search is independent of automatic home recommendations.
        // Never resurrect home history after search history is disabled and erased.
        return UsageRank.decode(prefs.getString(SearchDiscovery.HISTORY_KEY,"").orEmpty())
    }
    private fun appLocked(key:String)=packageOf(key)?.let(pinStore::locked)==true
    private fun launchApp(key:String){
        if(appLocked(key)){pinRequest=PinRequest(key,"launch");return}
        launchVerified(key)
    }
    private fun launchVerified(key: String) {
        if(PinnedShortcuts.isPin(key)){launchPin(key);return}
        val component = ComponentName.unflattenFromString(SearchDiscovery.component(key)) ?: return
        try {
            if(key.startsWith("profile:")){
                val componentKey=SearchDiscovery.component(key)
                if(SearchDiscovery.visible(listOf(SearchDiscovery.Entry(key,componentKey,SearchDiscovery.OTHER,0)),list("hidden").toSet()).isEmpty()){
                    toast("Profile app is unavailable");return
                }
                val launcher=getSystemService(android.content.pm.LauncherApps::class.java)
                val serial=SearchDiscovery.serial(key)?:return
                val user=getSystemService(android.os.UserManager::class.java).getUserForSerialNumber(serial)
                if(user==null||user==android.os.Process.myUserHandle()||!runCatching{profileAvailable(launcher,user)&&launcher.isActivityEnabled(component,user)}.getOrDefault(false)){
                    toast("Profile app is unavailable");return
                }
                launcher.startMainActivity(component,user,null,opening(key))
            }else startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(component)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED),opening(key))
            recordSuccessfulLaunch(key)
        } catch (_: ActivityNotFoundException) { toast("App is unavailable"); loadApps() }
        catch (_: SecurityException) { toast("App is unavailable"); loadApps() }
    }
    /** Successful launches always update local ranking; optional search suggestions retain independent consent. */
    private fun recordSuccessfulLaunch(key:String){
        val search=searchHistoryEnabled()
        val now=System.currentTimeMillis()
        val editor=prefs.edit()
        if(search)editor.putString(SearchDiscovery.HISTORY_KEY,UsageRank.encode(UsageRank.next(searchRecords(),key,now)))
        editor.putString("local_launch_history",UsageRank.encode(UsageRank.next(localUsageRecords(),key,now)))
        // Persist the bounded launch event before this activity stops, then invalidate recommendations.
        val saved=editor.commit();revision++
        if(!saved)toast("Could not save local launch history")
    }
    private fun appInfo(key: String) {
        if(WorkSpace.isWork(key)){
            val component=ComponentName.unflattenFromString(SearchDiscovery.component(key));val user=SearchDiscovery.serial(key)?.let{getSystemService(android.os.UserManager::class.java).getUserForSerialNumber(it)}
            if(component==null||user==null||runCatching{getSystemService(android.content.pm.LauncherApps::class.java).startAppDetailsActivity(component,user,null,null)}.isFailure)toast("App settings unavailable")
            return
        }
        val name=ComponentName.unflattenFromString(key)?.packageName ?: return
        runCatching { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.fromParts("package",name,null))) }
            .onFailure { toast("App settings unavailable") }
    }
    /** The app and profile that Uninstall is about, or null when it is not offered. */
    private fun removable(key:String):Pair<String,android.os.UserHandle>?{
        if(PinnedShortcuts.isPin(key))return null
        val pkg=ComponentName.unflattenFromString(SearchDiscovery.component(key))?.packageName?:return null
        val users=getSystemService(android.os.UserManager::class.java)
        val user=(if(WorkSpace.isWork(key))SearchDiscovery.serial(key)?.let(users::getUserForSerialNumber) else android.os.Process.myUserHandle())?:return null
        val flags=runCatching{getSystemService(android.content.pm.LauncherApps::class.java).getApplicationInfo(pkg,0,user).flags}.getOrNull()?:return null
        val rules=runCatching{users.getUserRestrictions(user)}.getOrDefault(Bundle.EMPTY)
        val forbidden=rules.getBoolean(android.os.UserManager.DISALLOW_UNINSTALL_APPS)||rules.getBoolean(android.os.UserManager.DISALLOW_APPS_CONTROL)
        return if(AppRemoval.offered(pkg,packageName,flags,forbidden))pkg to user else null
    }
    /** Android asks, removes the app and tells the launcher, which then clears its icons. */
    private fun uninstall(key:String){
        val (pkg,user)=removable(key)?:run{toast("This app cannot be uninstalled");return}
        runCatching{startActivity(Intent(Intent.ACTION_DELETE,Uri.fromParts("package",pkg,null)).putExtra(Intent.EXTRA_USER,user))}.onFailure{toast("Uninstalling is not available")}
    }
    private fun isDefaultHome():Boolean=runCatching {
        if(Build.VERSION.SDK_INT>=29){
            val roles=getSystemService(RoleManager::class.java)
            if(roles!=null&&roles.isRoleAvailable(RoleManager.ROLE_HOME))return@runCatching roles.isRoleHeld(RoleManager.ROLE_HOME)
        }
        packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName==packageName
    }.getOrDefault(false)
    private fun requestHomeRole(){
        if(isDefaultHome()){toast("GoreeCloud Launcher is already your default home");return}
        val requested=runCatching{
            if(Build.VERSION.SDK_INT<29)return@runCatching false
            val roles=getSystemService(RoleManager::class.java)
            if(roles==null||!roles.isRoleAvailable(RoleManager.ROLE_HOME))return@runCatching false
            homeRoleRequest.launch(roles.createRequestRoleIntent(RoleManager.ROLE_HOME));true
        }.getOrDefault(false)
        if(!requested)defaultHome()
    }
    private fun badgeStyle()=BadgeStyle.resolve(prefs.getBoolean(NotificationBadges.ENABLED,false),prefs.getString(BadgeStyle.KEY,null))
    private fun badgeEnabled()=badgeStyle()!=BadgeStyle.OFF
    private fun badgeDetail()=when{
        !badgeEnabled()->"Off · no notification counts"
        !NotificationBadges.granted(this)->"Allow Android notification access"
        !NotificationBadges.connected.value->"Waiting for notification listener"
        badgeStyle()==BadgeStyle.DOT->"Dot · active notifications only"
        else->"Count · active notifications only"
    }
    private fun setBadgeStyle(style:BadgeStyle):Boolean{
        val enabled=style!=BadgeStyle.OFF
        if(!prefs.edit().putString(BadgeStyle.KEY,style.stored).putBoolean(NotificationBadges.ENABLED,enabled).commit()){
            toast("Could not save badge setting");return false
        }
        revision++
        NotificationBadges.refreshBinding(this,enabled)
        return true
    }
    private fun openNotificationAccess(){
        runCatching{startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))}
            .onFailure{toast("Open Android Settings → Special app access → Notification access")}
    }
    @Composable private fun badgeCount(key:String):Int{
        // Observe both snapshot values even when access is denied. Reconnection
        // must invalidate the badge after permission is restored in Android.
        val connected=NotificationBadges.connected.value
        val counts=NotificationBadges.counts.value
        if(!badgeEnabled()||!connected||!NotificationBadges.granted(this)||PinnedShortcuts.isPin(key))return 0
        val pkg=packageOf(key)?:return 0
        val serial=SearchDiscovery.serial(key)?:runCatching{
            getSystemService(android.os.UserManager::class.java).getSerialNumberForUser(android.os.Process.myUserHandle())
        }.getOrDefault(-1L)
        return counts[BadgeCounts.key(pkg,serial)]?:0
    }
    @Composable private fun NotificationBadge(count:Int,modifier:Modifier){
        val style=remember(revision){badgeStyle()}
        if(!style.visible(count))return
        val scheme=MaterialTheme.colorScheme
        Surface(modifier=modifier.semantics{contentDescription=if(style==BadgeStyle.DOT)"Active notifications" else "$count active notifications"},
            shape=CircleShape,color=scheme.error,contentColor=scheme.onError,border=BorderStroke(1.dp,scheme.surface)){
            if(style==BadgeStyle.DOT)Box(Modifier.size(11.dp)) else Text(BadgeCounts.label(count),Modifier.padding(horizontal=4.dp,vertical=1.dp),style=MaterialTheme.typography.labelSmall,fontWeight=FontWeight.Bold,maxLines=1)
        }
    }
    private fun defaultHome() {
        // Android's Home picker is the primary path. ROLE_HOME requests on some
        // devices can return without presenting a chooser; don't treat launch as success.
        val opened=runCatching {
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
            homeSettingsPending=true
            true
        }.getOrDefault(false)
        if(opened){toast("Select Launcher as your Home app");return}
        if(Build.VERSION.SDK_INT>=29&&!isDefaultHome()){
            val requested=runCatching {
                val roles=getSystemService(RoleManager::class.java)
                if(roles!=null&&roles.isRoleAvailable(RoleManager.ROLE_HOME)){
                    homeRoleRequest.launch(roles.createRequestRoleIntent(RoleManager.ROLE_HOME));true
                }else false
            }.getOrDefault(false)
            if(requested)return
        }
        runCatching{
            startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
            homeSettingsPending=true
            toast("Choose Home app → Launcher")
        }.onFailure{
            runCatching{startActivity(Intent(Settings.ACTION_SETTINGS))}
            toast("Open Android Settings → Apps → Default apps → Home app and choose Launcher")
        }
    }
    private fun toggle(key: String, item: String, cap: Int) {
        val old=list(key); val next=Workspace.toggle(old,item,cap)
        if (next == old) toast("No more slots available") else put(key,next)
    }
    private fun newFolder(page: Int, name: String, members: List<String>) {
        if(!allowLayoutEdit()||!allowAutomaticPageEdit(page){newFolder(page,name,members)})return
        val old=pageTiles(page)
        if (old.size >= homeCapacity()) { toast("Page is full"); return }
        val id="folder:"+UUID.randomUUID()
        val automatic=autoPage(page)
        val editor=prefs.edit().putString("name_$id",name.trim().take(40)).putString("members_$id",members.distinct().take(40).joinToString("\n"))
        finishManualEdit(editor,page,old+id);editor.apply();revision++
    }
    private fun removeFolder(page: Int, id: String) {
        if(!allowLayoutEdit()||!allowAutomaticPageEdit(page){removeFolder(page,id)})return
        val automatic=autoPage(page)
        val editor=prefs.edit().remove("name_$id").remove("members_$id")
        finishManualEdit(editor,page,pageTiles(page)-id);editor.apply();revision++
    }
    private fun movePage(source:Int,target:Int,item:String):Boolean {
        if(!allowLayoutEdit()||!allowAutomaticPageEdit(source,target){movePage(source,target,item)})return false
        if(source==target||target !in 0 until pages()||crossesHome(item,source,target))return false
        val before=pageTiles(source);val targetTiles=pageTiles(target)
        if(item !in targetTiles&&targetTiles.size>=homeCapacity()){toast("Target page is full");return false}
        val after=Workspace.transfer(before,targetTiles,item)
        if(after.first==before){toast("Cannot move to this page");return false}
        val automatic=autoPage(source)||autoPage(target)
        val editor=prefs.edit()
        finishManualEdit(editor,source,after.first);finishManualEdit(editor,target,after.second)
        editor.apply()
        revision++;return true
    }
    private fun widgetId(page:Int,slot:Int=0)=prefs.getInt(WidgetSlots.idKey(page,slot),-1)
    private fun widgetIds(page:Int)=List(WidgetSlots.CAPACITY){widgetId(page,it)}
    private fun validWidget(target:WidgetTarget)=target.page in 0 until pages()&&target.matches(widgetId(target.page,target.slot))
    private fun moveWidgetToPage(target:WidgetTarget,destination:Int):Boolean{
        if(!allowLayoutEdit()||!validWidget(target)||destination !in 0 until pages()||destination==target.page)return false
        val key=widgetBlock(target.slot)
        val current=homeGrid(target.page).blocks[key]?:return false
        return placeBlock(key,target.page,destination,current.row,current.col)
    }
    private fun widgetEdit(target:WidgetTarget,edit:(HomeGrid.Page,String)->HomeGrid.Span?):Boolean{
        if(!allowLayoutEdit()||!validWidget(target))return false
        val key=widgetBlock(target.slot)
        return saveBlock(key,target.page,target.page,edit(homeGrid(target.page),key)?:return false)
    }
    /** Measured size of one Home cell, for the first size of a new widget. */
    private var homeCellWidth=76f
    private var homeCellHeight=100f
    private fun widgetSpan(page:Int,info:AppWidgetProviderInfo):HomeGrid.Span?{
        val density=resources.displayMetrics.density
        val columns=homeColumns();val grid=homeGrid(page)
        fun cells(px:Int,cell:Float)=kotlin.math.ceil(px/density/cell-.05f).toInt()
        val w=(if(Build.VERSION.SDK_INT>=31&&info.targetCellWidth>0)info.targetCellWidth else cells(info.minWidth,homeCellWidth)).coerceIn(1,columns)
        val h=(if(Build.VERSION.SDK_INT>=31&&info.targetCellHeight>0)info.targetCellHeight else cells(info.minHeight,homeCellHeight)).coerceIn(1,HomeDefaults.rowRange.last)
        // Prefer the requested size, then the largest smaller one that fits without moving anything.
        return (h downTo 1).flatMap{height->(w downTo 1).map{width->width to height}}.sortedByDescending{it.first*it.second}
            .firstNotNullOfOrNull{(width,height)->HomeGrid.landBlock(grid,null,width,height,0,0)}
    }
    private fun clearPending(delete: Boolean) {
        val id=prefs.getInt("pending_widget",-1)
        if (delete && id >= 0) runCatching { widgetHost.deleteAppWidgetId(id) }
        prefs.edit { remove("pending_widget").remove("pending_page").remove("pending_slot") }; revision++
    }
    private fun beginWidget(page: Int, provider: AppWidgetProviderInfo) {
        if(!allowLayoutEdit())return
        if(page !in 0 until pages()||prefs.getInt("pending_widget",-1)>=0){toast("Finish the current widget first");return}
        val slot=WidgetSlots.freeSlot(widgetIds(page))?:run{toast("This page cannot hold another widget");return}
        if(twoHomes()&&provider.profile!=(if(isWorkPage(page))workUser() else android.os.Process.myUserHandle())){toast("Personal and Work items stay in their own home");return}
        if(widgetSpan(page,provider)==null){toast("No free space on this page");return}
        val id=runCatching { widgetHost.allocateAppWidgetId() }.getOrElse { toast("Widget host unavailable"); return }
        prefs.edit { putInt("pending_widget",id).putInt("pending_page",page).putInt("pending_slot",slot) }
        try {
            if (manager.bindAppWidgetIdIfAllowed(id,provider.profile,provider.provider,null)) configureWidget()
            else startActivityForResult(Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER,provider.provider)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE,provider.profile),BIND)
        } catch (_: Exception) { clearPending(true); toast("Widget binding unavailable") }
    }
    private fun configureWidget() {
        val id=prefs.getInt("pending_widget",-1)
        val info=manager.getAppWidgetInfo(id)
        if (id<0 || info==null) { clearPending(true); toast("Widget is unavailable"); return }
        try {
            if(info.configure!=null) widgetHost.startAppWidgetConfigureActivityForResult(this,id,0,CONFIGURE,null)
            else finishWidget()
        } catch (_: Exception) { clearPending(true); toast("Widget configuration unavailable") }
    }
    private fun finishWidget() {
        val id=prefs.getInt("pending_widget",-1); val page=prefs.getInt("pending_page",-1)
        val slot=prefs.getInt("pending_slot",0)
        if(id<0 || page !in 0 until pages() || slot !in 0 until WidgetSlots.CAPACITY || widgetId(page,slot)>=0 || manager.getAppWidgetInfo(id)==null) { clearPending(true); return }
        val span=widgetSpan(page,manager.getAppWidgetInfo(id))
        val editor=prefs.edit();keepBlocks(editor,page)
        editor.putInt(WidgetSlots.idKey(page,slot),id).remove("pending_widget").remove("pending_page").remove("pending_slot")
        if(span!=null)editor.putString(WidgetSlots.cellKey(page,slot),span.encode()) else editor.remove(WidgetSlots.cellKey(page,slot))
        editor.apply();revision++
    }
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if (requestCode!=BIND && requestCode!=CONFIGURE) return
        if(resultCode!=Activity.RESULT_OK) clearPending(true)
        else if(requestCode==BIND) configureWidget() else finishWidget()
    }
    private fun removeWidget(page:Int,slot:Int){
        if(!allowLayoutEdit())return
        val id=widgetId(page,slot)
        if(id<0)return
        widgetHost.picture(id)?.let{widgetGhosts["$page:"+widgetBlock(slot)]=it.asImageBitmap()}
        if(runCatching{widgetHost.deleteAppWidgetId(id)}.isFailure){toast("Could not remove widget; try again");return}
        val editor=prefs.edit();keepBlocks(editor,page)
        editor.remove(WidgetSlots.idKey(page,slot)).remove(WidgetSlots.heightKey(page,slot)).remove(WidgetSlots.cellKey(page,slot)).apply();revision++
    }
    private fun placeShortcut(key:String,source:String,destination:String,position:Int):Boolean{
        if(!allowLayoutEdit())return false
        val from=source.removePrefix("page:").toIntOrNull()
        val to=destination.removePrefix("page:").toIntOrNull()
        val memberFolder=source.takeIf{it.startsWith("member:")}?.removePrefix("member:")
        val isFolder=key.startsWith("folder:")
        if(isFolder){
            if(from==null||to==null||from !in 0 until pages()||key !in pageCells(from)||!prefs.contains("members_$key"))return false
        }else if(app(key)==null)return false
        if(source=="dock"&&key !in list(dockKey()))return false
        if(from!=null&&(from !in 0 until pages()||key !in pageCells(from)))return false
        val memberPage=memberFolder?.let{folder->(0 until pages()).singleOrNull{folder in pageCells(it)}}
        if(memberFolder!=null&&(!memberFolder.startsWith("folder:")||key !in list("members_$memberFolder")||memberPage==null))return false
        val remainingMembers=memberFolder?.let{list("members_$it")-key}
        val dissolve=remainingMembers?.isEmpty()==true
        if(source!="drawer"&&source!="dock"&&from==null&&memberFolder==null)return false
        if(crossesHome(key,from?:memberPage?:if(source=="dock")activePage() else null,to?:activePage()))return false
        if(!allowAutomaticPageEdit(from,to,if(dissolve)memberPage else null){placeShortcut(key,source,destination,position)})return false
        if(destination!="dock"&&to==null)return false
        if(from!=null&&from !in 0 until pages()||to!=null&&to !in 0 until pages())return false
        val editor=prefs.edit()
        if(destination=="dock"){
            if(!dockAccepts(key))return false
            val next=DockLayout.placeShown(list(dockKey()),dockShown(),key,position)?:run{toast("Dock is full");return false}
            editor.putString(dockKey(),next.joinToString("\n"))
        }else{
            val original=pageCells(to!!)
            val before=if(dissolve&&memberPage==to)WorkspaceSlots.remove(original,memberFolder!!) else original
            val grid=homeGrid(to).copy(cells=before)
            val index=if(position==Int.MAX_VALUE)before.indexOf(key).takeIf{it>=0}?:WorkspaceSlots.open(before,homeColumns(),grid.blocked) else position
            // Only the released item moves. A swap needs both items on this page.
            val next=HomeGrid.placeApp(grid,key,index,source==destination,unseenTiles(to))?:run{toast("No space on this home page");return false}
            finishManualEdit(editor,to,next.filterNotNull(),next)
        }
        if(source!=destination){
            if(source=="dock")editor.putString(dockKey(),(list(dockKey())-key).joinToString("\n"))
            if(memberFolder!=null&&remainingMembers!=null){
                if(dissolve){
                    editor.remove("members_$memberFolder").remove("name_$memberFolder")
                    if(memberPage!=to){
                        val remaining=WorkspaceSlots.remove(pageCells(memberPage!!),memberFolder)
                        finishManualEdit(editor,memberPage,remaining.filterNotNull(),remaining)
                    }
                }else editor.putString("members_$memberFolder",remainingMembers.joinToString("\n"))
            }
            if(from!=null){
                val remaining=WorkspaceSlots.remove(pageCells(from),key)
                finishManualEdit(editor,from,remaining.filterNotNull(),remaining)
            }
        }
        if(!editor.commit()){toast("Could not save shortcut");return false}
        revision++;return true
    }
    /** Alternative to drag: explicit destinations, with the same guarded membership commit. */
    private fun folderTransferTargets(sourceId:String,key:String):List<FolderDropGate.Target>{
        if(app(key)==null||(0 until pages()).count{sourceId in pageCells(it)}!=1||!prefs.contains("members_$sourceId"))return emptyList()
        val candidates=(0 until pages()).flatMap{page->pageCells(page).mapIndexedNotNull{slot,id->
            id?.takeIf{it.startsWith("folder:")&&prefs.contains("members_$it")}?.let{
                FolderMemberTransfer.Candidate(FolderDropGate.Target(page,slot,it,FolderDropGate.Kind.FOLDER),list("members_$it"))
            }
        }}
        return FolderMemberTransfer.eligibleTargets(key,sourceId,list("members_$sourceId"),candidates)
    }
    /** A member hover moves only membership, never an unrelated Home or dock shortcut. */
    private fun transferFolderMember(key:String,sourceId:String,target:FolderDropGate.Target):Boolean{
        if(!allowLayoutEdit()||app(key)==null||target.kind!=FolderDropGate.Kind.FOLDER||
            target.page !in 0 until pages()||pageCells(target.page).getOrNull(target.slot)!=target.key||
            !prefs.contains("members_$sourceId")||!prefs.contains("members_${target.key}"))return false
        val sourcePage=(0 until pages()).singleOrNull{sourceId in pageCells(it)}?:return false
        val targetPage=(0 until pages()).singleOrNull{target.key in pageCells(it)}?:return false
        if(targetPage!=target.page||crossesHome(key,sourcePage,targetPage))return false
        val plan=FolderMemberTransfer.plan(key,sourceId,target.key,list("members_$sourceId"),list("members_${target.key}"))?:return false
        if(plan.source.isEmpty()&&!allowAutomaticPageEdit(sourcePage){transferFolderMember(key,sourceId,target)})return false
        val editor=prefs.edit().putString("members_${target.key}",plan.destination.joinToString("\n"))
        if(plan.source.isEmpty()){
            editor.remove("members_$sourceId").remove("name_$sourceId")
            val cells=WorkspaceSlots.remove(pageCells(sourcePage),sourceId)
            finishManualEdit(editor,sourcePage,cells.filterNotNull(),cells)
        }else editor.putString("members_$sourceId",plan.source.joinToString("\n"))
        if(!editor.commit()){toast("Could not save folder transfer");return false}
        revision++;toast("Moved to folder");return true
    }
    /** Returns true when the final member was removed and the folder dissolved. */
    private fun removeFolderMember(page:Int,id:String,member:String):Boolean{
        if(!allowLayoutEdit()||page !in 0 until pages()||id !in pageCells(page))return false
        val members=list("members_$id")
        if(member !in members)return false
        val remaining=members-member
        val editor=prefs.edit()
        if(remaining.isEmpty()){
            if(!allowAutomaticPageEdit(page){removeFolderMember(page,id,member)})return false
            editor.remove("members_$id").remove("name_$id")
            val cells=WorkspaceSlots.remove(pageCells(page),id)
            finishManualEdit(editor,page,cells.filterNotNull(),cells)
        }else editor.putString("members_$id",remaining.joinToString("\n"))
        if(!editor.commit()){toast("Could not update folder");return false}
        revision++
        if(remaining.isEmpty())toast("Empty folder removed")
        return remaining.isEmpty()
    }
    /** Folder style pages, opened from settings or a folder's own menu. */
    @Composable private fun FolderStyleRoute(route:String,choice:String,folderHome:String,folderDirect:Boolean,go:(String,String?)->Unit){
        observeSettings()
        when(route){
            "folderAppearance","folderWindow" -> {
                val appearance=route=="folderAppearance"
                val settings=FolderPreferences.from(prefs.all)
                fun choose(key:String){go("folderChoice",key)}
                Menu(if(appearance)"Folder appearance" else "Folder window",{go(folderHome,null)},if(appearance)listOf(
                    "Preview · ${FolderPreferences.previews.getValue(settings.preview)}" to {choose("folder_preview")},
                    "Shape · ${FolderPreferences.shapes.getValue(settings.shape)}" to {choose("folder_shape")},
                    "Surface · ${FolderPreferences.tones.getValue(settings.tone)}" to {go("folderSurface",null)},
                    "Folder title · "+(if(settings.title)"Shown" else "Hidden") to {prefs.edit{putBoolean("folder_title",!settings.title)};revision++},
                    "App labels · "+(if(settings.labels)"Shown" else "Hidden") to {
                        if(prefs.edit().putBoolean("folder_labels",!settings.labels).commit())revision++
                        else toast("Could not save folder label preference")
                    }
                )else listOf(
                    "Window · ${FolderPreferences.windows.getValue(settings.window)}" to {choose("folder_window")},
                    "Scroll · ${FolderPreferences.scrolling.getValue(settings.scroll)}" to {choose("folder_scroll")},
                    "Order · ${FolderPreferences.sorts.getValue(settings.sort)}" to {choose("folder_sort")},
                    "Columns · ${settings.columns}" to {go("folderColumns",null)},
                    "Rows · ${FolderPreferences.rowsLabel(settings.rows)}" to {go("folderRows",null)}
                ))
            }
            "folderSurface" -> FolderSurfacePicker(FolderPreferences.from(prefs.all),{go("folderAppearance",null)}){tone,opacity->
                if(saveFolderSurface(tone,opacity))go("folderAppearance",null)
            }
            "folderChoice" -> {
                val key=choice
                val chosen=FolderPreferences.from(prefs.all).let{when(key){"folder_preview"->it.preview;"folder_shape"->it.shape;"folder_tone"->it.tone;"folder_window"->it.window;"folder_scroll"->it.scroll;else->it.sort}}
                val choices=when(key){
                    "folder_preview"->FolderPreferences.previews;"folder_shape"->FolderPreferences.shapes
                    "folder_tone"->FolderPreferences.tones;"folder_window"->FolderPreferences.windows
                    "folder_scroll"->FolderPreferences.scrolling;"folder_sort"->FolderPreferences.sorts
                    else->emptyMap()
                }
                val back=if(folderDirect)"" else if(key in setOf("folder_preview","folder_shape","folder_tone"))"folderAppearance" else "folderWindow"
                Menu("Choose folder style",{go(back,null)},choices.map{(value,label)->(label+if(value==chosen)" (selected)" else "") to {
                    prefs.edit{putString(key,value)};revision++;go(back,null)
                }})
            }
            "folderColumns","folderRows" -> {
                val byRow=route=="folderRows";val back=if(folderDirect)"" else "folderWindow"
                val chosen=FolderPreferences.from(prefs.all).let{if(byRow)it.rows else it.columns}
                val choices=if(byRow)listOf(0)+(2..FolderPreferences.rowRange.last) else FolderPreferences.columnRange.toList()
                Menu(if(byRow)"Folder rows" else "Folder columns",{go(back,null)},choices.map{n->((if(byRow)FolderPreferences.rowsLabel(n) else "$n")+if(n==chosen)" (selected)" else "") to {
                    prefs.edit{putInt(if(byRow)FolderPreferences.ROWS else FolderPreferences.COLUMNS,n)};revision++;go(back,null)
                }})
            }
        }
    }
    /** Folder choices reachable without leaving Home. They are shared by every folder, like Folder settings. */
    private fun folderStyleActions(open:(String)->Unit):List<Pair<String,()->Unit>> {
        val s=FolderPreferences.from(prefs.all)
        fun flip(key:String,value:Boolean){prefs.edit{putBoolean(key,value)};revision++}
        return listOf(
            "Columns · ${s.columns}" to {open("folderColumns")},
            "Rows · ${FolderPreferences.rowsLabel(s.rows)}" to {open("folderRows")},
            "Folder icon · ${FolderPreferences.previews.getValue(s.preview)}" to {open("folderChoice:folder_preview")},
            (if(s.labels)"Hide app names" else "Show app names") to {flip("folder_labels",!s.labels)},
            "Sort · ${FolderPreferences.sorts.getValue(s.sort)}" to {open("folderChoice:folder_sort")},
            "Window · ${FolderPreferences.windows.getValue(s.window)}" to {open("folderChoice:folder_window")},
            (if(s.search)"Hide folder search" else "Show folder search") to {flip("folder_search",!s.search)})
    }
    /** Settings live in preferences; reading the revision makes a separate composable follow their changes. */
    private fun observeSettings()=revision
    @Composable private fun FolderContextMenu(id:String,anchor:Rect?,holding:Boolean,locked:Boolean,count:Int,open:(String)->Unit){
        observeSettings()
        val actions=buildList<Pair<String,()->Unit>>{
            add("Open folder" to {open("folder")})
            if(!locked){
                add("Edit apps and name" to {open("editFolder")})
                add("Reorder apps" to {open("folderOrder")})
                add("Folder appearance" to {open("folderAppearance")})
                addAll(folderStyleActions(open))
                if(count>1)add("Move to another page" to {open("movePage")})
                add("Remove folder" to {open("removeFolder")})
            }
        }
        key(id){AppContextMenu(null,anchor,{open("")},actions,holding,header=prefs.getString("name_$id","Folder"),folder=true,note=if(locked)null else FOLDER_STYLE_NOTE)}
    }
    @Composable private fun DragGhost(dragKey:String,dragPoint:androidx.compose.ui.geometry.Offset,dragRoot:androidx.compose.ui.geometry.Offset,iconSize:Int,grab:androidx.compose.ui.geometry.Offset,size:androidx.compose.ui.geometry.Size){
        if(isBlock(dragKey)&&dragKey !in HomeCompanions.folderKeys){
            val density=LocalDensity.current
            Box(Modifier.offset{IntOffset((dragPoint.x-dragRoot.x-grab.x).toInt(),(dragPoint.y-dragRoot.y-grab.y).toInt())}
                .size(with(density){size.width.toDp()},with(density){size.height.toDp()}).padding(4.dp)
                .background(Color(0xCC1D3346),RoundedCornerShape(20.dp)).clearAndSetSemantics{},contentAlignment=Alignment.Center){
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    Glyph("widgets",Color.White,22.dp)
                    Text(HomeCompanions.titles[dragKey]?:widgetName(dragKey.substringAfterLast(':').toIntOrNull()?:-1),color=Color.White,style=MaterialTheme.typography.labelLarge,maxLines=1,overflow=TextOverflow.Ellipsis)
                }
            }
            return
        }
        val moving=app(dragKey)
        val ghost=remember(moving?.icon){runCatching{moving?.icon?.toBitmap(96,96)?.asImageBitmap()}.getOrNull()}
        val half=with(LocalDensity.current){(iconSize.dp/2).toPx()}
        if(ghost!=null)Image(ghost,null,Modifier.offset{IntOffset((dragPoint.x-dragRoot.x-half).toInt(),(dragPoint.y-dragRoot.y-half).toInt())}
            .size(iconSize.dp).graphicsLayer{alpha=.90f}.clearAndSetSemantics{})
        else if(dragKey.startsWith("folder:")||dragKey in HomeCompanions.folderKeys)Box(Modifier.offset{IntOffset((dragPoint.x-dragRoot.x-half).toInt(),(dragPoint.y-dragRoot.y-half).toInt())}
            .size(iconSize.dp).graphicsLayer{alpha=.90f}.clearAndSetSemantics{},contentAlignment=Alignment.Center){FolderPreview(if(dragKey in HomeCompanions.folderKeys)companionMembers(dragKey) else list("members_$dragKey"))}
    }
    @OptIn(ExperimentalFoundationApi::class)
    @Composable private fun Launcher() {
        val rev=revision
        val light=prefs.getBoolean("light_drawer",true)
        val reducedMotion=remember(rev){runCatching{Settings.Global.getFloat(contentResolver,Settings.Global.ANIMATOR_DURATION_SCALE,1f)==0f}.getOrDefault(false)}
        GoreeCloudExpressiveTheme(darkTheme=!light,accent=GoreeAccent.Lagoon,
            dynamicWallpaperColors=false,reduceMotion=reducedMotion) {
          val scheme=MaterialTheme.colorScheme
          CompositionLocalProvider(LocalContentColor provides scheme.onSurface) {
            val iconMotion=!reducedMotion&&prefs.getBoolean(HomeMotion.ICONS,true)
            val widgetMotion=!reducedMotion&&prefs.getBoolean(HomeMotion.WIDGETS,true)
            SideEffect{iconsMove=iconMotion}
            val evening=movement(homeEvenings,homeEvenings>0&&(iconMotion||widgetMotion),!homeDark,HomeMotion.LIGHTS_MS)
            val count=pages()
            val layoutLocked=layoutLocked()
            val defaultHomePage=HomeDefaults.defaultPage(prefs.all)
            val primaryHomePage=primaryHomePage()
            val pager=key(count){rememberPagerState(initialPage=LoopingHomePages.center(count,defaultHomePage)){LoopingHomePages.slots(count)}}
            fun logicalPage()=LoopingHomePages.logical(count,pager.currentPage)
            fun homeTarget(index:Int)=LoopingHomePages.nearest(count,pager.currentPage,index)
            LaunchedEffect(count,pager.isScrollInProgress,pager.currentPage){
                if(!pager.isScrollInProgress&&LoopingHomePages.needsRecenter(count,pager.currentPage))
                    pager.scrollToPage(LoopingHomePages.center(count,logicalPage()))
            }
            val needsRelated=twoHomes()||drawer||homeMode()!="manual"||(0 until count).any{index->list(Workspace.pageKey(index)).any(ProfileHomePins::valid)}
            LaunchedEffect(profileRevision,needsRelated){
                val generation=profileRevision
                if(workGone()){eraseWorkHome(true);return@LaunchedEffect}
                val available=workUser()?.let{user->runCatching{profileAvailable(getSystemService(android.content.pm.LauncherApps::class.java),user)}.getOrDefault(false)}?:true
                val snapshot=if(needsRelated)withContext(Dispatchers.IO){relatedApps()} else null
                if(generation==profileRevision){workAvailable=available;relatedCatalog=snapshot;relatedCatalogRevision=generation}
                // Android announces a removal before it finishes, so the profile can still resolve above.
                if(twoHomes()&&!available)repeat(WorkSpace.REMOVAL_CHECKS){
                    kotlinx.coroutines.delay(WorkSpace.REMOVAL_CHECK_MS)
                    if(workGone()){eraseWorkHome(true);return@LaunchedEffect}
                }
            }
            val related=currentRelated()
            val workApps=related?.entries.orEmpty().filter{ProfileHomePins.eligible(it.entry.profile,Build.VERSION.SDK_INT)}.associateBy{it.entry.key}
            fun pageName(index:Int)=pageTitle(index)
            // Pages an item may move to. Personal and Work never share items.
            val shareCount=if(twoHomes())1 else count
            var requestedPage by remember { mutableStateOf<Int?>(null) }
            // Retain the Apps Only page while settings or the editor replaces its composition.
            LaunchedEffect(count,requestedPage) {
                val target=requestedPage ?: return@LaunchedEffect
                if(target in 0 until count) {
                    pager.scrollToPage(homeTarget(target))
                    requestedPage=null
                }
            }
            val scope=rememberCoroutineScope()
            var editing by remember { mutableStateOf(false) }
            var overview by remember { mutableStateOf(false) }
            var settingsOpen by remember { mutableStateOf(false) }
            var settingsQuery by remember { mutableStateOf("") }
            var settingsCategory by remember { mutableStateOf<String?>(null) }
            var wallpapersOpen by remember { mutableStateOf(false) }
            LaunchedEffect(settingsOpen,wallpapersOpen){if(!settingsOpen&&!wallpapersOpen){settingsQuery="";settingsCategory=null;scopeWork=null}}
            var wallpaperChoice by remember { mutableIntStateOf(-1) }
            var overviewStart by remember { mutableIntStateOf(0) }
            var deleteTarget by remember { mutableIntStateOf(-1) }
            var onboarding by rememberSaveable { mutableStateOf(SetupOptions.shouldShow(prefs.all)) }
            var tipsOpen by rememberSaveable { mutableStateOf(false) }
            /** "reset" or "versions" while that page is open. */
            var versionPage by rememberSaveable { mutableStateOf("") }
            // What the person chose in setup is the starting point, with the Work home when setup made one.
            LaunchedEffect(onboarding,appsLoading,workSerial,revision){
                if(onboarding||appsLoading||!rawPrefs.getBoolean("setup_to_remember",false))return@LaunchedEffect
                delay(1_200);if(runCatching{saveVersion(SavedLayout.Why.SETUP)}.isSuccess)rawPrefs.edit{remove("setup_to_remember")}
            }
            LaunchedEffect(undoVersion){if(undoVersion!=null){
                val asked=if(Build.VERSION.SDK_INT>=29)getSystemService(android.view.accessibility.AccessibilityManager::class.java).getRecommendedTimeoutMillis(20_000,android.view.accessibility.AccessibilityManager.FLAG_CONTENT_CONTROLS) else 20_000
                delay(asked.toLong());undoVersion=null
            }}
            /** A tip asked for in Settings; it stands alone. */
            var askedTip by rememberSaveable { mutableStateOf<String?>(null) }
            var readyTip by remember { mutableStateOf<Tip?>(null) }
            var draftMode by remember { mutableStateOf(homeMode()) }
            val personalBadges=prefs.getBoolean("search_standard_badges",false)
            var dialog by remember { mutableStateOf("") }
            LaunchedEffect(dialog){if(dialog=="settings"){settingsOpen=true;dialog=""}}
            // Folder style pages return to where they were opened: settings, the style page or Home.
            var folderHome by remember { mutableStateOf("settings") }
            var folderDirect by remember { mutableStateOf(false) }
            var selected by remember { mutableStateOf("") }
            var selectedPage by remember { mutableIntStateOf(0) }
            var selectedSource by remember { mutableStateOf("drawer") }
            var dockPage by remember { mutableIntStateOf(0) }
            var dockDropCapacity by remember { mutableIntStateOf(DockLayout.DEFAULT_SLOTS) }
            var dragSource by remember { mutableStateOf<String?>(null) }
            var dragKey by remember { mutableStateOf("") }
            var dragPoint by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
            var dragRoot by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
            var dragGrab by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
            var dragSize by remember { mutableStateOf(androidx.compose.ui.geometry.Size.Zero) }
            // The visible page area plus each page's measured row height and scroll turn a finger position into a cell.
            var pageArea by remember { mutableStateOf<Rect?>(null) }
            val pageRows=remember{mutableStateMapOf<Int,HomeLayout.Rows>()}
            val pageScroll=remember{mutableMapOf<Int,()->Int>()}
            val homeGrids=remember(rev,apps,appsLoading,appsLoadFailed,count,related,profileRevision,hasPersonalCatalog,relatedCatalogRevision){(0 until count).map(::homeGrid)}
            val rtlHome=androidx.compose.ui.platform.LocalLayoutDirection.current==androidx.compose.ui.unit.LayoutDirection.Rtl
            // The columns sit in the middle of the page; both margins belong to the nearest column.
            fun gridArea(area:Rect,columns:Int):Rect{
                val density=resources.displayMetrics.density
                val width=HomeLayout.columnWidth(area.width/density,columns,homeIconSize(),homeGap())*density*columns
                return Rect(area.center.x-width/2,area.top,area.center.x+width/2,area.bottom)
            }
            fun gridPoint(point:androidx.compose.ui.geometry.Offset):Pair<Float,Float>?{
                val page=pageArea?:return null;val p=logicalPage();val rows=pageRows[p]?:return null
                val grid=homeGrids.getOrNull(p)?:return null
                val area=gridArea(page,grid.columns)
                if(area.width<=0f||rows.height<=0f)return null
                val x=if(rtlHome)area.right-point.x else point.x-area.left
                return rows.at(point.y-area.top+(pageScroll[p]?.invoke()?:0)) to x/(area.width/grid.columns)
            }
            fun cellBounds(p:Int,span:HomeGrid.Span):Rect?{
                val page=pageArea?:return null;val rows=pageRows[p]?:return null
                val grid=homeGrids.getOrNull(p)?:return null
                val area=gridArea(page,grid.columns)
                val w=area.width/grid.columns
                val left=if(rtlHome)area.right-(span.col+span.w)*w else area.left+span.col*w
                val top=area.top+rows.top(span.row)-(pageScroll[p]?.invoke()?:0)
                return Rect(left,top,left+span.w*w,top+rows.height(span.row,span.h))
            }
            val dropBounds=remember{mutableStateMapOf<String,Rect>()}
            val folderGate=remember{FolderDropGate()}
            val folderDrops= prefs.getBoolean("folder_drop_enabled",false)
            var folderReady by remember{mutableStateOf<FolderDropGate.Target?>(null)}
            fun folderTarget(point:androidx.compose.ui.geometry.Offset):FolderDropGate.Target?{
                if(drawer||dragSource==null||app(dragKey)==null||pager.isScrollInProgress)return null
                val memberSource=dragSource?.takeIf{it.startsWith("member:")}?.removePrefix("member:")
                val pageIndex=logicalPage()
                val cells=pageCells(pageIndex)
                for(i in cells.indices){
                    val k=cells[i]?:continue
                    if(k==dragKey||(!k.startsWith("folder:")&&(!folderDrops||app(k)==null)))continue
                    if(memberSource!=null&&(!k.startsWith("folder:")||k==memberSource))continue
                    val r=homeGrids.getOrNull(pageIndex)?.let{g->cellBounds(pageIndex,HomeGrid.Span(g.row(i),i%g.columns))}?:continue
                    if(kotlin.math.abs(point.x-r.center.x)>r.width*.25f||kotlin.math.abs(point.y-r.center.y)>r.height*.25f)continue
                    return FolderDropGate.Target(pageIndex,i,k,if(k.startsWith("folder:"))FolderDropGate.Kind.FOLDER else FolderDropGate.Kind.APP)
                }
                return null
            }
            fun commitFolderDrop(proposal:FolderDropGate.Proposal,source:String):Boolean{
                if(!allowLayoutEdit())return false
                val key=proposal.source;val t=proposal.target
                if(source.startsWith("member:"))return transferFolderMember(key,source.removePrefix("member:"),t)
                if(app(key)==null||t.page !in 0 until pages()||(!folderDrops&&t.kind==FolderDropGate.Kind.APP))return false
                val cells=pageCells(t.page)
                if(cells.getOrNull(t.slot)!=t.key||t.key==key)return false
                val from=source.removePrefix("page:").toIntOrNull()
                if(!allowAutomaticPageEdit(from,t.page){commitFolderDrop(proposal,source)})return false
                if(source!="drawer"&&source!="dock"&&from==null)return false
                if(from!=null&&(from !in 0 until pages()||key !in pageCells(from)))return false
                if(source=="dock"&&key !in list(dockKey()))return false
                if(crossesHome(key,from?:if(source=="dock")activePage() else null,t.page))return false
                val existing=t.kind==FolderDropGate.Kind.FOLDER
                if(!existing&&app(t.key)==null)return false
                val members=if(existing)list("members_${t.key}") else listOf(t.key)
                if(key in members||members.size>=40){toast("Folder already contains this app or is full");return false}
                val id=if(existing)t.key else "folder:"+UUID.randomUUID()
                val next=WorkspaceSlots.remove(cells,key).toMutableList()
                next[t.slot]=id
                val editor=prefs.edit().putString("members_$id",(members+key).joinToString("\n"))
                if(!existing)editor.putString("name_$id","Folder")
                finishManualEdit(editor,t.page,next.filterNotNull(),next)
                if(source=="dock")editor.putString(dockKey(),(list(dockKey())-key).joinToString("\n"))
                if(from!=null&&from!=t.page){
                    val remaining=WorkspaceSlots.remove(pageCells(from),key)
                    finishManualEdit(editor,from,remaining.filterNotNull(),remaining)
                }
                if(!editor.commit()){toast("Could not save folder");return false}
                revision++;toast(if(existing)"Added to folder" else "Folder created");return true
            }
            fun startIconDrag(key:String,source:String,point:androidx.compose.ui.geometry.Offset,bounds:Rect){
                dragGrab=point-bounds.topLeft;dragSize=bounds.size
                dragKey=key;dragSource=source;dragPoint=point;folderGate.begin(key);folderReady=null
            }
            fun cancelIconDrag(){folderGate.cancel();folderReady=null;dragSource=null;dragKey=""}
            fun dropAt(point:androidx.compose.ui.geometry.Offset):String? {
                if(drawer)return null
                val dock=if(!prefs.getBoolean("show_dock",true))emptyList() else dropBounds.entries.filter{entry->
                    entry.value.contains(point)&&((entry.key.startsWith("slot:dock:$dockPage:")&&(entry.key.substringAfterLast(':').toIntOrNull()?:-1) in dockPage*dockDropCapacity until minOf(dockShown().size,(dockPage+1)*dockDropCapacity))||entry.key=="area:dock")
                }
                (dock.firstOrNull{it.key.startsWith("slot:")}?:dock.firstOrNull())?.let{return it.key}
                val p=logicalPage()
                if(pageArea?.contains(point)!=true)return null
                val (row,column)=gridPoint(point)?:return null
                val grid=homeGrids.getOrNull(p)?:return null
                return "slot:page:$p:"+grid.index(kotlin.math.floor(row).toInt(),kotlin.math.floor(column).toInt().coerceIn(0,grid.columns-1))
            }
            /** Cell nearest to the held item's leading top corner. */
            fun blockCorner():Pair<Int,Int>?=gridPoint(dragPoint-dragGrab+(if(rtlHome)androidx.compose.ui.geometry.Offset(dragSize.width,0f) else androidx.compose.ui.geometry.Offset.Zero))
                ?.let{(row,column)->kotlin.math.round(row).toInt() to kotlin.math.round(column).toInt()}
            /** Exactly where the held item will land, in display rows. The same answer is used for the highlight and the release. */
            fun landing():HomeGrid.Span?{
                val source=dragSource?:return null
                val p=logicalPage();val grid=homeGrids.getOrNull(p)?:return null
                val from=source.removePrefix("page:").toIntOrNull()
                if(isBlock(dragKey)){
                    if(pageArea?.contains(dragPoint)!=true)return null
                    val key=dragKey.substringBeforeLast(':').takeIf{dragKey.startsWith("widget:")}?:dragKey
                    val size=from?.let{homeGrids.getOrNull(it)}?.blocks?.get(key)?:return null
                    val (row,column)=blockCorner()?:return null
                    return HomeGrid.landBlock(grid,key.takeIf{from==p},size.w,size.h,row,column)?.let{it.copy(row=it.row+grid.lead)}
                }
                val target=dropAt(dragPoint)?.takeIf{it.startsWith("slot:page:")}?.substringAfterLast(':')?.toIntOrNull()?:return null
                return HomeGrid.landApp(grid,dragKey,target,from==p,unseenTiles(p))?.let{HomeGrid.Span(grid.row(it),it%grid.columns)}
            }
            fun finishIconDrag(){
                val source=dragSource?:return
                if(isBlock(dragKey)){
                    val from=source.removePrefix("page:").toIntOrNull();val p=logicalPage()
                    val span=landing()
                    if(from==null||pageArea?.contains(dragPoint)!=true)toast("Drop on a Home page")
                    else if(span==null)toast("Not enough space on this page")
                    else {
                        // Ask for where the finger is, so a refusal can be explained.
                        val wanted=blockCorner()?:(span.row to span.col)
                        placeBlock(dragKey.substringBeforeLast(':').takeIf{dragKey.startsWith("widget:")}?:dragKey,from,p,wanted.first,wanted.second)
                    }
                    cancelIconDrag();return
                }
                val hit=folderTarget(dragPoint)
                val proposal=folderGate.release(hit,hit!=null,android.os.SystemClock.uptimeMillis())
                if(proposal!=null){if(!commitFolderDrop(proposal,source)&&rankingExit==null)toast("Folder drop not accepted");cancelIconDrag();return}
                val target=dropAt(dragPoint)
                if(target!=null){
                    val parts=target.split(':')
                    val destination=if(parts[1]=="dock")"dock" else "page:"+parts[2]
                    val index=if(parts[0]=="slot")parts.last().toIntOrNull()?:Int.MAX_VALUE else minOf(dockShown().size,(dockPage+1)*dockDropCapacity)
                    val folderCell=source.startsWith("member:")&&destination.startsWith("page:")&&index!=Int.MAX_VALUE&&
                        pageCells(logicalPage()).getOrNull(index)?.startsWith("folder:")==true
                    // The dock explains its own refusal.
                    if(folderCell||(!placeShortcut(dragKey,source,destination,index)&&destination!="dock"&&rankingExit==null))toast("Could not place item here")
                }else toast("Drop on a home position or dock")
                cancelIconDrag()
            }

            var companionTarget by remember { mutableStateOf(HomeCompanions.GC) }
            LaunchedEffect(apps,relatedCatalog,workSerial,revision){checkOwnFolders()}
            var widgetTarget by remember { mutableStateOf<WidgetTarget?>(null) }
            var widgetReturn by remember { mutableStateOf("") }
            fun widgetOptions(page:Int,slot:Int,id:Int){
                if(!allowLayoutEdit())return
                if(widgetId(page,slot)!=id||id<0)return
                widgetTarget=WidgetTarget(page,slot,id);widgetReturn="widgetOptions";dialog="widgetOptions"
            }
            var resizing by remember{mutableStateOf<WidgetTarget?>(null)}
            var searchOverlay by remember { mutableStateOf<String?>(null) }
            val searchMode=SearchPresentation.mode(prefs.getString("search_mode",null))
            var query by remember { mutableStateOf("") }
            var drawerCategory by remember { mutableStateOf<String?>(null) }
            var drawerProfile by remember { mutableStateOf<String?>(null) }
            var favoritesOnly by remember { mutableStateOf(false) }
            val favorites=list("favorites")
            var selectedPack by remember { mutableStateOf("") }
            var pickerQuery by remember { mutableStateOf("") }
            var menuAnchor by remember { mutableStateOf<Rect?>(null) }
            val page=logicalPage()
            if(activeWork!=isWorkPage(page))activeWork=isWorkPage(page)
            val rows=prefs.getInt("rows",HomeDefaults.ROWS).coerceIn(HomeDefaults.rowRange)
            val columns=prefs.getInt("columns",HomeDefaults.COLUMNS).coerceIn(HomeDefaults.columnRange)
            val drawerRows=prefs.getInt("drawer_rows",HomeDefaults.ROWS).coerceIn(HomeDefaults.rowRange)
            val drawerColumns=prefs.getInt("drawer_columns",HomeDefaults.COLUMNS).coerceIn(HomeDefaults.columnRange)
            // Materialize current preference-derived cells outside the lazy pager.
            val workspaceCells=remember(rev,apps,appsLoading,appsLoadFailed,count,columns,rows,related,profileRevision,hasPersonalCatalog,relatedCatalogRevision,editing){
                // An added shortcut keeps its place while its name and picture are read.
                val available=apps.map{it.key}.toSet()+PinnedShortcuts.records(rawPrefs.all).map{it.key}
                (0 until count).map{RemovedApps.visibleCells(pageCells(it),!editing&&hasPersonalCatalog&&!AppRefreshPolicy.pendingCatalog(appsLoading,appsLoadFailed),available)}
            }
            val drawerSort=DrawerOrganization.effectiveSort(prefs.getString("drawer_sort","ascending"))
            fun finishEditing(){editing=false}
            fun openEditor(){if(allowLayoutEdit()){overviewStart=page;overview=true;editing=false}}
            LaunchedEffect(activeWork){drawerCategory=null;favoritesOnly=false;drawerProfile=null}
            fun closeDrawer(){drawer=false;query="";drawerCategory=null;drawerProfile=null;favoritesOnly=false}
            val iconSize=prefs.getInt("icon_size",48).coerceIn(40,56)
            val dockIconOverride=prefs.getInt("dock_icon_size",0)
            val dockPreferredIconSize=DockLayout.preferredIcon(dockIconOverride,iconSize)
            val dockLabels=prefs.getBoolean("dock_labels",false)
            val dockTileHeight=DockLayout.tileHeight(dockLabels).dp
            val labels=prefs.getBoolean("labels",true)
            val showDock=prefs.getBoolean("show_dock",true)
            val dockSlots=DockLayout.slots(prefs.getInt("dock_slots",DockLayout.DEFAULT_SLOTS))
            val dockStyle=DockLayout.style(prefs.getString("dock_style",null))
            val shape=IconMask.of(prefs.getString(IconMask.KEY,null))
            SideEffect{IconMask.shape=shape}
            val packName=prefs.getString("icon_pack","").orEmpty()
            var dragHint by remember { mutableStateOf("") }
            val layoutDirection=androidx.compose.ui.platform.LocalLayoutDirection.current
            val rtl=layoutDirection==androidx.compose.ui.unit.LayoutDirection.Rtl
            val focusRequester=remember { FocusRequester() }
            val keyboard=LocalSoftwareKeyboardController.current
            fun gesture(action:String) {
                when(action) {
                    "drawer" -> drawer=true
                    "edit" -> openEditor()
                    "settings" -> dialog="settings"
                    "device_settings" -> runCatching{startActivity(Intent(Settings.ACTION_SETTINGS))}.onFailure{toast("Android settings unavailable")}
                    "wallpapers" -> {wallpaperChoice=-1;wallpapersOpen=true}
                    "notification_access" -> openNotificationAccess()
                }
            }
            val up=prefs.getString("swipe_up","drawer").takeIf{it in SetupOptions.gesturesFor("swipe_up")}?: "drawer"
            val down=prefs.getString("swipe_down",SearchPresentation.DEFAULT_SWIPE_DOWN).takeIf{it in SetupOptions.gestures}?:SearchPresentation.DEFAULT_SWIPE_DOWN
            val double=prefs.getString("double_tap","none").takeIf{it in SetupOptions.gesturesFor("double_tap")}?: "none"
            val hidden=list("hidden")
            LaunchedEffect(homeRequest) { if(homeRequest>0) { leavePhoto();requestedPage=null;searchOverlay=null;closeDrawer();keyboard?.hide();editing=false;overview=false;settingsOpen=false;wallpapersOpen=false;tipsOpen=false;versionPage="";askedTip=null; dialog=""; pager.scrollToPage(homeTarget(defaultHomePage)) }
                val asked=widgetRequest;widgetRequest=null
                if(asked!=null&&!onboarding)when(asked.first){
                    LauncherWidgets.FAVORITES->{favoritesOnly=true;drawer=true}
                    LauncherWidgets.CHOOSE->dialog="favorites"
                    LauncherWidgets.WEATHER->dialog="glanceWeather"
                    LauncherWidgets.PIN->launchApp(asked.second)
                }
            }
            BackHandler(!onboarding&&!tipsOpen&&versionPage.isEmpty()&&(dragSource!=null || drawer || editing || overview || settingsOpen || wallpapersOpen || page!=defaultHomePage)) {
                when { dragSource!=null -> cancelCapturedDrag(); wallpapersOpen -> if(wallpaperChoice>=0)wallpaperChoice=-1 else wallpapersOpen=false; settingsOpen -> settingsOpen=false; drawer -> closeDrawer(); overview -> overview=false; editing -> {finishEditing();dragHint=""}; else -> scope.launch { pager.animateScrollToPage(homeTarget(defaultHomePage)) } }
            }
            val placing=photoPlacing
            LaunchedEffect(placing){if(placing!=null){settingsOpen=false;wallpapersOpen=false;overview=false;editing=false;dialog="";searchOverlay=null;closeDrawer();pager.scrollToPage(homeTarget(if(twoHomes()&&placing.work)WorkSpace.PAGE else if(twoHomes())WorkSpace.PERSONAL_PAGE else defaultHomePage))}}
            BackHandler(placing!=null){leavePhoto();wallpapersOpen=true}
            val drawerTransition=updateTransition(drawer,label="Drawer transition")
            val drawerProgress by drawerTransition.animateFloat(transitionSpec={
                tween(LauncherPresentation.drawerDuration(targetState,reducedMotion),easing=FastOutSlowInEasing)
            },label="Drawer backdrop"){if(it)1f else 0f}
            val settled=drawerTransition.currentState==drawerTransition.targetState&&!drawerTransition.isRunning
            var pullPreview by remember { mutableFloatStateOf(0f) }
            val currentGesture by rememberUpdatedState<(String,Boolean)->Unit>({action,downward->
                if(downward&&action=="search"){
                    closeDrawer();searchOverlay=searchMode
                }else gesture(action)
            })
            val swipeModifier=if(!drawer&&!editing&&!overview&&!settingsOpen&&!wallpapersOpen&&!onboarding&&!tipsOpen&&versionPage.isEmpty()&&dialog.isBlank()&&settled&&searchOverlay==null)Modifier.pointerInput(up,down,reducedMotion){
                awaitEachGesture {
                    val start=awaitFirstDown(requireUnconsumed=false,pass=PointerEventPass.Initial)
                    val gate=GestureGate(viewConfiguration.touchSlop,70.dp.toPx())
                    var released=false
                    try{
                        do {
                            val event=awaitPointerEvent(PointerEventPass.Initial)
                            val change=event.changes.firstOrNull{it.id==start.id}
                            if(change==null){gate.cancel();break}
                            val dy=change.position.y-start.position.y
                            if(dragSource!=null)gate.cancel()
                            val vertical=gate.update(change.position.x-start.position.x,dy,
                                event.changes.any{it.id!=start.id&&it.pressed},change.isConsumed)
                            if(vertical)change.consume()
                            pullPreview=if(vertical&&down=="search"&&!reducedMotion)
                                SearchPresentation.pullProgress(dy,70.dp.toPx()) else 0f
                            released=!change.pressed
                        }while(!released)
                        if(released&&dragSource==null)when(gate.release()){
                            -1->currentGesture(up,false)
                            1->currentGesture(down,true)
                        }
                    }finally{pullPreview=0f}
                }
            }else Modifier
            val opaqueOverlay=settingsOpen||wallpapersOpen||onboarding||tipsOpen||versionPage.isNotEmpty()
            // A tip waits until Home is at rest and nothing else asks for attention.
            val tipPlace=TipGuide.Place(up,down,dragTargets.values.any{it.source=="page:$page"&&app(it.key)!=null},layoutLocked,twoHomes(),isWorkPage(page))
            val tipRest=!opaqueOverlay&&!drawer&&!overview&&!editing&&dialog.isBlank()&&searchOverlay==null&&placing==null&&dragSource==null&&pinRequest==null&&workPrompt.isBlank()&&rankingExit==null&&importCandidate==null&&
                hasPersonalCatalog&&!appsLoading&&settled&&!pager.isScrollInProgress
            val nextTip=if(!tipRest)null else askedTip?.let{id->Tip.entries.firstOrNull{it.id==id}}?.takeIf{TipGuide.possible(it,tipPlace)}
                ?:TipGuide.next(rawPrefs.getString(TipGuide.WAITING,null),rawPrefs.getBoolean(TipGuide.ENABLED,true),tipPlace)
            LaunchedEffect(nextTip){readyTip=null;if(nextTip!=null){delay(if(askedTip!=null)250 else 700);readyTip=nextTip}}
            val tip=readyTip.takeIf{it==nextTip}
            val tipIcons=remember(tip,page,rev){if(tip!=Tip.ICON&&tip!=Tip.FOLDER)emptyList() else dragTargets.values.filter{it.source=="page:$page"&&app(it.key)!=null}
                .let{all->val lowest=all.maxOfOrNull{it.bounds.center.y}?:0f;val row=all.filter{kotlin.math.abs(it.bounds.center.y-(all.map{t->t.bounds.center.y}.filter{y->y<lowest-8f}.maxOrNull()?:lowest))<8f};row.sortedBy{it.bounds.center.x}}}
            fun endTip(all:Boolean){
                if(askedTip!=null)askedTip=null
                else rawPrefs.edit{if(all)putString(TipGuide.WAITING,TipGuide.encode(TipGuide.decode(rawPrefs.getString(TipGuide.WAITING,null)).filter{it==Tip.WORK&&tip!=Tip.WORK})) else tip?.let{putString(TipGuide.WAITING,TipGuide.without(rawPrefs.getString(TipGuide.WAITING,null),it))}}
                readyTip=null;revision++
            }
            val resizeHere=resizing?.takeIf{it.page==page&&dialog.isBlank()&&!drawer&&!overview&&!editing&&!opaqueOverlay&&searchOverlay==null&&!layoutLocked&&validWidget(it)}
            LaunchedEffect(resizing,resizeHere==null){if(resizing!=null&&resizeHere==null)resizing=null}
            BackHandler(resizeHere!=null){resizing=null}
            BackHandler(tip!=null){endTip(true)}
            val weatherEnabled=GlanceWeather.enabled(prefs.all)
            val weatherGranted=WeatherLocation.granted(this@HomeActivity)
            val weatherAuthorized=GlanceWeather.authorized(prefs.all,weatherGranted)
            val weatherFahrenheit=GlanceWeather.fahrenheit(prefs.all)
            val weatherVisible=page==HomeCompanions.page(prefs.all,HomeCompanions.GLANCE)&&
                HomeCompanions.enabled(prefs.all,HomeCompanions.GLANCE)&&!opaqueOverlay&&!drawer&&!overview&&!editing&&dialog.isBlank()&&searchOverlay==null
            val weather by automaticWeather(weatherVisible,weatherAuthorized,weatherFahrenheit)

            SideEffect{
                dragHooks=DragHooks(
                    accepts={source->tip==null&&resizeHere==null&&settled&&!opaqueOverlay&&!overview&&searchOverlay==null&&pinRequest==null&&dragSource==null&&
                        if(dialog=="folder")!layoutLocked&&!drawer&&selectedPage==logicalPage()&&source=="member:$selected"
                        else (dialog.isBlank()||((dialog=="app"||dialog=="folderMenu"||dialog=="companionOptions")&&iconHoldActive))&&
                            (if(drawer)source=="drawer" else source=="dock"||source=="page:${logicalPage()}")},
                    start={key,source,point,bounds->dialog="";startIconDrag(key,source,point,bounds);if(drawer){keyboard?.hide();closeDrawer()}},
                    move={dragPoint=it;val hit=folderTarget(it);if(!folderGate.observe(hit,hit!=null,android.os.SystemClock.uptimeMillis()))folderReady=null},end={finishIconDrag()},cancel={if(iconHoldActive&&(dialog=="app"||dialog=="folderMenu"||dialog=="companionOptions"))dialog="";cancelIconDrag()},
                    acceptsSwipe={source->tip==null&&settled&&!drawer&&!editing&&resizeHere==null&&!opaqueOverlay&&!overview&&dialog.isBlank()&&searchOverlay==null&&pinRequest==null&&dragSource==null&&(source=="dock"||source=="page:${logicalPage()}")})
            }
            DisposableEffect(Unit){onDispose{dragHooks=null;dragTargets.clear();folderGate.cancel()}}
            val hoveredFolder=if(dragSource!=null)folderTarget(dragPoint)else null
            LaunchedEffect(dragSource,hoveredFolder){
                folderReady=null
                val now=android.os.SystemClock.uptimeMillis()
                folderGate.observe(hoveredFolder,hoveredFolder!=null,now)
                if(hoveredFolder!=null){
                    delay(550)
                    if(folderGate.observe(hoveredFolder,true,android.os.SystemClock.uptimeMillis()))folderReady=hoveredFolder
                }
            }
            val rootWidth=with(LocalDensity.current){androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp.toPx()}
            val edgeMargin=with(LocalDensity.current){30.dp.toPx()}
            // The dock turns its own pages; holding an icon there must not turn Home behind it.
            val overDock=dragSource!=null&&!drawer&&prefs.getBoolean("show_dock",true)&&
                dropBounds["surface:dock"]?.let{dragPoint.y>=it.top&&dragPoint.y<=it.bottom}==true
            val dragEdge=if(!twoHomes()&&dragSource!=null&&!drawer&&!overDock&&rootWidth>edgeMargin*2)
                Workspace.edgePage(logicalPage(),count,if(rtl)rootWidth-dragPoint.x else dragPoint.x,rootWidth,edgeMargin) else null
            LaunchedEffect(dragSource,dragEdge){
                if(dragSource!=null&&dragEdge!=null){
                    delay(650)
                    if(dragSource!=null)pager.scrollToPage(homeTarget(dragEdge))
                }
            }
            /** Every setting with its scope. Universal Search finds the same list. */
            fun settingGroups():List<SettingGroup>{
                fun item(title:String,detail:String,checked:Boolean?=null,action:()->Unit)=SettingEntry(title,detail,checked,action)
                val two=twoHomes()
                fun shown(title:String,key:String,detail:String)=HomeCompanions.enabled(prefs.all,key).let{on->item(title,if(on)detail else "Hidden",on){setHomeCompanion(key,!on)}}
                fun defaultItems()=item("Default Home items","GoreeCloud folder and GoreeCloud Glance"){dialog="homeCompanions"}
                fun weatherItem()=item("Glance weather",if(weatherEnabled)if(weatherAuthorized)"Automatic · Open-Meteo" else "Allow approximate location" else "Off"){dialog="glanceWeather"}
                fun modeName(page:Int)=when(homeMode(page)){"frequent"->"Most used";"recent"->"Most recent";else->"Manual"}
                /** [work] is null while there is one home; otherwise the choice belongs to that home only. */
                fun ranking(work:Boolean?)=item("Home app selection",modeName(if(work==true)WorkSpace.PAGE else if(work==false)WorkSpace.PERSONAL_PAGE else activePage())){if(allowLayoutEdit()){scopeWork=work;draftMode=homeMode(activePage());dialog="homeMode"}}
                fun dockItem(work:Boolean?)=item("Manage dock apps","${list(dockKey(if(work==true)WorkSpace.PAGE else WorkSpace.PERSONAL_PAGE)).size} pinned"){if(allowLayoutEdit()){scopeWork=work;dialog="manageDock"}}
                fun wallpaperItem(work:Boolean?)=item("Wallpapers",if(work==null)"Originals and your own photo" else when(val choice=HomeWallpaper.choice(rawPrefs.all,work)){HomeWallpaper.PHOTO->"Your photo";HomeWallpaper.ANDROID->"Android wallpaper";else->choice}){scopeWork=work;wallpapersOpen=true;wallpaperChoice=-1}
                fun styleItem(title:String,card:String)=item(title,HomeSurface.choices(card).getValue(HomeSurface.of(prefs.all,card))){companionTarget=card;dialog="cardStyle"}
                fun personalGroup()=SettingGroup("Personal home",listOf(wallpaperItem(false),ranking(false),
                    item("Recommended layout","${HomeDefaults.homeCount(columns)} apps above the dock"){if(allowLayoutEdit()){scopeWork=false;dialog="recommended"}},
                    dockItem(false),shown("GoreeCloud Glance",HomeCompanions.GLANCE,"Time, weather and what comes next"),styleItem("Glance style",HomeCompanions.GLANCE),weatherItem(),
                    shown("GoreeCloud folder",HomeCompanions.GC,ownFolderDetail(HomeCompanions.GC,"Personal")),shown("Productivity folder",HomeCompanions.PRODUCTIVITY,"On your Personal home"),
                    item("Favorites","${favorites.size} saved apps"){dialog="favorites"}),SettingScope.PERSONAL)
                fun workGroup()=SettingGroup("Work home",listOfNotNull(
                    item("Work home",if(workAvailable)"On · pause or remove it" else "Paused · turn on or remove it"){workPrompt="manage"},wallpaperItem(true),ranking(true),dockItem(true),
                    shown("Workday",WorkSpace.BRIEF,"Your next meeting and the day"),shown("Waiting",WorkSpace.WAITING,"Notifications in your Work apps"),shown("Work switch",WorkSpace.SWITCH,"Pause Work with one tap"),
                    styleItem("Work widget style",WorkSpace.BRIEF),
                    if(WorkMeeting.supported())item("Next Work meeting",if(prefs.getBoolean(WorkMeeting.ENABLED,false)&&WorkMeeting.granted(this@HomeActivity))"On" else "Off"){dialog="workMeeting"} else null,
                    shown("GoreeCloud folder",WorkSpace.FOLDER,ownFolderDetail(WorkSpace.FOLDER,"Work"))),SettingScope.WORK)
                return listOfNotNull(
                    SettingGroup("Getting started",listOf(
                        item("Setup Wizard","Go through the setup again"){if(allowLayoutEdit())onboarding=true},
                        item("Tips","See them again on the real screen"){tipsOpen=true})),
                    SettingGroup("Home screen",listOfNotNull(
                        if(twoHomes())null
                        else item("Home pages","$count pages · default: ${pageName(defaultHomePage)}"){if(allowLayoutEdit())dialog="pageSettings"},
                        item("Lock home & dock editing",if(layoutLocked)"Locked" else "Unlocked"){dialog="layoutLock"},
                        item("Home grid","$rows rows × $columns columns"){if(allowLayoutEdit())dialog="rows"},
                        item("Home grid columns","$columns across"){if(allowLayoutEdit())dialog="columns"},
                        item("Home spacing","Up and down ${gapName(homeRowGap())} · side to side ${gapName(homeGap())}"){if(allowLayoutEdit())dialog="homeSpacing"},
                        item("Reset home grid","6 rows × 5 columns"){if(allowLayoutEdit())changeHomeGrid(6,5)},
                        if(two)null else defaultItems(),if(two)null else weatherItem(),if(two)null else ranking(null),
                        if(two)null else item("Recommended layout","${HomeDefaults.homeCount(columns)} apps above the dock"){if(allowLayoutEdit())dialog="recommended"},
                        if(two)null else item("Work profile","Set up a separate Work home when Android has a Work profile"){workPrompt=if(workCandidate()!=null)"setup" else "single"})),
                    if(two)personalGroup() else null,
                    if(two)workGroup() else null,
                    SettingGroup("Dock",listOfNotNull(
                        item("Dock",if(showDock)"Visible" else "Hidden",showDock){if(allowLayoutEdit()){prefs.edit{putBoolean("show_dock",!showDock)};revision++}},
                        item("Dock apps per page","$dockSlots apps"){if(allowLayoutEdit())dialog="dockSlots"},
                        if(two)null else dockItem(null),
                        item("Dock appearance",DockLayout.styles.getValue(dockStyle)){dialog="dockStyle"},
                        item("Dock icon size",if(dockIconOverride in DockLayout.iconSizes)"$dockPreferredIconSize dp · fits available width" else "Follow home · $dockPreferredIconSize dp"){if(allowLayoutEdit())dialog="dockIconSize"},
                        item("Dock icon labels",if(dockLabels)"Shown" else "Hidden",dockLabels){if(allowLayoutEdit()){prefs.edit{putBoolean("dock_labels",!dockLabels)};revision++}},
                        item("Dock pages",prefs.getInt("dock_pages",1).let{pages->val extra=dockShown().size-dockRoom();if(DockLayout.paged(pages))"On · $pages pages, adds more when needed" else if(extra>0)"Off · $extra saved ${if(extra==1)"app" else "apps"} not shown" else "Off · one page"}){if(allowLayoutEdit())dialog="dockPages"})),
                    SettingGroup("App drawer",listOfNotNull(
                        item("Drawer background",DrawerSurface.styles.getValue(DrawerSurface.style(prefs.getString(DrawerSurface.KEY,null)))){dialog="drawerSurface"},
                        item("Drawer rows","$drawerRows visible rows"){dialog="drawer_rows"},
                        item("Drawer columns","$drawerColumns across"){dialog="drawer_columns"},
                        item("Sort apps",DrawerOrganization.sortLabels.getValue(drawerSort)){dialog="sort"},
                        item("Manage hidden apps","${hidden.size} hidden shortcuts"){dialog="hidden"},
                        if(two)null else item("Favorites","${favorites.size} saved apps"){dialog="favorites"})),
                    SettingGroup("Folders",listOf(
                        item("Folder appearance","Shape, labels and color"){folderHome="settings";folderDirect=false;dialog="folderAppearance"},
                        item("Folder window","Grid, scrolling and sorting"){folderHome="settings";folderDirect=false;dialog="folderWindow"},
                        item("Folder search","Find apps inside a folder",FolderPreferences.from(prefs.all).search){prefs.edit{putBoolean("folder_search",!FolderPreferences.from(prefs.all).search)};revision++})),
                    SettingGroup("Universal Search",listOf(
                        item("Search presentation",SearchPresentation.modes.getValue(searchMode)){dialog="searchMode"},
                        item("Home swipe-down","Universal Search opens only with this home gesture"){dialog="swipe_down"},
                        item("Search suggestions",if(searchHistoryEnabled())"Frequent and Recent enabled · on-device" else "Frequent and Recent history off",searchHistoryEnabled()){setSearchHistory(!searchHistoryEnabled())},
                        item("Search privacy","Your searches are not saved"){dialog="searchPrivacy"})+localSearchSettings{dialog=it}),
                    SettingGroup("Appearance",listOfNotNull(
                        if(two)null else wallpaperItem(null),
                        item("Choose own wallpaper","Change the Android wallpaper"){runCatching{startActivity(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER),"Wallpaper"))}.onFailure{toast("Wallpaper picker unavailable")}},
                        item("Icon size","$iconSize dp"){dialog="size"},
                        item("Icon labels",if(labels)"Shown" else "Hidden",labels){prefs.edit{putBoolean("labels",!labels)};revision++},
                        item("Personal app badges",if(personalBadges)"Shown" else "Off · work badges always shown",personalBadges){prefs.edit{putBoolean("search_standard_badges",!personalBadges)};revision++},
                        item("Icon masking",IconMask.detail(shape)){dialog="shape"},
                        item("Icon animations","Home lights up, and icons move like tiles on water",prefs.getBoolean(HomeMotion.ICONS,true)){prefs.edit{putBoolean(HomeMotion.ICONS,!prefs.getBoolean(HomeMotion.ICONS,true))};revision++},
                        item("Widget animations","Widgets wake up and open like a door",prefs.getBoolean(HomeMotion.WIDGETS,true)){prefs.edit{putBoolean(HomeMotion.WIDGETS,!prefs.getBoolean(HomeMotion.WIDGETS,true))};revision++},
                        item("Icon pack",packName.ifBlank{"System icons"}){dialog="packs"},
                        item("Launcher theme",if(light)"Light" else "Dark"){prefs.edit{putBoolean("light_drawer",!light)};revision++})),
                    SettingGroup("Gestures & interaction",listOf(item("Home gestures","Swipe up, swipe down and double tap"){dialog="gestures"},item("Set as default launcher",if(isDefaultHome())"Current default" else "Not the default yet"){defaultHome()},item("Request Android Home role","Another way to become the default"){requestHomeRole()},item("Create folders by dragging (preview)",if(folderDrops)"On · hold over icon to group" else "Off · existing folders accept apps",folderDrops){prefs.edit{putBoolean("folder_drop_enabled",!folderDrops)};revision++})),
                    SettingGroup("Notification badges",listOf(
                        item("Show notification badges",badgeDetail()){dialog="notificationBadges"},
                        item("Android notification access",if(NotificationBadges.granted(this@HomeActivity))"Allowed" else "Not allowed yet"){if(NotificationBadges.granted(this@HomeActivity))openNotificationAccess() else dialog="notificationAccessHelp"})),
                    SettingGroup("Privacy & recovery",(if(rawPrefs.getBoolean(Rescue.NO_WIDGETS,false))listOf(item("Turn widgets on again","Off since Rescue Mode"){setWidgetsOff(false)}) else emptyList())+listOf(item("Report a security problem","GoreeCloud Support · private"){dialog="security"},item("Reset to my setup","Back to how you chose it in setup"){if(allowLayoutEdit())versionPage="reset"},item("Earlier versions","Bring back how it looked before"){versionPage="versions"},item("Layout backup and restore","A layout file you keep"){dialog="backup"},item("Local recovery copy",if(recoveryAvailable)"Saved on this device" else "Not yet created"){dialog="recovery"},item("Clear launch history","Start the ranking again"){dialog="clearHistory"},item("Privacy & about","Version, privacy and licenses"){dialog="about"})+
                        if(prefs.getInt("pending_widget",-1)>=0)listOf(item("Cancel unfinished widget","Release pending widget binding"){clearPending(true)})else emptyList())
                )
            }
            val backdrop=if(opaqueOverlay)1f else drawerProgress.coerceIn(0f,1f)
            val drawerStyle=DrawerSurface.style(prefs.getString(DrawerSurface.KEY,null))
            val drawerScheme=remember(scheme,drawerStyle,light){DrawerSurface.scheme(this@HomeActivity,scheme,drawerStyle,light)}
            val backdropColors=(if(opaqueOverlay)listOf(scheme.background,scheme.background) else DrawerSurface.cover(drawerStyle,light,scheme.background)).map{it.copy(alpha=it.alpha*backdrop)}
            val drawerBlur=if(!opaqueOverlay&&DrawerSurface.softened(drawerStyle))DrawerSurface.BLUR*backdrop else 0f
            // Setup is always light text over a darkened wallpaper.
            val darkStatusIcons=LauncherPresentation.darkStatusIcons(if(opaqueOverlay)light else DrawerSurface.light(drawerStyle,light),opaqueOverlay,backdrop)&&!onboarding
            SideEffect {
                WindowInsetsControllerCompat(window,window.decorView).isAppearanceLightStatusBars = darkStatusIcons
                // Navigation follows the surface that actually continues behind it.
                WindowInsetsControllerCompat(window,window.decorView).isAppearanceLightNavigationBars = darkStatusIcons
            }
            fun openFolderRoute(route:String){
                when{
                    route.startsWith("folderChoice:")->{selectedPack=route.substringAfter(':');folderDirect=true;dialog="folderChoice"}
                    route=="folderColumns"||route=="folderRows"->{folderDirect=true;dialog=route}
                    route=="folderAppearance"->{folderHome="";folderDirect=false;dialog=route}
                    else->dialog=route
                }
            }
            fun appMenuOptions():List<Pair<String,()->Unit>>{
                val k=selected;val p=selectedPage;val tiles=pageTiles(p);val i=tiles.indexOf(k)
                val options=mutableListOf<Pair<String,()->Unit>>()
                // A shortcut is not an app: it has no place in the drawer and keeps the name and picture its app gave it.
                val workItem=twoHomes()&&WorkSpace.isWork(k);val shortcut=PinnedShortcuts.isPin(k)
                if(app(k)!=null){
                    // An app lock covers the package in every profile, so it is offered on Personal only.
                    if(!workItem&&!shortcut)options+=(if(appLocked(k))"Unlock" else "Lock") to {dialog="";pinRequest=PinRequest(k,if(appLocked(k))"unlock" else "lock")}
                    if(!layoutLocked)options+=(if(shortcut)"Move shortcut" else "Move app") to {dialog="moveShortcut"}
                }
                if(!layoutLocked){
                options += ((if(k in tiles)"Remove from page" else "Pin to page ${p+1}")) to {if(shortcut&&k in tiles&&autoPage(p))removeAdded(p,k) else togglePage(p,k);dialog=""}
                val dockItems=dockShown();val di=dockItems.indexOf(k)
                fun saveDock(next:List<String>){put(dockKey(),DockLayout.merge(list(dockKey()),dockItems,next))}
                options += (if(k in dockItems)"Remove from dock" else "Pin to dock") to {if(k in list(dockKey())||dockAccepts(k))toggle(dockKey(),k,DockLayout.MAX_APPS);dialog=""}
                if(di>0)options+="Move dock icon left" to {saveDock(Workspace.move(dockItems,di,di-1));dialog=""}
                if(di>=0&&di<minOf(dockItems.size,dockRoom())-1)options+="Move dock icon right" to {saveDock(Workspace.move(dockItems,di,di+1));dialog=""}
                if(i>0)options+="Move earlier" to {editPage(p,Workspace.move(tiles,i,i-1));dialog=""}
                if(i>=0&&i<tiles.lastIndex)options+="Move later" to {editPage(p,Workspace.move(tiles,i,i+1));dialog=""}
                if(i>=0&&shareCount>1)options+="Move to another page" to {dialog="movePage"}
                }
                if(!workItem&&!shortcut)options+=(if(k in favorites)"Remove from favorites" else "Add to favorites") to {val next=DrawerOrganization.toggle(favorites,k);if(next==favorites)toast("Favorites limit reached") else put("favorites",next);dialog=""}
                if(k !in hidden&&!shortcut)options+="Hide from drawer" to {put("hidden",hidden+k);dialog=""}
                if(app(k)!=null&&!workItem&&!shortcut)options+="Personalize app" to {dialog="personalize"}
                options+="App info" to {dialog="";appInfo(k)}
                if(app(k)!=null&&removable(k)!=null)options+=AppRemoval.LABEL to {dialog="";uninstall(k)}
                return options
            }
            val folderOpen=dialog=="folder"||dialog=="companionFolder"
            // Every menu, pop-up and Universal Search is glass; an open folder follows its chosen surface.
            val softened=if(folderOpen)FolderPreferences.from(prefs.all).tone in setOf("frosted","glass")
                else dialog.isNotBlank()&&dialog!="settings"&&dialog!="widgets"||(searchOverlay!=null&&!opaqueOverlay)||rankingExit!=null||workPrompt.isNotBlank()||importCandidate!=null
            val androidBehind=softened||drawerBlur>0f
            LaunchedEffect(androidBehind){window.softenBehind(androidBehind,resources.displayMetrics.density)}
            if(!opaqueOverlay)HomeWallpaperLayer(this@HomeActivity,rawPrefs.all,twoHomes(),count,pager,if(softened)Modifier.blur(24.dp) else if(drawerBlur>0f)Modifier.blur(drawerBlur.dp) else Modifier)
            // The wallpaper brightens while the icons light up.
            if(iconMotion&&!opaqueOverlay)Box(Modifier.fillMaxSize().drawBehind{val t=evening();if(t<1000f)drawRect(Color(0xFF0A0C2A).copy(alpha=.55f*(1f-HomeMotion.out(t/1000f))))})
            if(placing!=null)PlacedPhoto(placing,HomeWallpaper.dim(rawPrefs.all,placing.work))
            Box(Modifier.fillMaxSize().onGloballyPositioned{dragRoot=it.positionInWindow()}.background(Color.Black.copy(alpha=LauncherPresentation.wallpaperScrimAlpha(overview,opaqueOverlay))).background(Brush.verticalGradient(backdropColors))) {
                Column(Modifier.fillMaxSize().then(if(softened)Modifier.blur(14.dp,androidx.compose.ui.draw.BlurredEdgeTreatment.Unbounded) else Modifier).safeDrawingPadding().imePadding().padding(horizontal=16.dp,vertical=8.dp).then(if(dialog=="folder"||placing!=null||tip!=null)Modifier.clearAndSetSemantics{} else Modifier).graphicsLayer{alpha=if(placing!=null&&(placing.moving||!placing.apps))0f else 1f}) {
                    if(onboarding){
                        Unit // Setup covers the whole window and is drawn below.
                    }else if(versionPage.isNotEmpty()){
                        VersionRoute(versionPage,{app(it)?.icon},{versionPage=""},{settingsOpen=false},{if(allowLayoutEdit()){versionPage="";settingsOpen=false;onboarding=true}})
                    }else if(tipsOpen){
                        fun again(which:Tip){askedTip=which.id;tipsOpen=false;settingsOpen=false;overview=false;closeDrawer();requestedPage=if(twoHomes())WorkSpace.PERSONAL_PAGE else primaryHomePage()}
                        val folderDropsOn=prefs.getBoolean("folder_drop_enabled",false)
                        TipsPage(listOfNotNull(
                            if(up=="drawer")TipRow("tip-up","All your apps","Swipe up"){again(Tip.APPS)} else null,
                            if(down=="search")TipRow("tip-down","Find anything","Swipe down"){again(Tip.SEARCH)} else null,
                            TipRow("tip-hold","More for an icon","Hold it"){again(Tip.ICON)},
                            if(!layoutLocked)TipRow("grid","Change your Home","Hold a free spot"){again(Tip.EDIT)} else null,
                            if(folderDropsOn)TipRow("folder","Make a folder","Drop one icon on another"){again(Tip.FOLDER)} else TipRow("folder","Make a folder","Turn on Folder drops, then drop one icon on another","Turn on"){tipsOpen=false;settingsQuery="Folder drops";settingsOpen=true},
                            if(twoHomes())TipRow("tip-side","Personal and Work","Swipe sideways"){again(Tip.WORK)} else null,
                            TipRow("image","Place your own photo","In Wallpapers","Open"){tipsOpen=false;scopeWork=if(twoHomes())false else null;wallpapersOpen=true;wallpaperChoice=-1}
                        ),rawPrefs.getBoolean(TipGuide.ENABLED,true),{rawPrefs.edit{putBoolean(TipGuide.ENABLED,it)};revision++},{tipsOpen=false}){kind,ink,size->Glyph(kind,ink,size)}
                    }else if(wallpapersOpen){
                        WallpaperPage(wallpaperChoice,{wallpaperChoice=it}){wallpapersOpen=false}
                    }else if(settingsOpen){
                        LauncherSettingsPage(settingGroups(),back={settingsOpen=false},backGlyph={Glyph("back",scheme.onSurface)},searchGlyph={Glyph("search",scheme.onSurfaceVariant)},clearGlyph={Glyph("close",scheme.onSurfaceVariant)},glyph={kind,ink,size->Glyph(kind,ink,size)},initialQuery=settingsQuery,initialCategory=settingsCategory,onCategory={settingsCategory=it})
                    }else if(overview) {
                        val editorLoops=count>=3
                        val editorPager=key(count){rememberPagerState(
                            initialPage=if(editorLoops)LoopingHomePages.center(count,overviewStart.coerceIn(0,count-1)) else overviewStart.coerceIn(0,count-1)
                        ){if(editorLoops)LoopingHomePages.slots(count) else count}}
                        val current=if(editorLoops)LoopingHomePages.logical(count,editorPager.currentPage) else editorPager.currentPage.coerceIn(0,count-1)
                        fun editorTarget(index:Int)=if(editorLoops)LoopingHomePages.nearest(count,editorPager.currentPage,index) else index
                        LaunchedEffect(count,editorPager.isScrollInProgress,editorPager.currentPage){
                            if(editorLoops&&!editorPager.isScrollInProgress&&LoopingHomePages.needsRecenter(count,editorPager.currentPage))
                                editorPager.scrollToPage(LoopingHomePages.center(count,current))
                        }
                        var destination by remember { mutableStateOf<Int?>(null) }
                        LaunchedEffect(count,destination){destination?.let{if(it in 0 until count){editorPager.scrollToPage(editorTarget(it));destination=null}}}
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                            IconButton(onClick={overview=false},modifier=Modifier.semantics{contentDescription="Back"}){Glyph("back",Color.White)}
                            Text("Home Editor",style=MaterialTheme.typography.titleLarge,modifier=Modifier.weight(1f),color=Color.White,maxLines=1,overflow=TextOverflow.Ellipsis)
                            IconButton(onClick={requestedPage=current;overview=false;editing=true},modifier=Modifier.semantics{contentDescription="Edit shortcuts"}){Glyph("edit",Color.White)}
                            if(!twoHomes())IconButton(enabled=count<Workspace.PAGE_LIMIT,onClick={prefs.edit{putInt("page_count",count+1)};revision++;destination=count},modifier=Modifier.semantics{contentDescription="Add page"}){Glyph("plus",Color.White.copy(alpha=if(count<Workspace.PAGE_LIMIT)1f else .35f))}
                            IconButton(onClick={requestedPage=current;overview=false},modifier=Modifier.semantics{contentDescription="Close Home Editor"}){Glyph("close",Color.White)}
                        }
                        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){
                            val previewWidth=LauncherPresentation.editorPreviewWidth(maxWidth.value,maxHeight.value*.98f).dp
                            HorizontalPager(editorPager,modifier=Modifier.fillMaxSize(),pageSize=PageSize.Fixed(previewWidth),
                                contentPadding=PaddingValues(horizontal=(maxWidth-previewWidth)/2),pageSpacing=10.dp,verticalAlignment=Alignment.CenterVertically,beyondViewportPageCount=1) { virtualIndex ->
                                val index=if(editorLoops)LoopingHomePages.logical(count,virtualIndex) else virtualIndex
                                val active=virtualIndex==editorPager.currentPage
                                val previewTiles=workspaceCells.getOrNull(index).orEmpty()
                                Surface(Modifier.fillMaxWidth().height(previewWidth*LauncherPresentation.PREVIEW_RATIO).scale(if(active||reducedMotion)1f else .90f)
                                    .border(if(active)2.dp else 1.dp,if(active)scheme.primary else Color.White.copy(alpha=.3f),RoundedCornerShape(26.dp))
                                    .clip(RoundedCornerShape(26.dp)).pointerInput(index,count,active){
                                        if(active){
                                            var dx=0f
                                            detectDragGesturesAfterLongPress(onDragStart={dx=0f},onDrag={change,delta->change.consume();dx+=delta.x},onDragEnd={
                                                val direction=if(dx>70.dp.toPx())1 else if(dx< -70.dp.toPx())-1 else 0
                                                val target=index+if(rtl)-direction else direction
                                                if(direction!=0&&!twoHomes()&&target in 0 until count&&changePageOrder(PageOrder.move(count,index,target)))destination=target
                                            })
                                        }
                                    }.clickable{if(active){requestedPage=index;overview=false}else scope.launch{editorPager.animateScrollToPage(editorTarget(index))}}
                                    .semantics{contentDescription="Home preview ${index+1}";this.selected=active;customActions= listOfNotNull(
                                        if(index>0&&!twoHomes())CustomAccessibilityAction("Move page left"){if(changePageOrder(PageOrder.move(count,index,index-1)))destination=index-1;true}else null,
                                        if(index<count-1&&!twoHomes())CustomAccessibilityAction("Move page right"){if(changePageOrder(PageOrder.move(count,index,index+1)))destination=index+1;true}else null)},
                                    color=Color(getColor(R.color.gc_dark_surface)).copy(alpha=if(active).88f else .72f),shape=RoundedCornerShape(26.dp)){
                                    // Each preview shows the wallpaper of its own home.
                                    val root=androidx.compose.ui.platform.LocalView.current.rootView
                                    val picture=loadedWallpaper(this@HomeActivity,rawPrefs.all,isWorkPage(index),root.width,root.height)
                                    if(picture!=null){
                                        Image(picture.image,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                                        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha=(.16f+picture.contrastDim+HomeWallpaper.dim(rawPrefs.all,isWorkPage(index))).coerceAtMost(.75f))))
                                    }
                                    EditorPreviewPage(pageName(index),!twoHomes()&&index==defaultHomePage,active,count,index,homeGrids[index],previewTiles,workApps,showDock,dockStyle,dockSlots){deleteTarget=index;dialog="deletePage"}
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth().height(30.dp).semantics{
                            contentDescription="Home Editor page indicators"
                            stateDescription="Page ${current+1} of $count"
                            customActions=(0 until count).map{dot->CustomAccessibilityAction("Go to page ${dot+1}"){scope.launch{editorPager.animateScrollToPage(editorTarget(dot))};true}}
                        },horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){
                            Row(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=Alignment.CenterVertically){
                                repeat(count){dot->Box(Modifier.width(if(dot==current)16.dp else 6.dp).height(6.dp)
                                    .clip(CircleShape).background(Color.White.copy(alpha=if(dot==current)1f else .46f)))}
                            }
                        }
                        HorizontalDivider(color=Color.White.copy(alpha=.22f))
                        BoxWithConstraints(Modifier.fillMaxWidth().padding(vertical=3.dp,horizontal=4.dp)){
                            val actionColumns=LauncherPresentation.editorActionColumns(maxWidth.value,LocalDensity.current.fontScale)
                            val actions=listOf<Triple<String,String,()->Unit>>(
                                Triple("Wallpapers","wallpaper"){scopeWork=isWorkPage(current);wallpaperChoice=-1;wallpapersOpen=true},
                                Triple("Widgets","widgets"){selectedPage=current;dialog="widgets"},
                                Triple("Settings","settings"){dialog="settings"}
                            )
                            val ai=ecosystemAi()
                            Column {
                                (listOfNotNull(ai?.let{Triple("GoreeCloud AI","goreecloud-ai"){overview=false;launchApp(it.key)}})+actions).chunked(actionColumns).forEach{line->
                                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),horizontalArrangement=Arrangement.spacedBy(2.dp),verticalAlignment=Alignment.Top){
                                        line.forEach{(label,kind,action)->EditorAction(label,kind,Modifier.weight(1f),action)}
                                    }
                                }
                            }
                        }
                    } else {
                        drawerTransition.AnimatedContent(modifier=Modifier.weight(1f).fillMaxWidth(),transitionSpec={
                            if(reducedMotion||dragSource!=null){EnterTransition.None togetherWith ExitTransition.None}
                            else if(targetState){
                                (slideInVertically(tween(LauncherPresentation.DRAWER_ENTER_MS,easing=FastOutSlowInEasing)){it/3}+fadeIn(tween(200))) togetherWith fadeOut(tween(160))
                            }else{
                                fadeIn(tween(LauncherPresentation.DRAWER_EXIT_MS)) togetherWith (slideOutVertically(tween(LauncherPresentation.DRAWER_EXIT_MS,easing=FastOutSlowInEasing)){it/3}+fadeOut(tween(180)))
                            }
                        }){showDrawer->
                        val acceptsInput=settled&&showDrawer==drawer
                        val inputGuard=if(acceptsInput)Modifier else Modifier.clearAndSetSemantics{}.pointerInput(Unit){
                            awaitPointerEventScope{while(true)awaitPointerEvent(PointerEventPass.Initial).changes.forEach{it.consume()}}
                        }
                        Column(Modifier.fillMaxSize().then(inputGuard)){
                        if(showDrawer)MaterialTheme(colorScheme=drawerScheme,shapes=MaterialTheme.shapes,typography=MaterialTheme.typography){CompositionLocalProvider(LocalContentColor provides drawerScheme.onSurface){
                        @Suppress("NAME_SHADOWING") val scheme=drawerScheme
                        val drawerState=rememberLazyGridState()
                        /** The panel below the search bar: "sort", "filter" or nothing. */
                        var drawerPanel by remember { mutableStateOf("") }
                        var typing by remember { mutableStateOf(false) }
                        val firstMatch=remember { arrayOfNulls<String>(1) }
                        var groups=emptyList<Pair<String,List<DrawerChoice>>>()
                        Box(Modifier.weight(1f).fillMaxWidth()){Column(Modifier.fillMaxSize()){
                        LaunchedEffect(drawerProfile){drawerState.scrollToItem(0)}
                        var drawerBaseHeight by remember { mutableIntStateOf(0) }
                        val dismissSwipe=if(acceptsInput)Modifier.pointerInput(drawerState){
                            awaitEachGesture{
                                val start=awaitFirstDown(requireUnconsumed=false,pass=PointerEventPass.Initial)
                                val gate=GestureGate(viewConfiguration.touchSlop,90.dp.toPx(),1.25f,true)
                                if(drawerState.firstVisibleItemIndex!=0||drawerState.firstVisibleItemScrollOffset!=0)gate.cancel()
                                var released=false
                                do{
                                    val event=awaitPointerEvent(PointerEventPass.Initial)
                                    val change=event.changes.firstOrNull{it.id==start.id}
                        if(change==null){gate.cancel();break}
                                    if(dragSource!=null)gate.cancel()
                                    if(gate.update(change.position.x-start.position.x,change.position.y-start.position.y,
                                        event.changes.any{it.id!=start.id&&it.pressed},change.isConsumed))change.consume()
                                    released=!change.pressed
                                }while(!released)
                                if(released&&dragSource==null&&gate.release()==1){keyboard?.hide();closeDrawer()}
                            }
                        }else Modifier
                        val snapshot=related
                        val profiles=snapshot?.profiles.orEmpty()
                        if(snapshot!=null&&drawerProfile==SearchDiscovery.OTHER&&drawerProfile !in profiles)LaunchedEffect(profiles){drawerProfile=null;drawerCategory=null}
                        Column(Modifier.fillMaxWidth().then(dismissSwipe)){
                            DrawerBar(query,{query=it.take(DrawerOrganization.MAX_QUERY);drawerPanel=""},focusRequester,drawerPanel=="sort",drawerPanel=="filter",favoritesOnly||drawerCategory!=null||drawerProfile!=null,
                                {kind,ink,size->Glyph(kind,ink,size)},{keyboard?.hide();drawerPanel=if(drawerPanel=="sort")"" else "sort"},{keyboard?.hide();drawerPanel=if(drawerPanel=="filter")"" else "filter"},
                                go={keyboard?.hide();if(query.isNotBlank())firstMatch[0]?.let{launchApp(it)}},typing={typing=it;if(it)drawerPanel=""},Modifier.padding(horizontal=4.dp,vertical=6.dp))
                        }
                        val profileEntries=snapshot?.entries.orEmpty()
                        val visibleProfileKeys=SearchDiscovery.visible(profileEntries.map{it.entry},hidden.toSet()).map{it.key}.toSet()
                        val personal=apps.filter { it.key !in hidden && (!favoritesOnly||it.key in favorites) }
                        val relatedVisible=profileEntries.filter{it.entry.key in visibleProfileKeys&&(drawerProfile==null||it.entry.profile==drawerProfile)}
                        val visibleApps=when{
                            activeWork->workIndex.values.filter{it.key !in hidden}
                            twoHomes()->personal
                            favoritesOnly||drawerProfile==SearchDiscovery.STANDARD->personal
                            drawerProfile==null->(personal+relatedVisible.map{it.app}).sortedBy{it.label.lowercase(Locale.ROOT)}
                            else->relatedVisible.map{it.app}
                        }
                        val categories=visibleApps.map{it.category}.distinct().sortedWith(compareBy<String>{it=="Uncategorized"}.thenBy{it.lowercase(Locale.ROOT)})
                        if(drawerCategory!=null&&drawerCategory !in categories)LaunchedEffect(categories){drawerCategory=null}
                        groups=listOfNotNull(
                            if(activeWork)null else "Show" to listOf(
                                DrawerChoice("All apps",!favoritesOnly){favoritesOnly=false},
                                DrawerChoice("Favorites",favoritesOnly,"star"){favoritesOnly=true;drawerCategory=null;drawerProfile=null}),
                            if(categories.size<2)null else "Category" to listOf(DrawerChoice("All",drawerCategory==null){drawerCategory=null})+categories.map{DrawerChoice(it,drawerCategory==it){drawerCategory=it}},
                            if(twoHomes())null else "Profile" to buildList{
                                fun pick(kind:String?){drawerProfile=kind;drawerCategory=null;favoritesOnly=false}
                                add(DrawerChoice("All profiles",drawerProfile==null&&!favoritesOnly){pick(null)});add(DrawerChoice("Personal",drawerProfile==SearchDiscovery.STANDARD){pick(SearchDiscovery.STANDARD)})
                                listOf(SearchDiscovery.WORK,SearchDiscovery.OTHER).filter{it==SearchDiscovery.WORK||it in profiles||it==drawerProfile}.forEach{kind->
                                    add(DrawerChoice(if(kind==SearchDiscovery.WORK)"Work" else "Other profiles",drawerProfile==kind,if(kind==SearchDiscovery.WORK)"briefcase" else "profiles"){pick(kind)})
                                }
                            })
                        val searchQuery=query.trim()
                        val eligible=visibleApps.filter{Personalization.categoryMatches(drawerCategory,it.category)}
                        val foundByKey=eligible.associateBy{it.key}
                        val matches=remember(eligible,searchQuery,hidden,favoritesOnly,favorites,rev,drawerSort){
                            val filtered=eligible.filter{DrawerOrganization.matches(searchQuery,it.label,it.originalLabel,it.key)}
                            val keys=DrawerOrganization.orderBy(filtered.map{it.key},favorites.toSet(),favoritesOnly,drawerSort,localUsageRecords())
                            keys.mapNotNull{foundByKey[it]}
                        }
                        SideEffect{firstMatch[0]=matches.firstOrNull()?.key}
                        LaunchedEffect(searchQuery,drawerProfile,drawerCategory,favoritesOnly){if(matches.isNotEmpty())drawerState.scrollToItem(0)}
                        if(activeWork&&!workAvailable)WorkPausedNote(scheme.onSurface)
                        else if(drawerProfile!=SearchDiscovery.STANDARD&&snapshot==null)LinearProgressIndicator(Modifier.fillMaxWidth())
                        else if(drawerProfile==SearchDiscovery.WORK&&SearchDiscovery.WORK !in profiles)
                            Text(if(Build.VERSION.SDK_INT<35&&SearchDiscovery.OTHER in profiles)"This Android version does not identify related profile types. Open Other profiles to find accessible work or related-profile apps." else "No Android-visible work profile. If your device has one, use Android settings to enable it and make sure this launcher is permitted to access it.",Modifier.padding(16.dp))
                        else if(drawerProfile!=null&&drawerProfile!=SearchDiscovery.STANDARD&&drawerProfile !in snapshot?.available.orEmpty())
                            Text("Profile paused, locked, or unavailable. Turn it on or unlock it in Android settings.",Modifier.padding(16.dp))
                        else if(drawerProfile==null&&appsLoading&&apps.isEmpty())LinearProgressIndicator(Modifier.fillMaxWidth())
                        else if(drawerProfile==null&&appsLoadFailed)TextButton(onClick={loadApps()}){Text("Could not load apps · Retry")}
                        else if(matches.isEmpty()) Text(if(favoritesOnly)"No matching favorites. Long-press an app to add it." else "No matching apps",Modifier.padding(16.dp))
                        // While a panel is open, the apps step back behind it.
                        val behind by animateFloatAsState(if(drawerPanel.isEmpty())1f else .38f,if(reducedMotion)androidx.compose.animation.core.snap() else tween(160),label="Drawer behind panel")
                        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().graphicsLayer{alpha=behind}){
                            val viewport=maxHeight.value.toInt()
                            LaunchedEffect(viewport,typing){if(!typing&&viewport>0)drawerBaseHeight=viewport}
                            val cellHeight=HomeLayout.drawerRowHeight(if(typing&&drawerBaseHeight>0)drawerBaseHeight else viewport,drawerRows,iconSize,labels,LocalDensity.current.fontScale).dp
                            val effectiveColumns=HomeLayout.drawerColumns(maxWidth.value.toInt(),drawerColumns,iconSize)
                            LazyVerticalGrid(GridCells.Fixed(effectiveColumns),Modifier.fillMaxSize().then(dismissSwipe),state=drawerState) {
                                items(matches,key={it.key}) { a ->
                                    var anchor by remember(a.key){mutableStateOf<Rect?>(null)}
                                    val relatedProfile=if(twoHomes())null else profileEntries.firstOrNull{it.entry.key==a.key}?.entry?.profile
                                    if(relatedProfile!=null)AppTile(a,iconSize,labels,scheme.onSurface,{launchApp(a.key)},{if(ProfileHomePins.eligible(relatedProfile,Build.VERSION.SDK_INT)){selected=a.key;selectedPage=page;selectedSource="workDrawer";dialog="workHome"}},tileHeight=cellHeight,stableHome=true,fixedDrawerIcon=true,profile=relatedProfile)
                                    else AppTile(a,iconSize,labels,scheme.onSurface,{launchApp(a.key)},{selected=a.key;selectedPage=page;selectedSource="drawer";menuAnchor=anchor;dialog="app"},modifier=Modifier.onGloballyPositioned{anchor=it.boundsInWindow()},tileHeight=cellHeight,stableHome=true,fixedDrawerIcon=true,
                                        dragOrigin="drawer")
                                }
                            }
                        }
                        }
                        if(drawerPanel.isNotEmpty()){
                            BackHandler{drawerPanel=""}
                            Box(Modifier.fillMaxSize().padding(top=76.dp,start=4.dp,end=4.dp,bottom=8.dp).pointerInput(Unit){detectTapGestures{drawerPanel=""}}){
                                if(drawerPanel=="sort")DrawerSortPanel(drawerSort,{v->if(prefs.edit().putString("drawer_sort",v).commit()){revision++;drawerPanel=""}else toast("Could not save drawer sort")},{kind,ink,size->Glyph(kind,ink,size)},Modifier.align(Alignment.TopEnd))
                                else DrawerFilterPanel(groups,{drawerPanel="";dialog="settings"},{kind,ink,size->Glyph(kind,ink,size)},Modifier.align(Alignment.TopCenter))
                            }
                        }
                        }
                    }} else {
                        if(apps.isEmpty()&&(appsLoading||appsLoadFailed)){
                            if(appsLoadFailed)TextButton(onClick={loadApps()},modifier=Modifier.fillMaxWidth()){Text("Apps could not load · Retry",color=Color.White)}
                            else LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal=12.dp).height(2.dp),color=Color.White.copy(alpha=.85f),trackColor=Color.White.copy(alpha=.15f))
                        }
                        if(editing){
                            Row(Modifier.fillMaxWidth().frostedGlass(22.dp).padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically){
                                Text(if(autoPage(page))"Edit Mode · switches to Manual" else "Edit Mode",color=Color.White,style=MaterialTheme.typography.labelLarge,modifier=Modifier.weight(1f).padding(start=6.dp),maxLines=2,overflow=TextOverflow.Ellipsis)
                                IconButton(onClick={dialog="editActions"},modifier=Modifier.semantics{contentDescription="Editing actions"}){Glyph("settings",Color.White)}
                                TextButton(onClick={finishEditing();dragHint=""}){Text("Done",color=Color.White)}
                            }
                            Spacer(Modifier.height(4.dp))
                        }
                        val tipFade by animateFloatAsState(if(tip==null)1f else if(tip==Tip.ICON||tip==Tip.FOLDER).75f else 0f,if(reducedMotion)androidx.compose.animation.core.snap() else tween(320),label="Tip fade")
                        CompositionLocalProvider(LocalTipFade provides tipFade){HorizontalPager(pager,modifier=Modifier.weight(1f).fillMaxWidth().onGloballyPositioned{pageArea=it.boundsInWindow()},userScrollEnabled=count>1&&!editing&&!drawer&&dragSource==null&&resizeHere==null) { virtualIndex ->
                            val index=LoopingHomePages.logical(count,virtualIndex)
                            val cells=workspaceCells[index]
                            BoxWithConstraints(Modifier.fillMaxSize().graphicsLayer {
                                val offset=(pager.currentPage-virtualIndex)+pager.currentPageOffsetFraction
                                val scale=LauncherPresentation.pageScale(offset,reducedMotion||editing)
                                scaleX=scale;scaleY=scale
                                alpha=LauncherPresentation.pageAlpha(offset,reducedMotion||editing)
                            }) {
                                val current=virtualIndex==pager.currentPage
                                if(isWorkPage(index)&&!workAvailable)Column(Modifier.fillMaxSize().then(swipeModifier).pointerInput(Unit){detectTapGestures(onLongPress={openEditor()})}.semantics{contentDescription="Home workspace"},verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){WorkPausedNote(Color.White)}
                                else HomePage(HomePageState(index,homeGrids[index],cells,current,iconSize,labels,shape,editing,reducedMotion,workApps,hidden,
                                    dragSource,dragKey,folderReady?.takeIf{it.page==index}?.slot,if(dragSource!=null&&current)landing() else null,
                                    evening,iconMotion,widgetMotion,!opaqueOverlay&&!drawer&&!overview&&dialog.isBlank()&&searchOverlay==null,resizeHere?.takeIf{it.page==index}?.let{widgetBlock(it.slot)}),rev,if(resizeHere==null)swipeModifier else Modifier,
                                    glance={height,interaction->val glanceStyle=HomeSurface.of(prefs.all,HomeCompanions.GLANCE);HomeGlance({if(widgetMotion)evening() else HomeMotion.LIGHTS_MS},widgetMotion,height,weatherEnabled,weatherAuthorized,weatherFahrenheit,weather.reading,weather.stale,weather.status,current&&weatherVisible&&!reducedMotion,glanceStyle,cardPicture(glanceStyle,isWorkPage(index)),interaction,{kind,ink->Glyph(kind,ink,18.dp)},{runCatching{startActivity(Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS))}.onFailure{toast("Clock app unavailable")}})},
                                    measured={lines,scroll->pageRows[index]=lines;pageScroll[index]=scroll},
                                    edit={openEditor()},doubleTap={if(!editing)gesture(double)},drawerLabel="Open app drawer",
                                    openDrawer={finishEditing();drawer=true},
                                    openItem={k,source,route,anchor->selected=k;selectedPage=index;selectedSource=source;menuAnchor=anchor;dialog=route},
                                    openBlock={block,route,anchor->companionTarget=block;menuAnchor=anchor;dialog=route},
                                    openWidget={slot,id->widgetOptions(index,slot,id)},
                                    resized={block,w,h->resizeHere?.takeIf{widgetBlock(it.slot)==block}?.let{widgetEdit(it){g,k->HomeGrid.resize(g,k,w,h)}}},resizeDone={resizing=null})
                            }
                        }}
                        Row(Modifier.fillMaxWidth().height(30.dp).graphicsLayer{alpha=if(tip!=null)0f else 1f}.then(swipeModifier).semantics{contentDescription="Page ${page+1} of $count";stateDescription="Page ${page+1} of $count";customActions=listOf(CustomAccessibilityAction("Home Editor"){openEditor();true})+(0 until count).map{dot->CustomAccessibilityAction("Go to page ${dot+1}"){scope.launch{pager.animateScrollToPage(homeTarget(dot))};true}}},horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
                            Row(Modifier.clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha=.18f)).padding(horizontal=7.dp,vertical=5.dp).combinedClickable(onClick={scope.launch{pager.animateScrollToPage(homeTarget((page+1)%count))}},onLongClick={openEditor()}),horizontalArrangement=Arrangement.spacedBy(5.dp),verticalAlignment=Alignment.CenterVertically){
                                repeat(count){dot->Box(Modifier.width(if(dot==page)15.dp else 5.dp).height(5.dp).clip(CircleShape).background(Color.White.copy(alpha=if(dot==page).98f else .46f)))}
                            }
                        }
                        if(showDock) {
                            BoxWithConstraints(Modifier.fillMaxWidth().graphicsLayer{alpha=if(placing!=null||tip!=null)0f else 1f}.onGloballyPositioned{dropBounds["surface:dock"]=it.boundsInWindow()}.then(swipeModifier).dockSurface(26.dp,dockStyle,activeWork).padding(horizontal=8.dp,vertical=5.dp)){
                                val dockItems=dockShown()
                                val dockWidth=maxWidth
                                val capacity=DockLayout.visibleSlots(dockWidth.value.toInt(),dockSlots)
                                SideEffect{dockDropCapacity=capacity;dockWidthFit=maxOf(1,dockWidth.value.toInt()/48)}
                                val preferred=prefs.getInt("dock_pages",1)
                                val dockCount=DockLayout.pageCount(dockItems.size,capacity,preferred)
                                val dockPager=rememberPagerState(initialPage=dockPage.coerceIn(0,dockCount-1)){dockCount}
                                LaunchedEffect(dockCount){if(dockPager.currentPage>=dockCount)dockPager.scrollToPage(dockCount-1)}
                                LaunchedEffect(dockPager.currentPage){dockPage=dockPager.currentPage.coerceIn(0,dockCount-1)}
                                val dockEdge=dropBounds["surface:dock"]?.takeIf{overDock}?.let{surface->
                                    val x=(dragPoint.x-surface.left).coerceIn(0f,surface.width)
                                    Workspace.edgePage(dockPager.currentPage,dockCount,if(rtl)surface.width-x else x,surface.width,edgeMargin)
                                }
                                LaunchedEffect(dragSource,dockEdge){
                                    if(dragSource!=null&&dockEdge!=null){
                                        delay(650)
                                        if(dragSource!=null)dockPager.scrollToPage(dockEdge)
                                    }
                                }
                                Column(Modifier.fillMaxWidth()){
                                    HorizontalPager(dockPager,modifier=Modifier.fillMaxWidth().height(dockTileHeight).then(if(dockCount>1)Modifier.semantics{
                                        // No visible indicator; screen readers still get the position and a direct action.
                                        contentDescription="Dock page ${dockPager.currentPage+1} of $dockCount"
                                        customActions=(0 until dockCount).filter{it!=dockPager.currentPage}.map{target->CustomAccessibilityAction("Go to dock page ${target+1}"){scope.launch{dockPager.scrollToPage(target)};true}}
                                    } else Modifier),userScrollEnabled=dragSource==null){dp->
                                        val start=dp*capacity
                                        val items=dockItems.drop(start).take(capacity)
                                        val occupied=DockLayout.occupiedSlots(items.size,capacity)
                                        val dockSlotWidth=dockWidth/occupied
                                        val dockIconSize=DockLayout.fittedIcon(dockWidth.value.toInt(),occupied,dockPreferredIconSize)
                                        Row(Modifier.fillMaxWidth().semantics{contentDescription="Dock workspace"}.onGloballyPositioned{if(dp==dockPager.currentPage)dropBounds["area:dock"]=it.boundsInWindow()},horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){
                                            repeat(occupied){slot->
                                                val k=items.getOrNull(slot)
                                                val a=k?.let(::app)
                                                if(a!=null){
                                                    var anchor by remember(k){mutableStateOf<Rect?>(null)}
                                                    Box(Modifier.posed{if(iconMotion)HomeMotion.light(evening(),HomeMotion.dockDelay(slot)) else HomeMotion.REST}){AppTile(a,dockIconSize,dockLabels,dockInk(dockStyle),{launchApp(a.key)},{selected=a.key;selectedPage=page;selectedSource="dock";menuAnchor=anchor;dialog="app"},
                                                        Modifier.width(dockSlotWidth).onGloballyPositioned{anchor=it.boundsInWindow();if(dp==dockPager.currentPage)dropBounds["slot:dock:$dp:${start+slot}"]=it.boundsInWindow()}.graphicsLayer{alpha=if(dragSource=="dock"&&dragKey==a.key).15f else 1f},dock=true,tileHeight=dockTileHeight,
                                                        fixedDrawerIcon=true,dragOrigin="dock")}
                                                }else Box(Modifier.width(dockSlotWidth).height(dockTileHeight).onGloballyPositioned{if(dp==dockPager.currentPage)dropBounds["slot:dock:$dp:${start+slot}"]=it.boundsInWindow()}
                                                    .then(if(dragSource!=null)Modifier.background(dockInk(dockStyle).copy(alpha=if(dropAt(dragPoint)=="slot:dock:$dp:${start+slot}").20f else .06f),RoundedCornerShape(12.dp))else Modifier))
                                            }
                                        }
                                    }
                                }
                                // An empty dock says what it is for. While something is dragged, the drop places take over.
                                if(dragSource==null&&list(dockKey()).isEmpty()&&homeApps().isNotEmpty())Row(Modifier.align(Alignment.Center).clip(CircleShape)
                                    .clickable(role=Role.Button){if(allowLayoutEdit()){scopeWork=null;dialog="manageDock"}}.padding(horizontal=18.dp,vertical=12.dp),
                                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                                    Glyph("plus",dockInk(dockStyle),20.dp)
                                    Text("Add apps to your dock",color=dockInk(dockStyle),style=MaterialTheme.typography.labelLarge)
                                }
                            }

                        }
                        }
                        }
                        }
                    }
                }
                if(tip!=null){
                    val spots=tipIcons.map{it.bounds.translate(-dragRoot)}
                    val middle=spots.lastIndex.coerceAtLeast(0)/2
                    val scene=when(tip){
                        Tip.APPS->TipScene(tip,"Swipe up for\nall your apps","Try it now, anywhere on the screen.","Open all apps",TipGuide.step(tip,tipPlace))
                        Tip.SEARCH->TipScene(tip,"Swipe down\nto find anything","Apps, people, files, settings and the web.","Open search",TipGuide.step(tip,tipPlace))
                        Tip.ICON->TipScene(tip,"Hold an icon\nfor more","Move it, lock it, give it a new name or picture.","Open its menu",TipGuide.step(tip,tipPlace),spots.getOrNull(middle),iconSize=iconSize.dp)
                        Tip.EDIT->TipScene(tip,"Hold a free spot\nto change your Home","Wallpapers, widgets, pages and settings.","Open Home Editor",TipGuide.step(tip,tipPlace))
                        Tip.WORK->TipScene(tip,"Swipe sideways\nto Work","Its apps, dock and wallpaper are its own.","Go to Work",null)
                        Tip.FOLDER->TipScene(tip,"Drop one icon on another\nfor a folder","Hold it first, then move it there and wait a moment.",null,null,spots.getOrNull((middle-1).coerceAtLeast(0)),spots.getOrNull(minOf(middle+1,spots.lastIndex)))
                    }.let{if(askedTip!=null)it.copy(step=null) else it}
                    val picture=tipIcons.getOrNull(middle)?.let{app(it.key)?.icon}
                    TipLayer(scene,remember(picture){picture?.let{runCatching{it.toBitmap(168,168).asImageBitmap()}.getOrNull()}},reducedMotion,act={
                        val spot=tipIcons.getOrNull(middle);endTip(false)
                        when(tip){
                            Tip.APPS->currentGesture(up,false)
                            Tip.SEARCH->currentGesture(down,true)
                            Tip.ICON->if(spot!=null){selected=spot.key;selectedPage=page;selectedSource=spot.source;menuAnchor=spot.bounds;dialog="app"}
                            Tip.EDIT->openEditor()
                            Tip.WORK->requestedPage=WorkSpace.PAGE
                            Tip.FOLDER->{}
                        }
                    }){endTip(true)}
                }
                undoVersion?.takeIf{!opaqueOverlay&&!drawer&&!overview&&searchOverlay==null&&dialog.isBlank()&&placing==null}?.let{before->GlassTheme{
                    Row(Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(start=16.dp,end=16.dp,bottom=112.dp).fillMaxWidth().heightIn(min=60.dp).glass(RoundedCornerShape(30.dp)).padding(start=22.dp,end=8.dp).semantics{liveRegion=LiveRegionMode.Polite},verticalAlignment=Alignment.CenterVertically){
                        Text(if(before.why==SavedLayout.Why.RESET)"Back to your setup" else "An earlier version is back",Modifier.weight(1f),style=MaterialTheme.typography.bodyLarge)
                        TextButton({undoVersion=null;useVersion(before,null)},enabled=!recoveryBusy){Text("Undo")}
                    }
                }}
                if(placing!=null)PhotoPlacementLayer(placing,if(!twoHomes())"Use on Home" else if(placing.work)"Use for Work" else "Use for Personal",{kind,ink->Glyph(kind,ink)},{leavePhoto();scopeWork=placing.work;wallpapersOpen=true}){usePlacedPhoto(placing)}
                if(onboarding){
                    val candidate=remember{workCandidate()}
                    SetupWizard(SetupOptions.from(prefs.all),SetupState(SetupOptions.fresh(prefs.all),isDefaultHome(),candidate!=null||twoHomes(),twoHomes(),candidate?.certain!=false,
                        HomeWallpaper.choice(rawPrefs.all,false),HomeWallpaper.choice(rawPrefs.all,true),weatherAuthorized,badgeEnabled()&&NotificationBadges.granted(this@HomeActivity),if(twoHomes())homeMode(WorkSpace.PAGE) else "frequent"),onSkip={
                        val fresh=SetupOptions.fresh(prefs.all)
                        if(completeSetup(null)){if(fresh)useWallpaper(HomeWallpaper.DEFAULT_PERSONAL,false,quiet=true);onboarding=false}
                    }){options,extras->
                        if(completeSetup(options)){
                            onboarding=false;settingsOpen=false
                            extras.personalWallpaper?.let{useWallpaper(it,false,quiet=true)}
                            fun work(){extras.workWallpaper?.let{useWallpaper(it,true,quiet=true)};prefs.edit{putString(WorkSpace.MODE,extras.workMode)};revision++}
                            if(twoHomes()){if(extras.workWallpaper!=null||extras.workMode!=homeMode(WorkSpace.PAGE))work()}
                            else if(extras.workHome)createWorkHome{work()}
                            else if(candidate!=null)rawPrefs.edit{putBoolean(WorkSpace.ASKED,true)}
                            if(extras.counts&&setBadgeStyle(BadgeStyle.COUNT)&&!NotificationBadges.granted(this@HomeActivity))dialog="notificationAccessHelp"
                            if(extras.weather)saveWeather(true,extras.fahrenheit)
                            if(extras.chooseDefault)defaultHome()
                        }
                    }
                }
                // The same menu composition survives the original pointer release.
                if(dialog=="app"){
                    key(selected,selectedSource){AppContextMenu(app(selected),menuAnchor,{dialog=""},appMenuOptions(),iconHoldActive,
                        note=if(autoPage(selectedPage)&&!layoutLocked)"Changing this page switches it to Manual." else null)}
                }else if(dialog=="folderMenu"){
                    FolderContextMenu(selected,menuAnchor,iconHoldActive,layoutLocked,shareCount){openFolderRoute(it)}
                }else if(dialog=="companionOptions"){
                    CompanionOptionsRoute(companionTarget,menuAnchor,layoutLocked,if(companionTarget==HomeCompanions.GLANCE)count else 1.takeIf{twoHomes()}?:count){openFolderRoute(it)}
                }else if(dialog=="folder"){
                    UserFolderPanel(selected,selectedPage,iconSize,shape,layoutLocked,shareCount){openFolderRoute(it)}
                }
                if((iconHoldActive&&!layoutLocked)||dragSource!=null){
                    Surface(modifier=Modifier.align(Alignment.TopCenter).safeDrawingPadding().padding(top=6.dp),
                        shape=RoundedCornerShape(24.dp),color=scheme.surface.copy(alpha=.88f)){
                        Row(Modifier.padding(horizontal=14.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
                            Glyph("move",scheme.onSurfaceVariant)
                            if(dragSource!=null)Text("Drag-and-Drop Mode",style=MaterialTheme.typography.labelMedium,color=scheme.onSurfaceVariant) else Text("Drag-and-Drop Mode · move to place",style=MaterialTheme.typography.labelMedium,color=scheme.onSurfaceVariant)
                        }
                    }
                    DragGhost(dragKey,dragPoint,dragRoot,iconSize,dragGrab,dragSize)
                }
                if(pullPreview>0f&&!drawer&&!editing&&!overview&&!opaqueOverlay&&searchOverlay==null){
                    Surface(modifier=Modifier.align(Alignment.TopCenter).safeDrawingPadding().padding(horizontal=16.dp,vertical=8.dp)
                        .fillMaxWidth().graphicsLayer{alpha=pullPreview;translationY=-(1f-pullPreview)*64.dp.toPx()}.glass(RoundedCornerShape(28.dp)),
                        shape=RoundedCornerShape(28.dp),color=Color.Transparent){
                        Row(Modifier.height(52.dp).padding(horizontal=16.dp).clearAndSetSemantics{},
                            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                            Glyph("search",scheme.onSurfaceVariant)
                            Text("Universal Search",color=scheme.onSurfaceVariant,style=MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
                if(!opaqueOverlay&&!overview&&backdrop<.72f)WallpaperNavigationFade()
            }
            // GoreeCloud Glance is two rows high. A saved one-row position grows once where there is room for it.
            LaunchedEffect(hasPersonalCatalog,appsLoading){
                if(hasPersonalCatalog&&!appsLoading&&!rawPrefs.getBoolean("glance_two_rows_v1",false)&&rawPrefs.getBoolean("seeded",false)&&!layoutLocked()){
                    val home=HomeCompanions.page(prefs.all,HomeCompanions.GLANCE)
                    if(HomeCompanions.enabled(prefs.all,HomeCompanions.GLANCE)&&HomeGrid.parse(prefs.getString(HomeCompanions.cellKey(HomeCompanions.GLANCE),null))?.h==1)
                        HomeGrid.resize(homeGrid(home),HomeCompanions.GLANCE,0,1)?.let{saveBlock(HomeCompanions.GLANCE,home,home,it)}
                    rawPrefs.edit{putBoolean("glance_two_rows_v1",true)}
                }
            }
            RankingExitPrompt()
            LaunchedEffect(profileRevision,onboarding,hasPersonalCatalog){
                // Ask once. Launcher Settings offers it again at any time.
                if(!onboarding&&hasPersonalCatalog&&!twoHomes()&&workPrompt.isBlank()&&!rawPrefs.getBoolean(WorkSpace.ASKED,false)&&rawPrefs.getBoolean("seeded",false)&&withContext(Dispatchers.IO){workCandidate()}!=null)workPrompt="setup"
            }
            WorkProfileDialog{overview=false;settingsOpen=false;closeDrawer();requestedPage=it}
            pinRequest?.let{request->
                key(request){PinDialog(request)}
            }
            searchOverlay?.let{mode->
                key(mode){
                    GlassTheme{UniversalSearchOverlay(mode,apps,hidden.toSet(),{searchOverlay=null},settingGroups(),onSetting={title->searchOverlay=null;settingsQuery=title;settingsOpen=true},
                        onLaunch={appKey->searchOverlay=null;launchApp(appKey)},
                        onAction={action->performSearchAction(action,{searchOverlay=null},{searchOverlay=null;settingsQuery="";settingsOpen=true})})}
                }
            }
            val glassColors=glassScheme()
            when(dialog) {
                "workHome" -> {
                    val key=selected
                    val item=workApps[key]
                    val visible=item!=null&&ProfileHomePins.valid(key)&&SearchDiscovery.visible(listOf(item.entry),hidden.toSet()).isNotEmpty()
                    val options=buildList<Pair<String,()->Unit>>{
                        if(!layoutLocked){
                            for(index in 0 until count){
                                val pinned=key in pageTiles(index)
                                if(pinned)add("Remove from ${pageName(index)}" to {if(allowLayoutEdit())togglePage(index,key);dialog=""})
                                else if(visible)add("Pin to ${pageName(index)}" to {
                                    val launcher=getSystemService(android.content.pm.LauncherApps::class.java)
                                    val user=SearchDiscovery.serial(key)?.let{getSystemService(android.os.UserManager::class.java).getUserForSerialNumber(it)}
                                    val component=ComponentName.unflattenFromString(SearchDiscovery.component(key))
                                    if(allowLayoutEdit()&&user!=null&&component!=null&&user!=android.os.Process.myUserHandle()&&runCatching{ProfileHomePins.eligible(profileLabel(launcher,user),Build.VERSION.SDK_INT)&&profileAvailable(launcher,user)&&launcher.isActivityEnabled(component,user)}.getOrDefault(false)){
                                        togglePage(index,key);dialog="";closeDrawer();requestedPage=index
                                    }else toast("Work app is unavailable or layout editing is locked")
                                })
                            }
                        }
                        add("Close" to {dialog=""})
                    }
                    Menu(if(visible)item!!.app.label else ProfileHomePins.unavailableLabel(Build.VERSION.SDK_INT),{dialog=""},options)
                }
                "layoutLock" -> GlassDialog(onDismissRequest={dialog="settings"},title={Text(if(layoutLocked)"Unlock home and dock?" else "Lock home and dock editing?")},
                    text={Text(if(layoutLocked)"Allow shortcut, folder, widget and page editing again." else "Protect manual home and dock shortcuts from accidental moves, pinning, folder and widget edits. Unlock before changing grid, setup or restoring a layout. App launch and search remain available. This is not an authentication or security lock.")},
                    confirmButton={TextButton(onClick={
                        val reason=if(layoutLocked)null else WorkspaceEditLock.blockReason(homeMode(),prefs.getBoolean("seeded",false),prefs.getInt("pending_widget",-1)>=0,recoveryBusy)
                        if(reason!=null)toast(reason) else {
                            val saved=prefs.edit().putBoolean(WorkspaceEditLock.KEY,!layoutLocked).commit()
                            if(saved){cancelCapturedDrag();editing=false;overview=false;revision++;dialog="settings"}else toast("Could not save layout lock; retry")
                        }
                    }){Text(if(layoutLocked)"Unlock" else "Lock")}},dismissButton={TextButton(onClick={dialog="settings"}){Text("Cancel")}})
                "folderAppearance","folderWindow","folderSurface","folderChoice","folderColumns","folderRows" -> FolderStyleRoute(dialog,selectedPack,folderHome,folderDirect){route,choice->if(choice!=null)selectedPack=choice;dialog=route}
                "homeCompanions" -> Menu("Default Home items",{dialog="settings"},HomeCompanions.titles.filterKeys{it !in WorkSpace.items||twoHomes()}.map{(key,title)->
                    ((if(key==WorkSpace.FOLDER)"Work folder" else title)+" · "+if(HomeCompanions.enabled(prefs.all,key))"Shown" else "Hidden") to {
                        setHomeCompanion(key,!HomeCompanions.enabled(prefs.all,key))
                    }})
                "workMeeting" -> WorkMeetingDialog{dialog=""}
                "cardStyle" -> CardStyleDialog(companionTarget){dialog=""}
                "companionOptions" -> Unit // Anchored in-window menu, like apps and user folders.
                "companionMovePage" -> CompanionMovePageRoute(companionTarget,count,{dialog="companionOptions"}){destination->requestedPage=destination;dialog=""}
                "glanceWeather" -> GlanceWeatherSettings(prefs.all,weatherGranted,{dialog=""}){enabled,fahrenheit->
                    if(saveWeather(enabled,fahrenheit))dialog=""
                }
                "companionFolder" -> CompanionFolderRoute(companionTarget,iconSize,shape,layoutLocked,shareCount){openFolderRoute(it)}
                "pageSettings" -> Menu("Home pages",{dialog="settings"},buildList<Pair<String,()->Unit>>{
                    PageOrder.withNeighbors(count,defaultHomePage)?.let{order->
                        add("Add empty neighboring pages" to {
                            if(changePageOrder(order,preservePrimary=true)){
                                requestedPage=order.indexOf(defaultHomePage);settingsOpen=false;dialog=""
                            }
                        })
                    }
                    (0 until count).forEach{index->
                        add(("${index+1}. ${pageName(index)}"+if(index==defaultHomePage)" · Default" else "") to {selectedPage=index;dialog="pageOptions"})
                    }
                })
                "pageOptions" -> Menu("Home page ${selectedPage+1}",{dialog="pageSettings"},if(selectedPage !in 0 until count)emptyList() else listOf(
                    "Rename page" to {dialog="renameHomePage"},
                    (if(selectedPage==defaultHomePage)"Default home (selected)" else "Set as default home") to {
                        if(allowLayoutEdit()&&selectedPage in 0 until pages()){
                            if(prefs.edit().putInt(HomePageSettings.DEFAULT_KEY,selectedPage).commit()){revision++;dialog="pageSettings"}else toast("Could not save default page")
                        }
                    }))
                "renameHomePage" -> {
                    val target=selectedPage
                    var name by remember(target){mutableStateOf(prefs.getString(HomePageSettings.nameKey(target),"").orEmpty())}
                    fun saveName(value:String){
                        if(!allowLayoutEdit()||target !in 0 until pages()||!HomePageSettings.validOptional(value))return
                        val editor=prefs.edit()
                        if(value.isEmpty())editor.remove(HomePageSettings.nameKey(target)) else editor.putString(HomePageSettings.nameKey(target),value)
                        if(editor.commit()){revision++;dialog="pageSettings"}else toast("Could not save page name")
                    }
                    GlassDialog(onDismissRequest={dialog="pageOptions"},title={Text("Rename home page")},text={Column{
                        Text("A local name displayed in Home Editor. Leave blank to use the standard name.")
                        OutlinedTextField(name,{name=it.take(HomePageSettings.MAX_NAME)},singleLine=true,label={Text("Page name")})
                    }},confirmButton={TextButton(enabled=HomePageSettings.validOptional(name.trim()),onClick={saveName(name.trim())}){Text("Save")}},dismissButton={TextButton(onClick={dialog="pageOptions"}){Text("Cancel")}})
                }
                "manageDock" -> {
                    val before=remember{list(dockKey())}
                    DockManagement(before,dockRoom(),{app(it)!=null},homeApps().filter{it.key !in hidden}.map{DockChoice(it.key,it.label)},
                        label={k->app(k)?.label?:"Unavailable shortcut"},glyph={Glyph(it,glassColors.onSurface)},
                        startAdding=!settingsOpen,close={dialog=if(settingsOpen)"settings" else ""},save={draft->
                            val available=homeApps().map{it.key}.filterNot{it in hidden}.toSet()
                            if(list(dockKey())!=before||draft.any{it !in before&&it !in available})toast("Dock or app list changed. Reopen dock manager.")
                            else {put(dockKey(),draft);dialog=if(settingsOpen)"settings" else ""}
                        })
                }
                "dockStyle" -> DockAppearancePicker(dockStyle,Color(getColor(R.color.gc_dark_surface)),{dialog="settings"}){value->
                    if(prefs.edit().putString("dock_style",value).commit()){revision++;dialog="settings"}
                    else toast("Could not save dock appearance")
                }
                "drawerSurface" -> DrawerSurfacePicker(drawerStyle,light,scheme.background,{dialog="settings"}){value->
                    if(prefs.edit().putString(DrawerSurface.KEY,value).commit()){revision++;dialog="settings"}
                    else toast("Could not save the drawer background")
                }
                "dockIconSize" -> Menu("Dock icon size",{dialog="settings"},
                    listOf(("Follow home"+if(dockIconOverride !in DockLayout.iconSizes)" (selected)" else "") to {if(allowLayoutEdit()){prefs.edit{remove("dock_icon_size")};revision++;dialog="settings"}})+
                    DockLayout.iconSizes.map{n->("$n dp"+if(n==dockIconOverride)" (selected)" else "") to {if(allowLayoutEdit()){prefs.edit{putInt("dock_icon_size",n)};revision++;dialog="settings"}}})
                "dockSlots" -> Menu("Dock apps per page",{dialog="settings"},DockLayout.slotRange.map{n->
                    ("$n apps"+if(n==dockSlots)" (selected)" else "") to {prefs.edit{putInt("dock_slots",n)};revision++;dialog="settings"}})
                "dockPages" -> Menu("Dock pages",{dialog="settings"},(1..DockLayout.MAX_PAGES).map{n->
                    ((if(n==1)"Off" else "$n pages")+if(n==prefs.getInt("dock_pages",1).coerceIn(1,DockLayout.MAX_PAGES))" (selected)" else "") to {prefs.edit{putInt("dock_pages",n)};revision++;dialog="settings"}})
                "moveShortcut" -> Menu(if(PinnedShortcuts.isPin(selected))"Move shortcut" else "Move app",{dialog="app"},
                    (0 until count).filter{!twoHomes()||it==activePage()}.map{p->(if(twoHomes())"${pageName(p)} home" else "Home page ${p+1}") to {if(placeShortcut(selected,selectedSource,"page:$p",Int.MAX_VALUE)){justPlaced=selected to android.os.SystemClock.uptimeMillis();closeDrawer();requestedPage=p;dialog=""}}}
                    +listOf("Dock" to {if(placeShortcut(selected,selectedSource,"dock",Int.MAX_VALUE)){closeDrawer();dialog=""}}))
                "searchServer" -> prefs.getString(WebSearchEngine.ORIGIN_KEY,null).let{saved-> SearchServerEditor(WebSearchEngine.origin(saved).orEmpty(),WebSearchEngine.configured(saved),{dialog=""}){raw->
                    val next=WebSearchEngine.origin(raw)
                    if(raw.isNotBlank()&&next==null)toast("Enter a valid HTTPS server origin")
                    else if(prefs.edit().putString(WebSearchEngine.ORIGIN_KEY,next).commit()){
                        revision++;dialog=""
                    }else toast("Could not save search server")
                }}
                "searchAiCredentials" -> SearchCredentialEditor({dialog=""},{dialog=""})
                "searchResultOrder" -> Menu("Search result order",{dialog=""},SearchOrder.labels.map{(v,label)->label to {
                    if(prefs.edit().putString("search_result_order",SearchOrder.sanitize(v)).commit()){revision++;dialog=""}
                    else toast("Could not save search setting")
                }})
                "searchMode" -> Menu("Search presentation",{dialog="settings"},SearchPresentation.modes.map{(value,label)->
                    (label+if(value==searchMode)" (selected)" else "") to {prefs.edit{putString("search_mode",value)};revision++;dialog="settings"}})
                "deletePage" -> GlassDialog(onDismissRequest={dialog=""},title={Text("Delete home screen?")},text={Text("Remove page ${deleteTarget+1} and its shortcuts and folders. Installed apps remain available. Widgets must be removed first.")},
                    confirmButton={TextButton(onClick={if(deleteTarget in 0 until pages()&&deletePage(deleteTarget)){overviewStart=deleteTarget.coerceAtMost(pages()-1);overview=false;requestedPage=overviewStart};dialog=""}){Text("Delete")}},dismissButton={TextButton(onClick={dialog=""}){Text("Cancel")}})
                "homeMode" -> HomeModeDialog(draftMode,{draftMode=it},{dialog="settings"},{mode->prefs.edit{putString(modeKey(activePage()),mode);putBoolean("home_onboarding_done",true)};revision++;dialog="settings"})
                "rows","columns","drawer_rows","drawer_columns","size" -> {
                    val setting=dialog
                    val values=when(setting){"rows","drawer_rows"->HomeDefaults.rowRange.toList();"columns","drawer_columns"->HomeDefaults.columnRange.toList();else->listOf(40,48,56)}
                    Menu(when(setting){"rows"->"Home grid rows";"columns"->"Home grid columns";"drawer_rows"->"Drawer grid rows";"drawer_columns"->"Drawer grid columns";else->"Icon size"},{dialog="settings"},
                        values.map{n->n.toString() to {
                            when(setting){"rows"->changeHomeGrid(n,columns);"columns"->changeHomeGrid(rows,n);else->{prefs.edit{putInt(if(setting=="size")"icon_size" else setting,n)};revision++}}
                            dialog="settings"}})
                }
                "homeSpacing" -> HomeSpacingDialog{dialog="settings"}
                "recommended" -> GlassDialog(onDismissRequest={dialog="settings"},title={Text("Apply recommended layout?")},text={Text("Replace main-home shortcuts and dock with up to ${HomeDefaults.homeCount(columns)} recommended apps for $columns columns. Other pages, widgets and preferences stay unchanged. Export your current layout first if needed.")},
                    confirmButton={TextButton(onClick={if(list(Workspace.pageKey(primaryHomePage)).any{it.startsWith("folder:")})toast("Move folders to another page first") else recommendedLayout(rows,columns);dialog=""}){Text("Apply")}},
                    dismissButton={TextButton(onClick={dialog="settings"}){Text("Cancel")}})
                "shape" -> IconMaskPicker(shape,{dialog=""}){v->prefs.edit{putString(IconMask.KEY,v)};revision++}
                "security" -> GlassDialog(onDismissRequest={dialog=""},title={Text("Report a security problem")},text={Text("GoreeCloud Support takes security problems of every GoreeCloud app. Your report stays private. The form needs a GitHub account.\n\nName this app and its version: Launcher ${launcherVersion()}.")},
                    confirmButton={TextButton(onClick={runCatching{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(SECURITY_FORM)))}.onFailure{toast("Browser unavailable")};dialog=""}){Text("Open the form")}},dismissButton={TextButton(onClick={dialog=""}){Text("Close")}})
                "packs" -> {
                    val choices=remember(rev){IconPack.choices(packageManager)}
                    Menu("Installed icon packs",{dialog=""},listOf<Pair<String,()->Unit>>(
                        (if(packName.isEmpty())"System icons (selected)" else "System icons") to {prefs.edit { remove("icon_pack") };loadApps();revision++;dialog=""}
                    )+choices.map{pack->(pack.label+if(pack.packageName==packName)" (selected)" else "") to {
                        if(IconPack.open(packageManager,pack.packageName)==null)toast("Pack has no supported XML appfilter")
                        else {prefs.edit { putString("icon_pack",pack.packageName) };loadApps();revision++}
                        dialog=""
                    }})
                }
                "sort" -> Menu("Drawer sort",{dialog=""},DrawerOrganization.sortLabels.map{(v,label)->
                    (label+if(v==drawerSort)" (selected)" else "") to {
                        if(prefs.edit().putString("drawer_sort",v).commit()){revision++;dialog=""}
                        else toast("Could not save drawer sort")
                    }})
                "gestures" -> Menu("Home gestures (blank workspace)",{dialog=""},listOf(
                    "Swipe up · $up" to {dialog="swipe_up"},"Swipe down · $down" to {dialog="swipe_down"},"Double tap · $double" to {dialog="double_tap"}))
                "swipe_up","swipe_down","double_tap" -> {val setting=dialog;Menu("Choose action",{dialog="gestures"},SetupOptions.gesturesFor(setting).map{v->SetupOptions.gestureLabel(v) to {prefs.edit { putString(setting,v) };revision++;dialog="gestures"}})}
                "searchPrivacy" -> GlassDialog(onDismissRequest={dialog=""},title={Text("Universal Search privacy")},text={Text("Search runs on this device. Visible apps, permitted device contacts, native shortcuts, device settings and offline arithmetic are searched locally. Local queries are not stored or automatically sent. Web search is off until you configure your own HTTPS SearXNG origin and enable it. Only an explicit search opens your chosen query in a browser. The browser may have its own network and privacy behavior. OpenRouter sends only an explicitly approved question. Contacts require Android permission; no file access. Hidden apps remain excluded. Home and drawer rankings always count successful local launches across accessible profiles. Search suggestions remain separately controlled. Launch history and profile identities are never included in portable backups. The catalog is not sent to AI.")},confirmButton={TextButton(onClick={dialog=""}){Text("Close")}})
                "backup" -> Menu("Layout backup and restore",{dialog=""},listOf(
                    "Export layout (personal app identifiers; excludes work pins)" to {dialog="";exportLayout()},
                    "Import layout (replaces local shortcuts and settings)" to {dialog="";if(widgetsPresent())toast("Remove widgets and finish pending binding first") else importPicker.launch(arrayOf("text/plain","application/octet-stream","application/x-java-properties"))}
                ))
                "recovery" -> Menu("Local layout recovery",{dialog=""},listOf<Pair<String,()->Unit>>(
                    "Save current layout locally" to {dialog="confirmRecovery"},
                    "Restore last recovery copy" to {if(recoveryAvailable){dialog="";restoreRecovery()}else toast("No recovery copy saved")},
                    "Delete recovery copy" to {dialog="deleteRecovery"}))
                "confirmRecovery" -> GlassDialog(onDismissRequest={dialog="recovery"},title={Text("Save recovery copy?")},text={Text("Replace the previous local recovery copy. Includes shortcuts, folders, favorites and settings, not widget IDs or usage history.")},confirmButton={TextButton(enabled=!recoveryBusy,onClick={dialog="";createRecovery()}){Text("Save")}},dismissButton={TextButton(onClick={dialog="recovery"}){Text("Cancel")}})
                "deleteRecovery" -> GlassDialog(onDismissRequest={dialog="recovery"},title={Text("Delete recovery copy?")},text={Text("Your current layout stays unchanged.")},confirmButton={TextButton(enabled=!recoveryBusy,onClick={recoveryFile.delete();recoveryAvailable=false;dialog=""}){Text("Delete")}},dismissButton={TextButton(onClick={dialog="recovery"}){Text("Cancel")}})
                "notificationAccessHelp" -> GlassDialog(onDismissRequest={dialog=""},title={Text("Enable notification access")},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
                    Text("Android must approve access before badges can appear. GoreeCloud keeps only active notification counts in memory.")
                    if(Build.VERSION.SDK_INT>=33){
                        Text("Switch disabled or controlled by restricted settings?",style=MaterialTheme.typography.titleSmall)
                        Text("Open App info, use the three-dot menu to allow restricted settings for Launcher if you trust it, then return here and open notification access. Android may require authentication. Menu availability varies by device.")
                        OutlinedButton(onClick={runCatching{startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:$packageName")))}.onFailure{toast("Open Android Settings → Apps → Launcher")}},modifier=Modifier.fillMaxWidth()){Text("Open App info")}
                    }
                }},confirmButton={TextButton(onClick={dialog="";openNotificationAccess()}){Text("Open notification access")}},dismissButton={TextButton(onClick={dialog=""}){Text("Cancel")}})
                "notificationBadges" -> GlassDialog(onDismissRequest={dialog=""},title={Text("Notification badges")},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
                    Text("Choose Count, Dot or Off. Android notification access is required for Count and Dot. Only active package/profile counts are kept in memory; no message content, notification history or network transfer. Counts are not unread-message totals.")
                    BadgeStyle.entries.forEach{style->
                        val chosen=badgeStyle()==style
                        Row(Modifier.fillMaxWidth().clickable{if(setBadgeStyle(style))dialog=if(style!=BadgeStyle.OFF&&!NotificationBadges.granted(this@HomeActivity))"notificationAccessHelp" else ""}.semantics{this.selected=chosen;role=Role.RadioButton},verticalAlignment=Alignment.CenterVertically){
                            RadioButton(selected=chosen,onClick=null)
                            Spacer(Modifier.width(8.dp))
                            Text(style.stored.replaceFirstChar{it.uppercase()})
                        }
                    }
                }},confirmButton={TextButton(onClick={dialog=""}){Text("Close")}})
                "clearHistory" -> GlassDialog(onDismissRequest={dialog=""},title={Text("Clear launch history?")},text={Text("Remove all local launch counts and timestamps. Your selected recommendation mode remains unchanged.")},confirmButton={TextButton(onClick={val saved=prefs.edit().remove("local_launch_history").remove(SearchDiscovery.HISTORY_KEY).commit();revision++;if(saved){dialog="";toast("Launch history cleared")}else toast("Could not clear launch history; retry")}){Text("Clear")}},dismissButton={TextButton(onClick={dialog=""}){Text("Cancel")}})
                "favorites" -> FavoritesPicker(favorites,apps.filter{it.key !in hidden}.map{DockChoice(it.key,it.label)},{k->app(k)?.label?:"Unavailable app"},{Glyph(it,glassColors.onSurface)},{dialog=""}){next->
                    if(next.size>DrawerOrganization.FAVORITES_LIMIT)toast("Favorites limit reached") else put("favorites",next)
                }
                "hidden" -> Menu("Restore hidden apps",{dialog=""},hidden.map{k->(app(k)?.label?:k) to {put("hidden",hidden-k);dialog=""}})
                "about" -> GlassDialog(onDismissRequest={dialog=""},title={
                    val installedVersion=remember{runCatching{packageManager.getPackageInfo(packageName,0).versionName}.getOrNull()}
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
                        LauncherMark(56.dp)
                        Column{
                            Text("GoreeCloud Launcher",style=MaterialTheme.typography.titleLarge)
                            Text("Version ${installedVersion?:"unavailable"}",style=MaterialTheme.typography.labelLarge,color=glassColors.primary)
                        }
                    }
                },text={
                    Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
                        HorizontalDivider()
                        Text("Make home your own",style=MaterialTheme.typography.titleMedium)
                        Text("Local by default",style=MaterialTheme.typography.labelLarge,color=glassColors.primary)
                        Text("Preferences, device search and launch history stay on your device.",style=MaterialTheme.typography.bodyMedium)
                        Text("Optional online services",style=MaterialTheme.typography.labelLarge,color=glassColors.primary)
                        Text("Web searches open in your browser, only when you tap them: GoreeCloud Search if you connected a server, otherwise Startpage. OpenRouter only receives questions you choose to send.",style=MaterialTheme.typography.bodyMedium)
                        Text("Privacy and security",style=MaterialTheme.typography.labelLarge,color=glassColors.primary)
                        Text("No ads or analytics. Third-party widgets have their own policies. Hidden apps are not a security boundary.",style=MaterialTheme.typography.bodyMedium)
                    }
                },confirmButton={TextButton(onClick={dialog=""}){Text("Close")}})
                "app" -> Unit // The in-window context menu owns this state.
                "personalize" -> Menu("Personalize app",{dialog="app"},listOf(
                    "Custom label" to {dialog="appLabel"},
                    "Drawer category" to {dialog="appCategory"},
                    "Choose individual icon" to {dialog="appIconPacks"},
                    "Icon swipe up" to {if(!selected.startsWith("profile:"))dialog="appSwipeUp" else toast("Available for standard profile apps")},
                    "Reset label, category and icon" to {
                        prefs.edit { remove("app_label:$selected").remove("app_category:$selected").remove("app_icon:$selected") };loadApps();revision++;dialog="app"
                    }))
                "appSwipeUp" -> {
                    val source=selected
                    var filter by remember(source){mutableStateOf("")}
                    val current=prefs.getString("app_swipe_up:$source",null)
                    GlassDialog(onDismissRequest={dialog="personalize"},title={Text("Icon swipe up")},text={Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
                        Text("Swipe upward on this app's home or dock icon to open another app. Tap and hold are unchanged.",style=MaterialTheme.typography.bodySmall)
                        Text("Current: "+(current?.let{app(it)?.label}?:"None"))
                        OutlinedTextField(filter,{filter=it.take(100)},singleLine=true,label={Text("Find app")})
                        val candidates=apps.filter{!it.key.startsWith("profile:")&&it.key !in hidden&&it.key!=source&&it.label.contains(filter,ignoreCase=true)}
                        LazyColumn(Modifier.heightIn(max=280.dp)){
                            items(candidates.size,key={candidates[it].key}){index->
                                val target=candidates[index]
                                TextButton(onClick={setAppPreference("app_swipe_up:$source",target.key);dialog="personalize"},modifier=Modifier.fillMaxWidth()){Text(target.label,modifier=Modifier.fillMaxWidth())}
                            }
                        }
                    }},confirmButton={TextButton(onClick={dialog="personalize"}){Text("Done")}},dismissButton={TextButton(onClick={setAppPreference("app_swipe_up:$source",null);dialog="personalize"}){Text("Remove action")}})
                }
                "appLabel","appCategory" -> {
                    val labelMode=dialog=="appLabel"
                    val preference=(if(labelMode)"app_label:" else "app_category:")+selected
                    var value by remember(dialog,selected){mutableStateOf(prefs.getString(preference,"").orEmpty())}
                    val max=if(labelMode)60 else 30
                    GlassDialog(onDismissRequest={dialog="personalize"},title={Text(if(labelMode)"Custom label" else "Custom drawer category")},
                        text={Column{Text(if(labelMode)"Only changes the launcher display name." else "Use a category name to group apps in the drawer.");OutlinedTextField(value,{value=it.take(max)},singleLine=true,label={Text(if(labelMode)"Name" else "Category")})}},
                        confirmButton={TextButton(enabled=Personalization.validText(value.trim(),max),onClick={setAppPreference(preference,value.trim());dialog="personalize"}){Text("Save")}},
                        dismissButton={TextButton(onClick={setAppPreference(preference,null);dialog="personalize"}){Text("Use default")}})
                }
                "appIconPacks" -> {
                    val choices=remember(rev){IconPack.choices(packageManager)}
                    Menu("Individual icon",{dialog="personalize"},listOf<Pair<String,()->Unit>>(
                        "Follow global icon pack" to {setAppPreference("app_icon:$selected",null);dialog="personalize"},
                        "Original system icon" to {setAppPreference("app_icon:$selected","system");dialog="personalize"}
                    )+choices.map{pack->pack.label to {selectedPack=pack.packageName;pickerQuery="";dialog="appIconPicker"}})
                }
                "appIconPicker" -> {
                    val pack=remember(selectedPack){IconPack.open(packageManager,selectedPack)}
                    val names=remember(pack){pack?.names().orEmpty()}
                    val filtered=remember(names,pickerQuery){names.filter{it.contains(pickerQuery.trim(),true)}}
                    GlassDialog(onDismissRequest={dialog="appIconPacks"},title={Text("Choose icon")},text={
                        Column {
                            OutlinedTextField(pickerQuery,{pickerQuery=it.take(100)},label={Text("Search icon names")},singleLine=true)
                            if(filtered.isEmpty())Text("No supported icons")
                            LazyVerticalGrid(GridCells.Fixed(3),Modifier.fillMaxWidth().heightIn(max=360.dp)){
                                items(filtered,key={it}){name->
                                    val image=remember(pack,name){runCatching{pack?.drawable(name)?.toBitmap(96,96)?.asImageBitmap()}.getOrNull()}
                                    Column(Modifier.fillMaxWidth().height(78.dp).clickable(enabled=image!=null){setAppPreference("app_icon:$selected","pack:$selectedPack:$name");dialog="personalize"}.padding(4.dp),horizontalAlignment=Alignment.CenterHorizontally){
                                        if(image!=null)Image(image,null,Modifier.size(42.dp))
                                        Text(name,maxLines=1,overflow=TextOverflow.Ellipsis,fontSize=11.sp)
                                    }
                                }
                            }
                        }
                    },confirmButton={TextButton(onClick={dialog="appIconPacks"}){Text("Close")}})
                }
                "movePage" -> Menu("Move to page",{dialog=""},(0 until count).filter{it!=selectedPage}.map{dest->"Page ${dest+1}" to {
                    movePage(selectedPage,dest,selected);dialog=""
                }})
                "editActions" -> Menu("Edit shortcuts",{dialog=""},listOf(
                    "New folder" to {dialog="newFolder"},
                    "Manage widgets" to {selectedPage=page;finishEditing();dialog="widgets"},
                    "Home Editor" to {openEditor();dialog=""},
                    "Launcher Settings" to {finishEditing();dialog="settings"}))
                "newFolder" -> FolderEditor("New folder","",emptyList(),{dialog=""}){name,members->newFolder(page,name,members);dialog=""}
                "editFolder" -> FolderEditor("Edit folder",prefs.getString("name_$selected","Folder").orEmpty(),list("members_$selected"),{dialog="folder"}){name,members->prefs.edit { putString("name_$selected",name).putString("members_$selected",members.joinToString("\n")) };revision++;dialog="folder"}
                "folder" -> Unit // In-window folder panel preserves the original drag pointer.
                "folderOrder" -> Menu("Reorder folder",{dialog="folder"},list("members_$selected").mapIndexed{index,key->
                    "${index+1}. ${app(key)?.label?:"Unavailable app"} · move up" to {val old=list("members_$selected");if(index>0)put("members_$selected",Workspace.move(old,index,index-1))}
                })
                "removeFolder" -> GlassDialog(onDismissRequest={dialog="folder"},title={Text("Remove folder?")},text={Text("Only the folder shortcut is removed. Installed apps remain available.")},confirmButton={TextButton(onClick={removeFolder(selectedPage,selected);dialog=""}){Text("Remove")}},dismissButton={TextButton(onClick={dialog="folder"}){Text("Cancel")}})
                "widgets" -> WidgetCatalog(selectedPage,{dialog=""},{target->widgetTarget=target;dialog="widgetOptions"},{target->
                    widgetTarget=target;widgetReturn="widgets";dialog="removeWidget"
                },{info->dialog="";finishEditing();overview=false;requestedPage=selectedPage;beginWidget(selectedPage,info)})
                "widgetOptions" -> WidgetOptionsRoute(widgetTarget,shareCount>1,{dialog="";widgetTarget=null},
                    {val chosen=widgetTarget;dialog="";widgetTarget=null;if(chosen!=null&&chosen.page==page){resizing=chosen;toast("Drag an edge. Tap beside the widget when you are done.")}},{dialog="widgetMovePage"},{widgetReturn="widgetOptions";dialog="removeWidget"})
                "widgetMovePage" -> WidgetPageMenu(widgetTarget,primaryHomePage,{dialog="widgetOptions"},
                    {dialog="";widgetTarget=null;requestedPage=it},{dialog="";widgetTarget=null})
                "removeWidget" -> GlassDialog(onDismissRequest={dialog=widgetReturn},title={Text("Remove widget?")},text={Text("The widget will be removed from this home screen. The installed app stays unchanged.")},
                    confirmButton={TextButton(onClick={
                        val target=widgetTarget
                        if(target!=null&&target.matches(widgetId(target.page,target.slot)))removeWidget(target.page,target.slot)
                        dialog=if(widgetReturn=="widgets")"widgets" else "";widgetTarget=null
                    }){Text("Remove",color=glassColors.error)}},dismissButton={TextButton(onClick={dialog=widgetReturn}){Text("Cancel")}})
            }
            importCandidate?.let { candidate ->
                GlassDialog(onDismissRequest={importCandidate=null},title={Text("Replace current layout?")},
                    text={Text("Restore ${candidate["page_count"]} page(s), dock, folders, hidden apps and appearance settings. The current layout will be replaced. Export your current layout first if needed. Widgets and device-local work pins are not included; work pins must be added again.")},
                    confirmButton={TextButton(enabled=!recoveryBusy,onClick={importCandidate=null;restoreLayout(candidate)}){Text("Restore")}},
                    dismissButton={TextButton(onClick={importCandidate=null}){Text("Cancel")}})
            }
        }
    }
    }
    @Composable private fun HomeModeDialog(mode:String,choose:(String)->Unit,close:()->Unit,save:(String)->Unit){
        GlassDialog(onDismissRequest=close,title={Text("Choose home apps")},text={Column {
            Text("Choose how apps above the dock are selected. Successful launches from home, dock, drawer and Universal Search count locally. No system usage permission or network. Search suggestions have separate privacy controls.")
            listOf("frequent" to "Most used","recent" to "Recently used","manual" to "Manual shortcuts").forEach{(value,title)->
                Row(Modifier.fillMaxWidth().clickable{choose(value)}.padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically){RadioButton(mode==value,{choose(value)});Text(title)}
            }
            Text("Recommendations fill two rows: 10 apps with five columns, 12 with six. Directly editing recommended shortcuts switches to Manual and keeps the visible layout. Choosing Manual in settings restores the saved manual shortcuts. Local usage ranking remains available for the drawer.",style=MaterialTheme.typography.bodySmall)
        }},confirmButton={TextButton(onClick={save(mode)}){Text("Save")}},dismissButton={TextButton(onClick=close){Text("Not now")}})
    }
    private fun performSearchAction(action:UniversalSearch.Action,close:()->Unit,openSettings:()->Unit){
        val destination=when(action.key){
            "wifi"->Settings.ACTION_WIFI_SETTINGS
            "bluetooth"->Settings.ACTION_BLUETOOTH_SETTINGS
            "display"->Settings.ACTION_DISPLAY_SETTINGS
            "battery"->Settings.ACTION_BATTERY_SAVER_SETTINGS
            "storage"->Settings.ACTION_INTERNAL_STORAGE_SETTINGS
            "notifications"->Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS
            "sound"->Settings.ACTION_SOUND_SETTINGS
            "date"->Settings.ACTION_DATE_SETTINGS
            "accessibility"->Settings.ACTION_ACCESSIBILITY_SETTINGS
            "airplane"->Settings.ACTION_AIRPLANE_MODE_SETTINGS
            "language"->Settings.ACTION_LOCALE_SETTINGS
            "applications"->Settings.ACTION_APPLICATION_SETTINGS
            else->null
        }
        if(action.key=="launcher"){close();openSettings()}
        else if(destination!=null)runCatching{startActivity(Intent(destination));close()}.onFailure{toast("Settings screen unavailable")}
    }
    @Composable private fun SearchExtras(calculation:String?,conversion:String?,quickActions:List<UniversalSearch.Action>,onAction:(UniversalSearch.Action)->Unit){
        val scheme=MaterialTheme.colorScheme
        val instant=calculation?:conversion
        if(instant!=null)Surface(shape=RoundedCornerShape(20.dp),color=scheme.surfaceContainerHigh,modifier=Modifier.fillMaxWidth().padding(vertical=4.dp)){
            Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f)){
                    Text(if(calculation!=null)"Instant result · Calculator" else "Instant result · Conversion",style=MaterialTheme.typography.labelMedium,color=scheme.onSurfaceVariant)
                    Text(instant,style=MaterialTheme.typography.titleLarge,maxLines=2,overflow=TextOverflow.Ellipsis)
                }
                TextButton(onClick={
                    getSystemService(android.content.ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("Instant result",instant));toast("Result copied")
                }){Text("Copy")}
            }
        }
        if(quickActions.isNotEmpty()){
            Text("Device actions",style=MaterialTheme.typography.labelMedium,color=scheme.onSurfaceVariant,modifier=Modifier.padding(top=8.dp))
            Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(2.dp)){
                quickActions.forEach{action->
                    TextButton(onClick={onAction(action)},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp),
                        contentPadding=PaddingValues(horizontal=8.dp,vertical=8.dp)){
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                            Glyph("settings",scheme.onSurfaceVariant)
                            Text(action.title,modifier=Modifier.weight(1f),style=MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
    @Composable private fun SearchCredentialEditor(close:()->Unit,enabled:()->Unit){
        val saved=remember(aiConfigVersion){openRouterVault.load()}
        val config=searchSessionAi?:saved
        val keyboard=LocalSoftwareKeyboardController.current
        Dialog(onDismissRequest={keyboard?.hide();close()},
            properties=DialogProperties(usePlatformDefaultWidth=false,dismissOnClickOutside=false,
                securePolicy=androidx.compose.ui.window.SecureFlagPolicy.SecureOn)){
            SearchAiCredentialsPage(config,false,saved!=null,onBack={keyboard?.hide();close()},
                onEnable={config,rememberKey->
                    val ok=if(rememberKey)openRouterVault.save(config) else openRouterVault.clear()
                    if(ok){searchSessionAi=if(rememberKey)null else config;aiConfigVersion++;revision++;keyboard?.hide();enabled()}
                    else toast("Secure credential storage unavailable; no configuration applied")
                },onDisable={
                    if(openRouterVault.clear()){searchSessionAi=null;aiConfigVersion++;revision++}
                    else toast("Could not clear stored credentials; retry")
                })
        }
    }
    @Composable private fun UniversalSearchOverlay(mode:String,allApps:List<InstalledApp>,hidden:Set<String>,close:()->Unit,settings:List<SettingGroup>,onSetting:(String)->Unit,onLaunch:(String)->Unit,onAction:(UniversalSearch.Action)->Unit){
        val scheme=MaterialTheme.colorScheme
        // No saveable state: a closed search or a recreated activity starts with a fresh query.
        var query by remember{mutableStateOf("")}
        val focus=remember{FocusRequester()}
        val keyboard=LocalSoftwareKeyboardController.current
        // Refresh on every opening; do not persist cross-profile app metadata.
        // A background app or profile update must replace the list in one step, never empty it first.
        var catalog by remember{mutableStateOf<List<SearchApp>?>(null)}
        LaunchedEffect(allApps,hidden,profileRevision){
            catalog=withContext(Dispatchers.IO){searchCatalog(allApps.filter{it.key !in hidden})}
        }
        val catalogReady=catalog!=null
        val visible=remember(catalog,hidden){
            val known=catalog.orEmpty()
            val permitted=SearchDiscovery.visible(known.map{it.entry},hidden).map{it.key}.toSet()
            known.filter{it.entry.key in permitted}
        }
        var tab by remember{mutableStateOf(if(searchHistoryEnabled()&&searchRecords().isNotEmpty())"Frequent" else "New/Updated")}
        var historyEnabled by remember(revision){mutableStateOf(searchHistoryEnabled())}
        val records=remember(historyEnabled,revision){searchRecords()}
        val rankingRecords=remember(revision){localUsageRecords()}
        var resultFilter by remember{mutableStateOf("all")}
        val searched=remember(visible,resultFilter){visible.filter{SearchFilter.profile(resultFilter,it.entry.profile==SearchDiscovery.WORK)}}
        val matched=remember(query,searched,hidden,tab,records,rankingRecords){
            val byKey=searched.associateBy{it.entry.key}
            val keys=if(query.isBlank())SearchDiscovery.suggestions(searched.map{it.entry},records,tab)
                else UniversalSearch.rank(query,searched.map{UniversalSearch.App(it.entry.key,it.app.label,it.app.originalLabel)},hidden,rankingRecords)
            keys.mapNotNull{byKey[it]}
        }
        val searchIconSize=prefs.getInt("icon_size",48).coerceIn(40,56)
        var appsEnabled by remember(revision){mutableStateOf(prefs.getBoolean("search_apps_enabled",true))}
        var standardBadges by remember(revision){mutableStateOf(prefs.getBoolean("search_standard_badges",false))}
        var resultFilters by remember(revision){mutableStateOf(prefs.getBoolean("search_result_filters",true))}
        var contactsEnabled by remember(revision){mutableStateOf(prefs.getBoolean("search_contacts_enabled",true))}
        var shortcutsEnabled by remember(revision){mutableStateOf(prefs.getBoolean("search_shortcuts_enabled",true))}
        var webOrigin by remember(revision){mutableStateOf(prefs.getString(WebSearchEngine.ORIGIN_KEY,null))}
        var webRequested by remember(revision){mutableStateOf(prefs.getBoolean(WebSearchEngine.ENABLED_KEY,true))}
        val webEnabled = webRequested
        val contactsGranted=remember(revision){NativeSearchSources.contactsGranted(this)}
        val shortcutGranted=remember(revision){NativeSearchSources.shortcutsGranted(this)}
        val blockedPackages=remember(hidden,revision){hidden.mapNotNull{packageOf(it)}.toSet()}
        val shortcutLabels=remember(allApps,blockedPackages,revision){allApps.filter{!it.key.startsWith("profile:")&&!appLocked(it.key)&&packageOf(it.key) !in blockedPackages}.mapNotNull{a->packageOf(a.key)?.let{it to a.label}}.toMap()}
        val shortcutPackages=shortcutLabels.keys
        // Shortcuts of Work apps open in Work. Universal Search is the only place that offers both.
        val workShortcutLabels=remember(workIndex.keys,blockedPackages,revision){workIndex.values.filter{!appLocked(it.key)&&packageOf(it.key) !in blockedPackages}.mapNotNull{a->packageOf(a.key)?.let{it to a.label}}.toMap()}
        val contactResult by produceState("" to emptyList<NativeSearchSources.Contact>(),query,contactsEnabled,contactsGranted){
            val q=query
            value=q to emptyList()
            if(contactsEnabled&&contactsGranted&&q.trim().length>=2){
                delay(180)
                value=q to withContext(Dispatchers.IO){NativeSearchSources.contacts(this@HomeActivity,q)}
            }
        }
        val shortcutResult by produceState("" to emptyList<NativeSearchSources.Shortcut>(),query,shortcutsEnabled,shortcutGranted,shortcutPackages,workShortcutLabels){
            val q=query
            value=q to emptyList()
            if(shortcutsEnabled&&shortcutGranted&&q.trim().length>=2){
                delay(180)
                value=q to withContext(Dispatchers.IO){
                    val own=NativeSearchSources.shortcuts(this@HomeActivity,q,shortcutPackages,appLabels=shortcutLabels)
                    val work=workUser()?.takeIf{workAvailable}?.let{NativeSearchSources.shortcuts(this@HomeActivity,q,workShortcutLabels.keys,appLabels=workShortcutLabels,user=it)}.orEmpty()
                    own+work
                }
            }
        }
        val contacts=if(contactsEnabled&&contactsGranted&&contactResult.first==query)contactResult.second else emptyList()
        val shortcuts=if(shortcutsEnabled&&shortcutGranted&&shortcutResult.first==query)shortcutResult.second.filter{it.pkg in (if(it.work)workShortcutLabels.keys else shortcutPackages)&&SearchFilter.profile(resultFilter,it.work)} else emptyList()
        var conversionsEnabled by remember(revision){mutableStateOf(prefs.getBoolean(SearchConversions.ENABLED,true))}
        var compactApps by remember(revision){mutableStateOf(prefs.getBoolean(SearchConversions.COMPACT,false))}
        var autoKeyboard by remember(revision){mutableStateOf(prefs.getBoolean(SearchConversions.KEYBOARD,true))}
        var expandedApps by remember(query){mutableStateOf(false)}
        val conversion=remember(query,conversionsEnabled){if(conversionsEnabled)SearchConversions.convert(query) else null}
        var calculatorEnabled by remember(revision){mutableStateOf(prefs.getBoolean("search_calculator_enabled",true))}
        var actionsEnabled by remember(revision){mutableStateOf(prefs.getBoolean("search_actions_enabled",true))}
        var searchTip by remember{mutableStateOf(rawPrefs.getBoolean(TipGuide.ENABLED,true)&&!rawPrefs.getBoolean(TipGuide.SEARCH_SEEN,false))}
        val calculation=remember(query,calculatorEnabled){if(calculatorEnabled)UniversalSearch.calculate(query) else null}
        val actions=remember(query,actionsEnabled){if(actionsEnabled)UniversalSearch.matchingActions(query) else emptyList()}
        val launcherSettings=if(actionsEnabled&&query.trim().length>=3)settings.flatMap{group->group.entries.filter{SettingsSearch.starts(query,it.title)}.map{group to it}} else emptyList()
        val activeMode=SearchPresentation.mode(prefs.getString("search_mode",mode))
        var resultOrder by remember(revision){mutableStateOf(SearchOrder.sanitize(prefs.getString("search_result_order",null)))}
        val savedAi=remember(aiConfigVersion){openRouterVault.load()}
        val aiConfig=searchSessionAi?:savedAi
        val aiEnabled=aiConfig!=null
        var fileSearch by remember{mutableStateOf(false)}
        DisposableEffect(Unit){onDispose{searchSessionAi=null}}
        var aiAnswer by remember{mutableStateOf("")}
        var aiAnswerQuery by remember{mutableStateOf("")}
        var aiSources by remember{mutableStateOf(emptyList<SearchAi.Source>())}
        var aiDetails by remember{mutableStateOf("")}
        var aiWebRequested by remember{mutableStateOf(false)}
        val aiGate=remember{AiRequestGate()}
        var aiBusy by remember{mutableStateOf(false)}
        var aiConsent by remember{mutableStateOf<String?>(null)}
        fun invalidateAi(){
            aiGate.invalidate();aiConsent=null;aiAnswer="";aiSources=emptyList();aiDetails="";aiAnswerQuery=""
        }
        LaunchedEffect(aiConfigVersion){if(aiConfigVersion>0)invalidateAi()}
        val aiScope=rememberCoroutineScope()
        var expandedAnswer by remember{mutableStateOf(false)}
        var initialSearchFocus by remember{mutableStateOf(true)}
        fun requestAnswer(question:String,useWeb:Boolean){
            if(aiBusy||!aiEnabled||question.isBlank()||question!=query)return
            val ticket=aiGate.begin()?:return
            val config=aiConfig?:return
            aiConsent=null;aiBusy=true;aiAnswer="";aiSources=emptyList();aiDetails="";aiAnswerQuery=question
            aiScope.launch{
                val result=withContext(Dispatchers.IO){runCatching{SearchAi.ask(config,question,true,useWeb)}}
                aiBusy=false
                if(!aiGate.complete(ticket)||!aiEnabled||query!=question||aiAnswerQuery!=question)return@launch
                result.onSuccess{answer->
                    aiAnswer=if(useWeb&&answer.sources.isEmpty())answer.text+"\n\nNo web citations returned; verify independently." else answer.text
                    aiSources=answer.sources
                    aiDetails=SearchAi.details(answer)
                }.onFailure{aiAnswer="AI request failed. Check your OpenRouter key, model, credit limit and connection."}
            }
        }
        var directAi by remember(revision){mutableStateOf(prefs.getBoolean("search_ai_direct",false))}
        fun openAi(useWeb:Boolean){
            keyboard?.hide()
            aiWebRequested=useWeb
            if(directAi&&!useWeb)requestAnswer(query,false) else aiConsent=query
        }
        val filterOptions=SearchFilter.options(appsEnabled,contactsEnabled&&contactsGranted,shortcutsEnabled&&shortcutGranted,calculatorEnabled||conversionsEnabled||actionsEnabled,webEnabled||aiEnabled,twoHomes())
        val effectiveFilter=if(resultFilter in filterOptions&&(query.isNotBlank()||resultFilter==SearchFilter.PERSONAL||resultFilter==SearchFilter.WORK))resultFilter else "all"
        val immersive=activeMode=="immersive"
        val pullDown=activeMode==SearchPresentation.PULL_DOWN
        val reducedMotion=remember{runCatching{Settings.Global.getFloat(contentResolver,Settings.Global.ANIMATOR_DURATION_SCALE,1f)==0f}.getOrDefault(false)}
        val reveal=remember{Animatable(if(pullDown&&!reducedMotion)0f else 1f)}
        val dismiss={keyboard?.hide();close()}
        fun openWeb(){
            val current=prefs.getString(WebSearchEngine.ORIGIN_KEY,null)
            if(!prefs.getBoolean(WebSearchEngine.ENABLED_KEY,true))return
            if(!WebSearchEngine.available(current)){toast("Search server unavailable. Edit or clear it in settings.");return}
            if(current!=webOrigin){toast("Search server changed. Reopen search.");return}
            runCatching{startActivity(Intent(Intent.ACTION_VIEW,NativeSearchSources.webUri(current,query)));dismiss()}.onFailure{toast("Browser unavailable")}
        }
        if(!expandedAnswer&&!fileSearch)Dialog(onDismissRequest=dismiss,
            properties=DialogProperties(usePlatformDefaultWidth=false,dismissOnClickOutside=!immersive,decorFitsSystemWindows=!immersive)){
            Box(Modifier.fillMaxSize().then(if(immersive)Modifier.glass(androidx.compose.ui.graphics.RectangleShape,edge=false) else Modifier).safeDrawingPadding().imePadding(),contentAlignment=if(pullDown)Alignment.TopCenter else Alignment.Center){
                if(!immersive)Box(Modifier.matchParentSize().clickable(
                    interactionSource=remember{MutableInteractionSource()},indication=null,onClick=dismiss).clearAndSetSemantics{})
                val panel=if(immersive)Modifier.fillMaxSize() else Modifier.widthIn(max=560.dp).fillMaxWidth(.94f)
                    .heightIn(max=560.dp).then(if(pullDown)Modifier.graphicsLayer{
                        translationY=-(1f-reveal.value)*96.dp.toPx();alpha=reveal.value
                    }else Modifier)
                GlassWindow(fullScreen=immersive)
                val panelShape=if(immersive)androidx.compose.ui.graphics.RectangleShape else RoundedCornerShape(28.dp)
                Surface(modifier=if(immersive)panel else panel.glass(panelShape),shape=panelShape,color=Color.Transparent,contentColor=scheme.onSurface){
                Column(Modifier.fillMaxWidth().then(if(immersive)Modifier.fillMaxHeight() else Modifier).padding(horizontal=8.dp,vertical=6.dp)){
                    // A single query row in every presentation, including compact windows.
                    // Keep three 48dp targets at most: clear replaces the decorative magnifier.
                    val searchKeyboard=LocalSoftwareKeyboardController.current
                    var clearFocusRequest by remember{mutableIntStateOf(0)}
                    LauncherSearchField(query,{val next=it.take(UniversalSearch.MAX_QUERY);if(next!=query){query=next;if(next.isBlank())resultFilter="all";invalidateAi()}},
                        Modifier.fillMaxWidth().focusRequester(focus).semantics{contentDescription="Universal Search query"},
                        "Search your device",
                        {if(query.isNotEmpty())GlyphButton("Clear search","close"){
                            query="";resultFilter="all";invalidateAi()
                            // The leading Clear button is removed when query becomes empty.
                            // Request focus after that recomposition, not from its click handler.
                            clearFocusRequest++
                        }
                            else Glyph("search",scheme.onSurfaceVariant,20.dp)},
                        {GlyphButton("Close Universal Search","close",dismiss)},onSearch={
                            // Keep keyboard submission local. The web row names the destination before sending.
                            val first=matched.firstOrNull()?.takeIf{appsEnabled&&query.isNotBlank()}
                            searchKeyboard?.hide()
                            if(first!=null)onLaunch(first.entry.key)
                        },alwaysShowTrailing=true)
                    LaunchedEffect(clearFocusRequest){
                        if(clearFocusRequest>0){
                            withFrameNanos{}
                            focus.requestFocus()
                            if(autoKeyboard)searchKeyboard?.show()
                        }
                    }
                    LaunchedEffect(Unit){
                        if(pullDown&&!reducedMotion)reveal.animateTo(1f,tween(SearchPresentation.PULL_DURATION_MS,easing=FastOutSlowInEasing))
                        if(initialSearchFocus){initialSearchFocus=false;if(autoKeyboard){focus.requestFocus();searchKeyboard?.show()}}
                    }
                    // One line of choices: what to suggest before typing, what to show after it.
                    val profileChoices=listOf(SearchFilter.PERSONAL,SearchFilter.WORK).filter{it in filterOptions}
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top=4.dp),horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=Alignment.CenterVertically){
                        if(query.isBlank()){
                            if(appsEnabled)SearchDiscovery.tabs.forEach{section->SearchChoice(section,tab==section,Role.Tab){tab=section}}
                            if(appsEnabled&&profileChoices.isNotEmpty())Box(Modifier.size(1.dp,20.dp).background(scheme.outlineVariant))
                            if(appsEnabled)profileChoices.forEach{id->SearchChoice(SearchFilter.labels.getValue(id),effectiveFilter==id,Role.Button){resultFilter=if(resultFilter==id)"all" else id}}
                        }else{
                            val filters=if(resultFilters&&filterOptions.size>2)filterOptions.entries.toList() else emptyList()
                            // Files open their own search, so they stay in reach next to the first choices.
                            filters.take(2).forEach{(id,label)->SearchChoice(label,effectiveFilter==id,Role.Tab){resultFilter=id}}
                            if(LocalFileScan.validQuery(query))SearchChoice("Files",false,Role.Button,"Search local files"){keyboard?.hide();fileSearch=true}
                            filters.drop(2).forEach{(id,label)->SearchChoice(label,effectiveFilter==id,Role.Tab){resultFilter=id}}
                        }
                    }
                    BoxWithConstraints(Modifier.weight(1f,fill=immersive).fillMaxWidth()){
                    val gridColumns=SearchDiscovery.columns(maxWidth.value.toInt(),searchIconSize,LocalDensity.current.fontScale)
                    // Suggestions remain bounded; typed matches are complete unless the user selects compact mode.
                    val best=matched.firstOrNull()?.takeIf{appsEnabled&&query.isNotBlank()}
                    val displayed=if(!appsEnabled)emptyList() else if(query.isBlank())matched.take(SearchDiscovery.suggestionLimit(gridColumns))
                        else matched.drop(1).take(SearchConversions.appLimit(matched.size-1,gridColumns,true,compactApps,expandedApps))
                    LazyColumn(Modifier.fillMaxWidth().then(if(immersive)Modifier.fillMaxHeight() else Modifier)){
                        if(appsLoading&&allApps.isEmpty())item{LinearProgressIndicator(Modifier.fillMaxWidth())}
                        else if(appsLoadFailed)item{TextButton(onClick={loadApps()}){Text("Could not load apps · Retry")}}
                        if(appsEnabled&&query.isBlank()&&tab!="New/Updated"&&!historyEnabled)item{
                            Column(Modifier.fillMaxWidth().padding(8.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                                Text("Private suggestions are off",style=MaterialTheme.typography.titleSmall)
                                Text("Enable separate Universal Search suggestions. Home and drawer ranking remain local and available without system usage access or query history.",style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)
                                TextButton(onClick={if(setSearchHistory(true))historyEnabled=true}){Text("Enable local suggestions")}
                            }
                        }
                        val hasMatchingResults=(SearchFilter.allowed(effectiveFilter,"apps")&&(displayed.isNotEmpty()||best!=null))||
                            (SearchFilter.allowed(effectiveFilter,"contacts")&&contacts.isNotEmpty())||
                            (SearchFilter.allowed(effectiveFilter,"shortcuts")&&shortcuts.isNotEmpty())||
                            (SearchFilter.allowed(effectiveFilter,"extras")&&(calculation!=null||conversion!=null||actions.isNotEmpty()||launcherSettings.isNotEmpty()))||
                            (SearchFilter.allowed(effectiveFilter,"answer")&&aiAnswer.isNotBlank()&&aiAnswerQuery==query)||
                            (effectiveFilter=="online"&&(webEnabled||aiEnabled))
                        if(!hasMatchingResults&&!appsLoading&&catalogReady&&(query.isNotBlank()||(appsEnabled&&(tab=="New/Updated"||historyEnabled))))item{
                            Text(if(query.isNotBlank())"No matching results" else if(tab=="New/Updated")"No installation dates available" else "Apps appear here after you launch them",Modifier.padding(8.dp),style=MaterialTheme.typography.bodySmall)
                        }
                        // Launcher settings follow what the person has: apps, people and shortcuts come first, the web last.
                        val settingRows=launcherSettings.take(if(effectiveFilter=="extras")12 else 3)
                        val sections=SearchOrder.sections(resultOrder).filter{SearchFilter.allowed(effectiveFilter,it)}
                        val withSettings=if("extras" !in sections)sections else sections.toMutableList().apply{add(maxOf(indexOf("extras"),indexOf("apps"),indexOf("contacts"),indexOf("shortcuts"))+1,"settings")}
                        for(section in withSettings)when(section){
                            "apps"->{
                                if(best!=null)item(key="best:"+best.entry.key){SearchBestMatch(best,searchIconSize,shortcutsEnabled&&shortcutGranted){keyboard?.hide();onLaunch(best.entry.key)}}
                                if(displayed.isNotEmpty())items((displayed.size+gridColumns-1)/gridColumns){row->
                                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(2.dp)){
                                        displayed.drop(row*gridColumns).take(gridColumns).forEach{entry->
                                            key(entry.entry.key){
                                                SearchResultTile(entry,searchIconSize,Modifier.weight(1f),visible.count{it.entry.component==entry.entry.component}>1,standardBadges){
                                                    keyboard?.hide();onLaunch(entry.entry.key)
                                                }
                                            }
                                        }
                                        repeat(gridColumns-minOf(gridColumns,displayed.size-row*gridColumns)){Spacer(Modifier.weight(1f))}
                                    }
                                }
                                if(appsEnabled&&query.isNotBlank()&&compactApps&&matched.size-1>gridColumns)item{
                                    TextButton(onClick={expandedApps=!expandedApps},modifier=Modifier.fillMaxWidth()){
                                        Text(if(expandedApps)"Show fewer apps" else "Show all ${matched.size} apps")
                                    }
                                }
                            }
                            "contacts"->{
                                if(query.isNotBlank()&&contacts.isNotEmpty())item{
                                    CompactRows(contacts){contact,cell->
                                        CompactRow(contact.name,"Contact",cell,null,"person",{kind,ink,size->Glyph(kind,ink,size)}){
                                            if(NativeSearchSources.contactsGranted(this@HomeActivity)){
                                                runCatching{startActivity(Intent(Intent.ACTION_VIEW,contact.uri));dismiss()}.onFailure{toast("Contact viewer unavailable")}
                                            }
                                        }
                                    }
                                }
                            }
                            "shortcuts"->{
                                if(query.isNotBlank()&&shortcuts.isNotEmpty())item{
                                    CompactRows(shortcuts){shortcut,cell->
                                        CompactRow(shortcut.label,(if(shortcut.work)workShortcutLabels else shortcutLabels)[shortcut.pkg].orEmpty()+if(shortcut.work)" · Work" else "",cell,null,if(shortcut.work)"briefcase" else "launch",{kind,ink,size->Glyph(kind,ink,size)}){
                                            if(startSearchShortcut(shortcut))dismiss() else toast("Shortcut unavailable")
                                        }
                                    }
                                }
                            }
                            "web"->{
                                if(query.isNotBlank()&&(webEnabled||aiEnabled))item{
                                    if(webEnabled)CompactRow("Search ${WebSearchEngine.label(webOrigin)}","Web · “${query.trim()}”",Modifier.fillMaxWidth(),null,"globe",{kind,ink,size->Glyph(kind,ink,size)},::openWeb)
                                    FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(0.dp)){
                                        if(aiEnabled){
                                            FilledTonalButton(enabled=!aiBusy,onClick={openAi(false)}){Text(if(aiBusy)"Working…" else "Ask OpenRouter")}
                                            OutlinedButton(enabled=!aiBusy,onClick={openAi(true)}){Text("OpenRouter + web")}
                                            if(aiBusy&&aiAnswerQuery.isNotBlank())TextButton(onClick={invalidateAi()}){Text("Discard response")}
                                        }
                                    }
                                }
                            }
                            "answer"->{
                                if(aiEnabled&&aiAnswer.isNotBlank()&&aiAnswerQuery==query)item{
                                    Surface(shape=RoundedCornerShape(16.dp),color=scheme.surfaceContainerHigh,modifier=Modifier.fillMaxWidth()){
                                        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                                            Text("OpenRouter answer",style=MaterialTheme.typography.labelMedium,color=scheme.onSurfaceVariant)
                                            if(aiDetails.isNotBlank())Text(aiDetails,style=MaterialTheme.typography.labelSmall,color=scheme.onSurfaceVariant)
                                            Text(formatAiAnswer(aiAnswer),style=MaterialTheme.typography.bodyMedium,maxLines=6,overflow=TextOverflow.Ellipsis)
                                            TextButton(onClick={expandedAnswer=true;keyboard?.hide()}){Text("Read full answer")}
                                        }
                                    }
                                }
                            }
                            "extras"->{
                                if(query.isNotBlank()&&(calculation!=null||conversion!=null||actions.isNotEmpty()))item{
                                    SearchExtras(calculation,conversion,actions){action->keyboard?.hide();onAction(action)}
                                    if(calculation!=null&&searchTip)SearchTip({rawPrefs.edit{putBoolean(TipGuide.SEARCH_SEEN,true)};searchTip=false;query="5 miles in km"}){rawPrefs.edit{putBoolean(TipGuide.SEARCH_SEEN,true)};searchTip=false}
                                }
                            }
                            "settings"->{
                                if(query.isNotBlank()&&settingRows.isNotEmpty())item{
                                    settingRows.forEach{(group,entry)->SearchSetting(entry,if(group.scope==SettingScope.LAUNCHER||!twoHomes())"Launcher · ${group.title}" else group.scope.label){keyboard?.hide();onSetting(entry.title)}}
                                }
                            }
                        }
                    }
                    }
                }
            }
        }
    }
        if(fileSearch)LocalFileSearchPanel(query){fileSearch=false}
        if(expandedAnswer){
            Dialog(onDismissRequest={expandedAnswer=false},properties=DialogProperties(usePlatformDefaultWidth=false)){
                Surface(Modifier.fillMaxSize(),color=scheme.background){
                    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)){
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                            TextButton(onClick={expandedAnswer=false}){Text("Back")}
                            Text("OpenRouter answer",modifier=Modifier.weight(1f),style=MaterialTheme.typography.titleMedium)
                            TextButton(onClick={getSystemService(android.content.ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("AI answer",aiAnswer));toast("Answer copied")}){Text("Copy")}
                        }
                        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)){
                            Text(aiAnswerQuery,style=MaterialTheme.typography.titleLarge)
                            if(aiDetails.isNotBlank())Text(aiDetails,style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)
                            Text(formatAiAnswer(aiAnswer),style=MaterialTheme.typography.bodyLarge)
                            if(aiSources.isNotEmpty())Text("Sources",style=MaterialTheme.typography.titleMedium)
                            aiSources.forEachIndexed{index,source->
                                TextButton(onClick={
                                    if(SearchAi.safeSource(source.url))runCatching{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(source.url)))}.onFailure{toast("Browser unavailable")}
                                }){Text("${index+1}. ${source.title}")}
                            }
                        }
                    }
                }
            }
        }
        aiConsent?.let{question->
            GlassDialog(onDismissRequest={aiConsent=null},title={Text(if(aiWebRequested)"Ask with web?" else "Send to OpenRouter?")},text={
                Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
                    Surface(shape=RoundedCornerShape(12.dp),color=scheme.surfaceContainerHigh,modifier=Modifier.fillMaxWidth()){
                        Text(question,Modifier.padding(12.dp),style=MaterialTheme.typography.bodyMedium)
                    }
                    Text(if(aiWebRequested)"Your question and derived web queries may be processed by OpenRouter and its web-tool providers. Charges may apply." else "Only this question is sent. Charges may apply.",style=MaterialTheme.typography.bodySmall)
                }
            },
                confirmButton={TextButton(onClick={requestAnswer(question,aiWebRequested)}){Text("Send question")}},dismissButton={TextButton(onClick={aiConsent=null}){Text("Cancel")}})
        }
    }
    @Composable private fun SearchChoice(label:String,chosen:Boolean,kind:Role,description:String?=null,action:()->Unit){
        val scheme=MaterialTheme.colorScheme
        Box(Modifier.heightIn(min=48.dp).clip(CircleShape).clickable(onClick=action).semantics{selected=chosen;role=kind;if(description!=null)contentDescription=description},contentAlignment=Alignment.Center){
            Text(label,Modifier.clip(CircleShape).background(if(chosen)scheme.primary else scheme.surfaceContainerHigh).padding(horizontal=14.dp,vertical=8.dp),
                color=if(chosen)scheme.onPrimary else scheme.onSurface,style=MaterialTheme.typography.labelLarge,maxLines=1)
        }
    }
    /** Starts a shortcut only while its app is still visible, unlocked and in the same profile. */
    private fun startSearchShortcut(shortcut:NativeSearchSources.Shortcut):Boolean{
        val owner=(if(shortcut.work)workIndex.values.toList() else apps.filter{!it.key.startsWith("profile:")}).filter{packageOf(it.key)==shortcut.pkg}
        if(owner.none{!appLocked(it.key)}||shortcut.pkg in list("hidden").mapNotNull{packageOf(it)}||!NativeSearchSources.shortcutsGranted(this))return false
        val user=if(shortcut.work)workUser()?:return false else android.os.Process.myUserHandle()
        return runCatching{
            getSystemService(android.content.pm.LauncherApps::class.java).startShortcut(shortcut.pkg,shortcut.id,null,null,user)
            owner.singleOrNull()?.let{recordSuccessfulLaunch(it.key)}
        }.isSuccess
    }
    /** The first match, large enough to hit without looking, with what the app can do right away. */
    @Composable private fun SearchBestMatch(result:SearchApp,size:Int,shortcutsAllowed:Boolean,onLaunch:()->Unit){
        val a=result.app;val scheme=MaterialTheme.colorScheme;val work=result.entry.profile==SearchDiscovery.WORK
        val bitmap=remember(a.icon){runCatching{a.icon.toBitmap(112,112).asImageBitmap()}.getOrNull()}
        val shortcuts by produceState(emptyList<NativeSearchSources.Shortcut>(),a.key,shortcutsAllowed){
            val pkg=packageOf(a.key);val user=if(work)workUser() else if(result.entry.profile==SearchDiscovery.STANDARD)android.os.Process.myUserHandle() else null
            value=if(!shortcutsAllowed||pkg==null||user==null||appLocked(a.key))emptyList() else withContext(Dispatchers.IO){NativeSearchSources.shortcuts(this@HomeActivity,"",setOf(pkg),allowEmpty=true,user=user)}.take(4)
        }
        Column(Modifier.fillMaxWidth().padding(vertical=2.dp)){
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(scheme.surfaceContainerHigh).clickable(role=Role.Button,onClick=onLaunch)
                .semantics{contentDescription="${a.label}, ${result.entry.profile} profile"}.padding(horizontal=12.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
                Box(Modifier.requiredSize((size+6).dp),contentAlignment=Alignment.Center){
                    if(bitmap!=null)Image(bitmap,null,Modifier.requiredSize(size.dp)) else Glyph("category",scheme.onSurface)
                    NotificationBadge(badgeCount(a.key),Modifier.align(Alignment.TopEnd))
                }
                Column(Modifier.weight(1f)){
                    Text(a.label,style=MaterialTheme.typography.titleMedium,maxLines=1,overflow=TextOverflow.Ellipsis)
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
                        if(work)Glyph("briefcase",scheme.onSurfaceVariant,14.dp)
                        Text(if(appLocked(a.key))"Locked" else result.entry.profile,style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)
                    }
                }
                Glyph("launch",scheme.onSurfaceVariant,18.dp)
            }
            if(shortcuts.isNotEmpty())Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                shortcuts.forEach{shortcut->SearchChoice(shortcut.label,false,Role.Button){if(!startSearchShortcut(shortcut))toast("Shortcut unavailable")}}
            }
        }
    }
    /** A launcher setting found by name. A switch works right here; anything else opens at that setting. */
    @Composable private fun SearchSetting(entry:SettingEntry,place:String,open:()->Unit){
        val scheme=MaterialTheme.colorScheme
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(role=if(entry.checked!=null)Role.Switch else Role.Button){if(entry.checked!=null)entry.action() else open()}.heightIn(min=52.dp).padding(horizontal=8.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
            Glyph("settings",scheme.onSurfaceVariant)
            Column(Modifier.weight(1f)){Text(entry.title,style=MaterialTheme.typography.bodyLarge);Text(place,style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)}
            if(entry.checked!=null)Switch(entry.checked,onCheckedChange=null) else Glyph("forward",scheme.onSurfaceVariant,18.dp)
        }
    }
    @Composable private fun SearchResultTile(result:SearchApp,size:Int,modifier:Modifier,duplicate:Boolean,standardBadges:Boolean,onLaunch:()->Unit){
        val a=result.app
        val scheme=MaterialTheme.colorScheme
        val drawn=remember(a.icon){runCatching{a.icon.toBitmap(96,96).asImageBitmap()}.getOrNull()}
        // Keep the last good image if a refreshed icon cannot be drawn.
        var lastDrawn by remember{mutableStateOf(drawn)}
        val bitmap=drawn?:lastDrawn
        SideEffect{if(drawn!=null)lastDrawn=drawn}
        val profile=result.entry.profile
        Column(modifier.heightIn(min=48.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick=onLaunch)
            .semantics{contentDescription="${a.label}, $profile profile"}.padding(vertical=3.dp),
            horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(1.dp)){
            Box(Modifier.requiredSize((size+6).dp),contentAlignment=Alignment.Center){
                if(bitmap!=null)Image(bitmap,null,Modifier.requiredSize(size.dp)) else Glyph("category",scheme.onSurface)
                if(SearchFilter.showProfileBadge(profile,duplicate,standardBadges))Surface(modifier=Modifier.align(Alignment.TopStart),shape=CircleShape,color=if(profile==SearchDiscovery.WORK)scheme.primary else scheme.surfaceContainerHigh,
                    contentColor=if(profile==SearchDiscovery.WORK)scheme.onPrimary else scheme.onSurface,border=BorderStroke(1.dp,scheme.surface)){
                    Glyph(when(profile){SearchDiscovery.WORK->"briefcase";SearchDiscovery.STANDARD->"person";else->"profiles"},
                        if(profile==SearchDiscovery.WORK)scheme.onPrimary else scheme.onSurface,14.dp,Modifier.padding(3.dp))
                }
                NotificationBadge(badgeCount(a.key),Modifier.align(Alignment.TopEnd))
                if(appLocked(a.key))Text("🔒",Modifier.align(Alignment.BottomEnd),fontSize=12.sp)
            }
            // Measure the complete label first; wrap only at a word boundary.
            BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal=2.dp)){
                val style=MaterialTheme.typography.labelMedium
                val measurer=androidx.compose.ui.text.rememberTextMeasurer()
                val width=with(LocalDensity.current){maxWidth.roundToPx()}.coerceAtLeast(1)
                val lines=SearchDiscovery.labelLines(a.label){label->
                    !measurer.measure(label,style=style,softWrap=false,maxLines=1,
                        constraints=androidx.compose.ui.unit.Constraints(maxWidth=width)).hasVisualOverflow
                }
                Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally){
                    lines.forEach{line->Text(line,style=style,softWrap=false,maxLines=1,overflow=TextOverflow.Ellipsis,textAlign=androidx.compose.ui.text.style.TextAlign.Center,modifier=Modifier.fillMaxWidth())}
                }
            }
        }
    }
    @Composable private fun Modifier.dockSurface(radius:Dp,style:String,work:Boolean):Modifier{
        val picture=if(DockLayout.style(style)=="frosted")cardPicture("frosted",work) else null
        return sampledWallpaper(RoundedCornerShape(radius),picture).dockMaterial(radius,style,Color(getColor(R.color.gc_dark_surface)),picture!=null)
    }
    /** Translucent tint, edge highlight and dark lower layer; no wallpaper capture. */
    private fun Modifier.frostedGlass(radius:Dp):Modifier {
        val shape=RoundedCornerShape(radius)
        return clip(shape).background(Brush.verticalGradient(listOf(
            Color.White.copy(alpha=.15f),Color.White.copy(alpha=.08f),
            Color(getColor(R.color.gc_dark_surface)).copy(alpha=.32f))))
            .border(1.dp,Brush.verticalGradient(listOf(Color.White.copy(alpha=.28f),Color.White.copy(alpha=.10f))),shape)
    }
    /** GoreeCloud AI from Work first. Without a Work copy the Personal one is offered; without either there is no button. */
    private fun ecosystemAi():InstalledApp?{
        fun find(from:Collection<InstalledApp>)=from.mapNotNull{a->EcosystemApps.aiRank(packageOf(a.key).orEmpty())?.let{it to a}}.minByOrNull{it.first}?.second
        return find(if(workAvailable)workIndex.values else emptyList())?:find(apps)
    }
    @Composable private fun EditorAction(label:String,kind:String,modifier:Modifier,action:()->Unit){
        Column(modifier.fillMaxHeight().clip(RoundedCornerShape(16.dp)).clickable(role=androidx.compose.ui.semantics.Role.Button,onClick=action).heightIn(min=48.dp).padding(horizontal=2.dp,vertical=4.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(3.dp)){
            Box(Modifier.size(28.dp),contentAlignment=Alignment.Center){Glyph(kind,Color.White)}
            Text(label,color=Color.White,style=MaterialTheme.typography.labelSmall,minLines=2,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
    @Composable private fun GlyphButton(label:String,kind:String,action:()->Unit){
        IconButton(onClick=action,modifier=Modifier.semantics{contentDescription=label}){Glyph(kind,MaterialTheme.colorScheme.onSurface)}
    }
    @Composable private fun Glyph(kind:String,tint:Color,size:Dp=23.dp,modifier:Modifier=Modifier){
        if(kind=="goreecloud-ai"){Icon(androidx.compose.ui.res.painterResource(R.drawable.ic_goreecloud_ai),null,tint=tint,modifier=modifier.size(size));return}
        val vector=remember(kind){ImageVector.Builder(kind,24.dp,24.dp,24f,24f).apply{
            val outline=LauncherGlyphs.paths[kind]
            if(outline!=null)addPath(androidx.compose.ui.graphics.vector.addPathNodes(outline),stroke=SolidColor(Color.Black),strokeLineWidth=1.8f,strokeLineCap=StrokeCap.Round,strokeLineJoin=StrokeJoin.Round)
            else path(fill=null,stroke=SolidColor(Color.Black),strokeLineWidth=1.8f,strokeLineCap=StrokeCap.Round,strokeLineJoin=StrokeJoin.Round){
                when(kind){
                     "home"->{moveTo(3f,11f);lineTo(12f,3f);lineTo(21f,11f);moveTo(5f,10f);lineTo(5f,21f);lineTo(10f,21f);lineTo(10f,15f);lineTo(14f,15f);lineTo(14f,21f);lineTo(19f,21f);lineTo(19f,10f)}
                    "folder"->{moveTo(3f,6f);lineTo(9f,6f);lineTo(11f,9f);lineTo(21f,9f);lineTo(21f,20f);lineTo(3f,20f);close()}
                    "notification"->{moveTo(4f,17f);lineTo(7f,13f);lineTo(7f,8f);curveTo(7f,2f,17f,2f,17f,8f);lineTo(17f,13f);lineTo(20f,17f);close();moveTo(10f,20f);lineTo(14f,20f)}
                    "shield"->{moveTo(12f,3f);lineTo(20f,6f);lineTo(20f,12f);curveTo(20f,16f,16f,20f,12f,22f);curveTo(8f,20f,4f,16f,4f,12f);lineTo(4f,6f);close();moveTo(8f,12f);lineTo(11f,15f);lineTo(16f,9f)}
                    "star"->{moveTo(12f,3f);lineTo(14.8f,9f);lineTo(21.5f,9.8f);lineTo(16.6f,14.5f);lineTo(18f,21f);lineTo(12f,17.5f);lineTo(6f,21f);lineTo(7.4f,14.5f);lineTo(2.5f,9.8f);lineTo(9.2f,9f);close()}
                    "plus"->{moveTo(12f,5f);lineTo(12f,19f);moveTo(5f,12f);lineTo(19f,12f)}
                    "up"->{moveTo(5f,15f);lineTo(12f,8f);lineTo(19f,15f)}
                    "down"->{moveTo(5f,9f);lineTo(12f,16f);lineTo(19f,9f)}
                    "launch"->{moveTo(13f,4f);lineTo(20f,4f);lineTo(20f,11f);moveTo(20f,4f);lineTo(10f,14f);moveTo(10f,5f);lineTo(4f,5f);lineTo(4f,20f);lineTo(19f,20f);lineTo(19f,14f)}
                    "forward"->{moveTo(9f,5f);lineTo(16f,12f);lineTo(9f,19f)}
                    "trash"->{moveTo(4f,7f);lineTo(20f,7f);moveTo(9f,4f);lineTo(15f,4f);moveTo(6f,7f);lineTo(7f,20f);lineTo(17f,20f);lineTo(18f,7f);moveTo(10f,10f);lineTo(10f,17f);moveTo(14f,10f);lineTo(14f,17f)}
                    "wallpaper"->{moveTo(3f,4f);lineTo(21f,4f);lineTo(21f,20f);lineTo(3f,20f);close();moveTo(3f,16f);lineTo(9f,10f);lineTo(15f,16f);lineTo(18f,13f);lineTo(21f,16f)}
                    "more"->{moveTo(5f,12f);lineTo(5.1f,12f);moveTo(12f,12f);lineTo(12.1f,12f);moveTo(19f,12f);lineTo(19.1f,12f)}
                    "sort"->{moveTo(4f,6f);lineTo(20f,6f);moveTo(4f,12f);lineTo(15f,12f);moveTo(4f,18f);lineTo(10f,18f)}
                    "category"->{moveTo(4f,4f);lineTo(10f,4f);lineTo(10f,10f);lineTo(4f,10f);close();moveTo(14f,4f);lineTo(20f,4f);lineTo(20f,10f);lineTo(14f,10f);close();moveTo(4f,14f);lineTo(10f,14f);lineTo(10f,20f);lineTo(4f,20f);close();moveTo(14f,14f);lineTo(20f,14f);lineTo(20f,20f);lineTo(14f,20f);close()}
                    "widgets"->{moveTo(3f,4f);lineTo(11f,4f);lineTo(11f,12f);lineTo(3f,12f);close();moveTo(14f,4f);lineTo(21f,4f);lineTo(21f,20f);lineTo(14f,20f);close();moveTo(3f,15f);lineTo(11f,15f);lineTo(11f,20f);lineTo(3f,20f);close()}
                    "search"->{moveTo(17f,10f);arcTo(7f,7f,0f,true,true,3f,10f);arcTo(7f,7f,0f,true,true,17f,10f);moveTo(15f,15f);lineTo(21f,21f)}
                    "settings"->{moveTo(4f,6f);lineTo(20f,6f);moveTo(8f,3f);lineTo(8f,9f);moveTo(4f,12f);lineTo(20f,12f);moveTo(16f,9f);lineTo(16f,15f);moveTo(4f,18f);lineTo(20f,18f);moveTo(11f,15f);lineTo(11f,21f)}
                    "close"->{moveTo(6f,6f);lineTo(18f,18f);moveTo(18f,6f);lineTo(6f,18f)}
                    "minus"->{moveTo(5f,12f);lineTo(19f,12f)}
                    "pin"->{moveTo(9f,3f);lineTo(15f,3f);lineTo(15f,9f);lineTo(19f,13f);lineTo(5f,13f);lineTo(9f,9f);close();moveTo(12f,13f);lineTo(12f,21f)}
                    "move"->{moveTo(3f,12f);lineTo(21f,12f);moveTo(7f,8f);lineTo(3f,12f);lineTo(7f,16f);moveTo(17f,8f);lineTo(21f,12f);lineTo(17f,16f)}
                    "edit"->{moveTo(4f,16f);lineTo(16f,4f);lineTo(20f,8f);lineTo(8f,20f);lineTo(4f,20f);close();moveTo(13f,7f);lineTo(17f,11f)}
                    "eye-off"->{moveTo(3f,3f);lineTo(21f,21f);moveTo(3f,12f);curveTo(7f,5f,17f,5f,21f,12f);curveTo(20f,14f,19f,15f,17f,16f);moveTo(13f,19f);curveTo(8f,19f,5f,16f,3f,12f)}
                    "person"->{moveTo(12f,3f);arcTo(4f,4f,0f,true,true,12f,11f);arcTo(4f,4f,0f,true,true,12f,3f);moveTo(4f,21f);lineTo(4f,18f);curveTo(4f,12f,20f,12f,20f,18f);lineTo(20f,21f)}
                    "briefcase"->{moveTo(3f,7f);lineTo(21f,7f);lineTo(21f,21f);lineTo(3f,21f);close();moveTo(8f,7f);lineTo(8f,3f);lineTo(16f,3f);lineTo(16f,7f);moveTo(3f,13f);lineTo(21f,13f);moveTo(12f,12f);lineTo(12f,15f)}
                    "profiles"->{moveTo(9f,3f);arcTo(3f,3f,0f,true,true,9f,9f);arcTo(3f,3f,0f,true,true,9f,3f);moveTo(2f,20f);lineTo(2f,17f);curveTo(2f,11f,16f,11f,16f,17f);lineTo(16f,20f);moveTo(16f,4f);curveTo(22f,4f,22f,11f,16f,11f);moveTo(18f,13f);curveTo(22f,14f,23f,16f,23f,20f)}
                    "info"->{moveTo(12f,3f);arcTo(9f,9f,0f,true,true,12f,21f);arcTo(9f,9f,0f,true,true,12f,3f);moveTo(12f,10f);lineTo(12f,17f);moveTo(12f,7f);lineTo(12.1f,7f)}
                    else->{moveTo(15f,5f);lineTo(8f,12f);lineTo(15f,19f)}
                }
            }
        }.build()}
        Icon(vector,null,tint=tint,modifier=modifier.size(size))
    }
    @Composable private fun AppContextMenu(a:InstalledApp?,anchor:Rect?,close:()->Unit,options:List<Pair<String,()->Unit>>,holding:Boolean,header:String?=null,folder:Boolean=false,note:String?=null,headerGlyph:String="folder"){
        val pkg=a?.key?.let{packageOf(it)}
        val menuTitle=if(folder)"Folder shortcuts" else "App shortcuts"
        val allowed=if(pkg!=null&&a!=null&&!PinnedShortcuts.isPin(a.key)&&!a.key.startsWith("profile:")&&!appLocked(a.key)&&pkg !in list("hidden").mapNotNull{packageOf(it)})setOf(pkg) else emptySet()
        // Wait briefly for local shortcuts so the anchored panel opens at its final size.
        val nativeActions by produceState<List<NativeSearchSources.Shortcut>?>(if(allowed.isEmpty())emptyList() else null,allowed,revision){
            if(allowed.isEmpty()){value=emptyList();return@produceState}
            kotlinx.coroutines.coroutineScope{
                val load=async(Dispatchers.IO){NativeSearchSources.shortcuts(this@HomeActivity,"",allowed,allowEmpty=true,icons=true)}
                value=withTimeoutOrNull(250L){load.await()}?:emptyList()
                value=load.await()
            }
        }
        val gapPx=with(LocalDensity.current){10.dp.roundToPx()}
        val entrance=remember{Animatable(0f)}
        LaunchedEffect(nativeActions!=null){if(nativeActions!=null)entrance.animateTo(1f,tween(170))}
        BackHandler(enabled=!holding,onBack=close)
        // Do not intercept the original drag-capable press; dismiss outside only after release.
        Box(Modifier.fillMaxSize().graphicsLayer{alpha=entrance.value}.background(Color.Black.copy(alpha=.16f)).then(if(holding)Modifier else Modifier.clickable(
            interactionSource=remember{MutableInteractionSource()},indication=null,onClick=close)).clearAndSetSemantics{})
        GlassTheme{BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().imePadding()){
            val tiers=options.groupBy{LauncherPresentation.menuTier(it.first,folder)}
            val menuHeight=LauncherPresentation.menuMaxHeightDp(maxHeight.value).dp
            var more by remember{mutableStateOf(false)}
            val item={entry:Pair<String,()->Unit>->MenuItem(entry.first,run=entry.second)}
            val extra=tiers[LauncherPresentation.MenuTier.MORE].orEmpty()
            val tiles=(tiers[LauncherPresentation.MenuTier.QUICK].orEmpty()+tiers[LauncherPresentation.MenuTier.MAIN].orEmpty()+if(more)extra else emptyList()).map(item)
            // Keep the first width while more actions appear below.
            val firstCount=remember{tiles.size}
            val tileColumns=LauncherPresentation.menuColumns(firstCount,LocalDensity.current.fontScale)
            val glyph:MenuGlyph={kind,ink,size->Glyph(kind,ink,size)}
            val content:@Composable ()->Unit={
                val scheme=MaterialTheme.colorScheme
                Surface(shape=RoundedCornerShape(24.dp),color=Color.Transparent,contentColor=scheme.onSurface,
                    modifier=Modifier.width(LauncherPresentation.menuWidthDp(tileColumns,maxWidth.value).dp).heightIn(max=menuHeight).graphicsLayer{alpha=entrance.value;scaleX=.95f+.05f*entrance.value;scaleY=.95f+.05f*entrance.value}
                        .semantics{paneTitle=menuTitle;isTraversalGroup=true}.glass(RoundedCornerShape(24.dp))){
                    Column(Modifier.padding(start=8.dp,end=8.dp,top=2.dp,bottom=6.dp)){
                        // Keep the close target outside the clipped scrolling viewport.
                        Row(Modifier.fillMaxWidth().zIndex(1f).padding(start=6.dp),verticalAlignment=Alignment.CenterVertically){
                            val bitmap=remember(a?.icon){runCatching{a?.icon?.toBitmap(128,128)?.asImageBitmap()}.getOrNull()}
                            if(bitmap!=null)Image(bitmap,null,Modifier.size(28.dp).clip(RoundedCornerShape(9.dp)))
                            else if(folder)Glyph(headerGlyph,scheme.primary,22.dp)
                            Text(header?:a?.label?:"Unavailable app",style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.SemiBold,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f).padding(start=10.dp))
                            if(extra.isNotEmpty()&&!more)IconButton(onClick={more=true},modifier=Modifier.size(48.dp).semantics{contentDescription=if(folder)"More folder options" else "More move options"}){Glyph("more",scheme.onSurfaceVariant,20.dp)}
                            IconButton(onClick=close,modifier=Modifier.size(48.dp).semantics{contentDescription=if(folder)"Close folder shortcuts" else "Close app shortcuts"}){Glyph("close",scheme.onSurfaceVariant,20.dp)}
                        }
                        Column(Modifier.weight(1f,fill=false).fillMaxWidth().clipToBounds().semantics{contentDescription="App shortcut actions"}.verticalScroll(rememberScrollState())){
                            val shortcuts=nativeActions.orEmpty().filter{it.pkg in allowed}.take(4)
                            if(shortcuts.isNotEmpty())CompactRows(shortcuts){shortcut,cell->
                                val icon=remember(shortcut.icon){runCatching{shortcut.icon?.toBitmap(96,96)?.asImageBitmap()}.getOrNull()}
                                CompactRow(shortcut.label,null,cell,icon,"launch",glyph){
                                    if(a!=null&&shortcut.pkg==packageOf(a.key)&&!appLocked(a.key)&&shortcut.pkg !in list("hidden").mapNotNull{packageOf(it)}&&NativeSearchSources.shortcutsGranted(this@HomeActivity)){
                                        runCatching{getSystemService(android.content.pm.LauncherApps::class.java).startShortcut(shortcut.pkg,shortcut.id,null,null,android.os.Process.myUserHandle());recordSuccessfulLaunch(a.key);close()}.onFailure{toast("Shortcut unavailable")}
                                    }else toast("Shortcut unavailable")
                                }
                            }
                            MenuTiles(tiles,tileColumns,glyph)
                            if(note!=null)Text(note,style=MaterialTheme.typography.labelSmall,color=scheme.onSurfaceVariant,modifier=Modifier.padding(horizontal=6.dp,vertical=2.dp))
                        }
                    }
                }
            }
            var origin by remember{mutableStateOf<androidx.compose.ui.geometry.Offset?>(null)}
            Layout(content=content,modifier=Modifier.fillMaxSize().onGloballyPositioned{origin=it.positionInWindow()}){measurables,constraints->
                val child=measurables.single().measure(constraints.copy(minWidth=0,minHeight=0))
                val w=constraints.maxWidth;val h=constraints.maxHeight
                val offset=origin
                val (x,y)=LauncherPresentation.menuPosition(w,h,child.width,child.height,gapPx,
                    offset?.let{anchor?.center?.x?.minus(it.x)?.toInt()},
                    offset?.let{anchor?.top?.minus(it.y)?.toInt()},
                    offset?.let{anchor?.bottom?.minus(it.y)?.toInt()})
                layout(w,h){if(offset!=null&&nativeActions!=null)child.place(x,y)}
            }
        }}
    }
    @Composable private fun PinDialog(request:PinRequest){
        val pkg=packageOf(request.key)?:return
        val scheme=glassScheme()
        var pin by remember{mutableStateOf("")}
        var confirmation by remember{mutableStateOf("")}
        var error by remember{mutableStateOf("")}
        var busy by remember{mutableStateOf(false)}
        val scope=rememberCoroutineScope()
        val creating=request.mode=="lock"
        Dialog(onDismissRequest={if(!busy)pinRequest=null},properties=DialogProperties(dismissOnClickOutside=false)){
            val secure=androidx.compose.ui.platform.LocalView.current.parent as? androidx.compose.ui.window.DialogWindowProvider
            SideEffect{secure?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)}
            GlassTheme{GlassWindow();Surface(shape=RoundedCornerShape(24.dp),color=Color.Transparent,contentColor=scheme.onSurface,modifier=Modifier.glass(RoundedCornerShape(24.dp))){
                Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                    Text(when(request.mode){"lock"->"Lock app";"unlock"->"Unlock app";else->"Enter app PIN"},style=MaterialTheme.typography.titleLarge)
                    Text(app(request.key)?.label?:rescueApps?.firstOrNull{it.key==request.key}?.label?:"Application")
                    Text(if(creating)"Choose a 4–6 digit PIN. Locks launcher launches only; other Android entry points can bypass it." else if(request.mode=="unlock")"Enter the PIN to remove this launcher lock." else "Enter the PIN to open this app once.")
                    OutlinedTextField(pin,{pin=it.filter{c->c in '0'..'9'}.take(6)},label={Text("PIN")},singleLine=true,
                        visualTransformation=androidx.compose.ui.text.input.PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=androidx.compose.ui.text.input.KeyboardType.NumberPassword),enabled=!busy)
                    if(creating)OutlinedTextField(confirmation,{confirmation=it.filter{c->c in '0'..'9'}.take(6)},label={Text("Confirm PIN")},singleLine=true,
                        visualTransformation=androidx.compose.ui.text.input.PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=androidx.compose.ui.text.input.KeyboardType.NumberPassword),enabled=!busy)
                    if(error.isNotEmpty())Text(error,color=scheme.error)
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End){
                        TextButton(enabled=!busy,onClick={pinRequest=null}){Text("Cancel")}
                        Button(enabled=!busy&&AppPinStore.validPin(pin)&&(!creating||pin==confirmation),onClick={
                            val submitted=pin;pin="";confirmation="";busy=true
                            scope.launch{
                                val ok=withContext(Dispatchers.IO){if(creating)pinStore.lock(pkg,submitted)else pinStore.verify(pkg,submitted,request.mode=="unlock")}
                                busy=false
                                if(ok){pinRequest=null;revision++;if(request.mode=="launch"){if(homeOpen)launchVerified(request.key) else rescueLaunch(request.key)}}
                                else error=if(pinStore.remaining(pkg)>0)"Too many attempts. Try again in 60 seconds." else "PIN incorrect or secure storage unavailable."
                            }
                        }){Text(if(creating)"Lock" else if(request.mode=="unlock")"Unlock" else "Open")}
                    }
                }
            }
            }
        }
    }
    @Composable private fun iconHoldModifier(click:()->Unit,long:()->Unit,deferMenu:Boolean=false):Modifier{
        val tap by rememberUpdatedState(click)
        val menu by rememberUpdatedState(long)
        return Modifier.pointerInput(deferMenu){
            awaitEachGesture{
                val down=awaitFirstDown(requireUnconsumed=false)
                val hold=awaitLongPressOrCancellation(down.id)
                if(hold==null){
                    if(!down.isConsumed){
                        val e=currentEvent.changes.firstOrNull{it.id==down.id}
                        if(e!=null&&!e.pressed&&!e.isConsumed&&(e.position-down.position).getDistance()<=viewConfiguration.touchSlop)tap()
                    }
                }else{
                    window.decorView.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                    if(deferMenu){
                        // Member drag is captured by Activity only after deliberate movement.
                        // A canceled original stream must never open a popup or launch an app.
                        waitForUpOrCancellation()?.let{it.consume();menu()}
                    }else{
                        beginHold()
                        menu()
                        waitForUpOrCancellation()?.consume()
                    }
                }
            }
        }
    }
    @OptIn(ExperimentalFoundationApi::class)
    @Composable private fun AppTile(a:InstalledApp,size:Int,labels:Boolean,fg:Color,click:()->Unit,long:()->Unit,modifier:Modifier=Modifier,editing:Boolean=false,dock:Boolean=false,tileHeight:androidx.compose.ui.unit.Dp=88.dp,stableHome:Boolean=false,fixedDrawerIcon:Boolean=false,dragOrigin:String?=null,profile:String?=null,folderLabel:Boolean=false) {
        val icon=remember(a.icon){runCatching{a.icon.toBitmap(96,96).asImageBitmap()}.getOrNull()}
        val registration=dragOrigin?.let{"$it:${a.key}"}
        if(registration!=null)DisposableEffect(registration){onDispose{dragTargets.remove(registration)}}
        val dip=remember{Animatable(HomeMotion.TAP_MS)};val back=remember{Animatable(HomeMotion.TAP_MS)}
        val spot=remember{arrayOfNulls<Rect>(1)};val motion=rememberCoroutineScope()
        // The dip never delays the app: both begin with the tap.
        val press={
            if(iconsMove&&!editing){
                tappedIcon=spot[0]?.let{a.key to it}
                motion.launch{dip.snapTo(0f);dip.animateTo(HomeMotion.TAP_MS,tween(HomeMotion.TAP_MS.toInt(),easing=LinearEasing))}
                motion.launch{
                    val left=withTimeoutOrNull(2_500){lifecycle.currentStateFlow.first{!it.isAtLeast(Lifecycle.State.RESUMED)}}?:return@launch
                    if(left==Lifecycle.State.DESTROYED)return@launch
                    lifecycle.currentStateFlow.first{it.isAtLeast(Lifecycle.State.RESUMED)}
                    back.snapTo(0f);back.animateTo(HomeMotion.TAP_MS,tween(HomeMotion.TAP_MS.toInt(),easing=LinearEasing))
                }
            }
            click()
        }
        val water=Modifier.onGloballyPositioned{spot[0]=it.boundsInWindow()}.rings({HomeMotion.ring(dip.value,50f,950f)}).rings({HomeMotion.ring(back.value,0f,700f)},36f).drawWithContent{
            val p=HomeMotion.dip(dip.value)
            val down=p.y.dp.toPx()
            if(p==HomeMotion.REST)drawContent() else withTransform({translate(0f,down);scale(p.scale,p.scale)}){this@drawWithContent.drawContent()}
        }
        val interaction=if(dragOrigin!=null)Modifier.onGloballyPositioned{
            if(registration!=null)dragTargets[registration]=DragTarget(a.key,dragOrigin,it.boundsInWindow())
        }.then(iconHoldModifier(press,long,deferMenu=dragOrigin.startsWith("member:"))).semantics{onClick{press();true};onLongClick{long();true}}
            else if(editing) Modifier.clickable(onClick=click) else Modifier.combinedClickable(onClick=press,onLongClick=long)
        Column(modifier.height(if(dock)DockLayout.tileHeight(labels).dp else tileHeight).fillMaxWidth().then(interaction).semantics{contentDescription=if(profile==null)a.label else "${a.label}, $profile profile"},horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
            if(icon!=null)Box(water){Image(icon,null,(if(fixedDrawerIcon)Modifier.requiredSize(size.dp) else Modifier.size(if(stableHome)size.dp else size.dp.coerceAtMost((tileHeight-(if(labels)20.dp else 4.dp)).coerceAtLeast(28.dp)))));if(profile!=null||prefs.getBoolean("search_standard_badges",false))Surface(modifier=Modifier.align(Alignment.BottomEnd),shape=CircleShape,color=MaterialTheme.colorScheme.primary){
                Glyph(when(profile){SearchDiscovery.WORK->"briefcase";null->"person";else->"profiles"},MaterialTheme.colorScheme.onPrimary,12.dp,Modifier.padding(3.dp))
            };NotificationBadge(badgeCount(a.key),Modifier.align(Alignment.TopEnd));if(appLocked(a.key))Text("🔒",Modifier.align(if(profile==null)Alignment.BottomEnd else Alignment.TopStart),fontSize=12.sp)} else Box{Text(a.label.take(1),color=fg,fontSize=24.sp);NotificationBadge(badgeCount(a.key),Modifier.align(Alignment.TopEnd))}
            if(labels){
                if(fixedDrawerIcon)Text(a.label,color=fg,fontSize=12.sp,lineHeight=16.sp,minLines=2,maxLines=2,
                    modifier=Modifier.fillMaxWidth().padding(horizontal=2.dp),
                    textAlign=androidx.compose.ui.text.style.TextAlign.Center,overflow=TextOverflow.Ellipsis,
                    style=LocalTextStyle.current.copy(shadow=if(fg==Color.White||stableHome&&!fixedDrawerIcon)
                        androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha=.75f),androidx.compose.ui.geometry.Offset(0f,1f),3f) else null))
                else if(folderLabel)Text(a.label,color=fg,fontSize=12.sp,lineHeight=16.sp,minLines=2,maxLines=2,
                    // Five names fit beside each other without breaking a word such as GoreeCloud.
                    modifier=Modifier.fillMaxWidth().padding(start=1.dp,end=1.dp,top=4.dp),letterSpacing=0.sp,
                    textAlign=androidx.compose.ui.text.style.TextAlign.Center,overflow=TextOverflow.Ellipsis)
                else Text(a.label,color=fg,fontSize=12.sp,letterSpacing=0.sp,maxLines=1,overflow=TextOverflow.Ellipsis,
                    style=LocalTextStyle.current.copy(shadow=if(stableHome)
                        HOME_TEXT_SHADOW else null))
            }
        }
    }
    private fun saveFolderSurface(tone:String,opacity:Int):Boolean{
        if(tone !in FolderPreferences.tones||opacity !in FolderPreferences.opacityRange)return false
        if(!prefs.edit().putString("folder_tone",tone).putInt(FolderPreferences.OPACITY,opacity).commit()){
            toast("Could not save folder surface");return false
        }
        revision++;return true
    }
    @Composable private fun FolderPreview(members:List<String>){
        observeSettings()
        val settings=FolderPreferences.from(prefs.all)
        val entries=orderedFolderMembers(members).mapNotNull(::app)
        val shape=when(settings.shape){"circle"->CircleShape;"square"->RoundedCornerShape(4.dp);else->MaterialTheme.shapes.medium}
        val material=folderMaterial(settings,MaterialTheme.colorScheme).closed(settings.tone)
        val ink=material.ink
        @Composable fun icon(a:InstalledApp,size:Int,modifier:Modifier=Modifier){
            val image=remember(a.icon){runCatching{a.icon.toBitmap(64,64).asImageBitmap()}.getOrNull()}
            if(image!=null)Image(image,null,modifier.size(size.dp)) else Text(a.label.take(1),modifier=modifier,color=ink)
        }
        Surface(shape=shape,color=Color.Transparent,contentColor=ink,modifier=Modifier.size(48.dp).folderMaterial(shape,material)){
            Box(contentAlignment=Alignment.Center){
                if(entries.isEmpty()||settings.preview=="symbol")Text("▦",fontSize=24.sp)
                else when(settings.preview){
                    "first"->icon(entries.first(),40)
                    "stack"->entries.take(3).reversed().forEachIndexed{i,a->icon(a,30,Modifier.offset(x=(i*5-5).dp,y=(5-i*5).dp))}
                    else->Column(verticalArrangement=Arrangement.spacedBy(2.dp)){
                        entries.take(4).chunked(2).forEach{row->Row(horizontalArrangement=Arrangement.spacedBy(2.dp)){row.forEach{icon(it,17)}}}
                    }
                }
            }
        }
    }
    @Composable private fun EditorPreviewPage(name:String,isDefault:Boolean,active:Boolean,count:Int,index:Int,grid:HomeGrid.Page,tiles:List<String?>,workApps:Map<String,SearchApp>,showDock:Boolean,dockStyle:String,dockSlots:Int,delete:()->Unit){
        observeSettings()
        Column(Modifier.padding(12.dp).fillMaxSize(),horizontalAlignment=Alignment.CenterHorizontally){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f)){
                    Text(name,color=Color.White,style=MaterialTheme.typography.titleSmall,maxLines=1,overflow=TextOverflow.Ellipsis)
                    if(isDefault)Text("Default home",color=Color.White.copy(alpha=.86f),style=MaterialTheme.typography.labelSmall)
                }
                if(twoHomes())Glyph(if(isWorkPage(index))"briefcase" else "person",Color.White,20.dp)
                else if(active){
                    val canDelete=count>1&&widgetIds(index).all{it<0}
                    IconButton(enabled=canDelete,onClick=delete,
                        modifier=Modifier.semantics{contentDescription="Delete page"}){Glyph("trash",Color.White.copy(alpha=if(canDelete)1f else .35f))}
                }
            }
            EditorPreviewGrid(index,grid,tiles,workApps,Modifier.weight(1f).fillMaxWidth().padding(vertical=4.dp))
            if(showDock){
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth().dockSurface(16.dp,dockStyle,isWorkPage(index)).height(LauncherPresentation.PREVIEW_DOCK_DP.dp).padding(horizontal=6.dp,vertical=3.dp),horizontalArrangement=Arrangement.spacedBy(5.dp),verticalAlignment=Alignment.CenterVertically){
                    repeat(dockSlots){slot->val a=dockShown().getOrNull(slot)?.let(::app);val bitmap=remember(a?.icon){runCatching{a?.icon?.toBitmap(48,48)?.asImageBitmap()}.getOrNull()}
                        Box(Modifier.weight(1f).fillMaxHeight(),contentAlignment=Alignment.Center){if(bitmap!=null)Image(bitmap,null,Modifier.size(23.dp))}
                    }
                }
            }

        }
    }
    private fun gapName(gap:Int)=if(gap>=HomeLayout.gapRange.last)"full" else "$gap dp"
    @Composable private fun HomeSpacingDialog(close:()->Unit){
        observeSettings()
        @Composable fun Choice(title:String,key:String,default:Int,current:Int,full:String){
            var gap by remember(current){mutableFloatStateOf(current.toFloat())}
            fun save(value:Int){prefs.edit{putInt(key,value)};revision++}
            Column{
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                    Column(Modifier.weight(1f)){Text(title,style=MaterialTheme.typography.titleSmall);Text(if(gap.toInt()>=HomeLayout.gapRange.last)full else "${gap.toInt()} dp",style=MaterialTheme.typography.bodySmall)}
                    if(gap.toInt()!=default)TextButton(onClick={save(default)}){Text("Default")}
                }
                Slider(gap,{gap=it},Modifier.semantics{contentDescription=title},valueRange=HomeLayout.gapRange.first.toFloat()..HomeLayout.gapRange.last.toFloat(),steps=(HomeLayout.gapRange.last-HomeLayout.gapRange.first)/2-1,onValueChangeFinished={save(gap.toInt())})
            }
        }
        GlassDialog(onDismissRequest=close,title={Text("Home spacing")},text={Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
            Choice("Up and down",HomeLayout.ROW_GAP_KEY,HomeLayout.DEFAULT_ROW_GAP,homeRowGap(),"Full height")
            Choice("Side to side",HomeLayout.GAP_KEY,HomeLayout.DEFAULT_GAP,homeGap(),"Full width")
            Text("Icons keep their places in the grid.",style=MaterialTheme.typography.bodySmall)
        }},confirmButton={TextButton(onClick=close){Text("Done")}})
    }
    /** Each home has its own set. Choosing one never changes the Android wallpaper. */
    @Composable private fun WallpaperPage(preview:Int,show:(Int)->Unit,close:()->Unit){
        observeSettings()
        val scheme=MaterialTheme.colorScheme;val two=twoHomes()
        var work by remember{mutableStateOf(isWorkPage(activePage()))}
        val raw=rawPrefs.all;val current=HomeWallpaper.choice(raw,work);val indices=WallpaperCollection.forProfile(work)
        Column(Modifier.fillMaxSize()){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                GlyphButton("Back","back"){if(preview>=0)show(-1) else close()}
                Column(Modifier.weight(1f)){Text("Wallpapers",style=MaterialTheme.typography.headlineSmall);Text((if(two)(if(work)"Work" else "Personal")+" · " else "")+"${indices.size} originals",style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)}
            }
            if(preview<0){
                if(two)Row(Modifier.fillMaxWidth().padding(vertical=4.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    for(value in listOf(false,true))FilterChip(selected=work==value,onClick={work=value},label={Text(if(value)"Work" else "Personal")},leadingIcon={Glyph(if(value)"briefcase" else "person",scheme.onSurface,18.dp)})
                }
                val grid=rememberLazyGridState()
                LaunchedEffect(work){grid.scrollToItem(0)}
                LazyVerticalGrid(GridCells.Fixed(2),Modifier.weight(1f),state=grid,horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(vertical=10.dp)){
                    fun pick(){
                        wallpaperPhotoWork=work
                        runCatching{wallpaperPicker.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))}.onFailure{toast("Photo picker unavailable")}
                    }
                    val photo=current==HomeWallpaper.PHOTO;val wide:(androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope.()->GridItemSpan)?=if(photo){{GridItemSpan(maxLineSpan)}} else null
                    item(key="photo",span=wide){if(photo)PhotoInUse(work,{lifecycleScope.launch{if(!placePhoto(work,false))toast("Could not open that photo")}},{pick()}) else WallpaperOption("Your photo","photo",false){pick()}}
                    item(key="android",span=wide){WallpaperOption("Android wallpaper","device",current==HomeWallpaper.ANDROID){useWallpaper(HomeWallpaper.ANDROID,work)}}
                    items(indices.size,key={indices[it]}){position->
                        val i=indices[position];val name=WallpaperCollection.designs[i].name
                        val image by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null,i){value=withContext(Dispatchers.Default){WallpaperCollection.load(this@HomeActivity,i,320,704).asImageBitmap()}}
                        Box(Modifier.fillMaxWidth().aspectRatio(.62f).clip(RoundedCornerShape(24.dp)).background(scheme.surfaceContainerHigh).then(if(current==name)Modifier.border(3.dp,scheme.primary,RoundedCornerShape(24.dp)) else Modifier).clickable{show(i)}){
                            image?.let{Image(it,name,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)}
                            Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent,Color.Black.copy(alpha=.62f)))).padding(start=14.dp,end=14.dp,top=26.dp,bottom=12.dp)){
                                Text(if(current==name)"$name · in use" else name,color=Color.White,style=MaterialTheme.typography.titleSmall,maxLines=1,overflow=TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                var dim by remember(work){mutableFloatStateOf(HomeWallpaper.dim(raw,work)*100)}
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    Text("Dimming ${dim.toInt()}%",style=MaterialTheme.typography.labelLarge)
                    Slider(dim,{dim=it},Modifier.weight(1f).semantics{contentDescription="Wallpaper dimming"},valueRange=0f..HomeWallpaper.dimRange.last.toFloat(),onValueChangeFinished={rawPrefs.edit{putInt(HomeWallpaper.dimKey(work),dim.toInt())};revision++})
                }
            }else{
                val name=WallpaperCollection.designs[preview].name
                val image by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null,preview){value=withContext(Dispatchers.Default){WallpaperCollection.load(this@HomeActivity,preview,540,1188).asImageBitmap()}}
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(vertical=10.dp),contentAlignment=Alignment.Center){
                    val ratio=540f/1188f;val width=minOf(maxWidth,maxHeight*ratio)
                    if(width>0.dp)Surface(Modifier.width(width).aspectRatio(ratio),shape=RoundedCornerShape(26.dp),color=scheme.surfaceContainerHigh){image?.let{Image(it,name,Modifier.fillMaxSize(),contentScale=ContentScale.Fit)}}
                }
                Text(name,style=MaterialTheme.typography.titleLarge,modifier=Modifier.padding(vertical=8.dp))
                Button(onClick={useWallpaper(name,work);show(-1)},modifier=Modifier.fillMaxWidth()){Text(if(!two)"Use on Home" else if(work)"Use for Work" else "Use for Personal")}
                TextButton(onClick={show(-1)},modifier=Modifier.fillMaxWidth()){Text("Choose another")}
            }
        }
    }
    /** The own photo of this home, as it is placed now. */
    @Composable private fun PhotoInUse(work:Boolean,adjust:()->Unit,change:()->Unit){
        val scheme=MaterialTheme.colorScheme;val root=androidx.compose.ui.platform.LocalView.current.rootView
        val picture=loadedWallpaper(this,rawPrefs.all,work,root.width,root.height)
        Surface(shape=RoundedCornerShape(24.dp),color=scheme.surfaceContainerHigh,border=BorderStroke(3.dp,scheme.primary)){
            Row(Modifier.fillMaxWidth().padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
                Box(Modifier.size(62.dp,96.dp).clip(RoundedCornerShape(15.dp)).background(scheme.surfaceContainerHighest)){picture?.let{Image(it.image,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)}}
                Column(Modifier.weight(1f)){Text("Your photo · in use",style=MaterialTheme.typography.titleSmall);Text("Only on this phone",style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)}
                Column(horizontalAlignment=Alignment.CenterHorizontally){Button(adjust){Text("Adjust")};TextButton(change){Text("Change")}}
            }
        }
    }
    @Composable private fun WallpaperOption(title:String,kind:String,selected:Boolean,action:()->Unit){
        val scheme=MaterialTheme.colorScheme
        Surface(shape=RoundedCornerShape(20.dp),color=scheme.surfaceContainerHigh,border=if(selected)BorderStroke(3.dp,scheme.primary) else null,modifier=Modifier.clickable(onClick=action)){
            Row(Modifier.fillMaxWidth().heightIn(min=64.dp).padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Glyph(if(kind=="photo")"wallpaper" else "grid",scheme.primary,22.dp)
                Text(if(selected)"$title · in use" else title,style=MaterialTheme.typography.titleSmall)
            }
        }
    }
    @Composable private fun EditorPreviewGrid(index:Int,grid:HomeGrid.Page,tiles:List<String?>,workApps:Map<String,SearchApp>,modifier:Modifier){
        observeSettings()
        val scheme=MaterialTheme.colorScheme
        // The same grid as Home, so every item keeps its real position and size.
        BoxWithConstraints(modifier){
            val columns=grid.columns
            val page=androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp-32f
            val w=maxWidth*(HomeLayout.columnWidth(page,columns,homeIconSize(),homeGap())/page)
            val viewport=homeViewport.takeIf{it>0f}?:maxHeight.value
            val lines=HomeLayout.rows(viewport,grid.totalRows,homeIconSize(),LocalDensity.current.fontScale,homeRowGap(),grid.topBlockRows).let{it.scaled(maxHeight.value/(it.height*grid.totalRows+it.slack))}
            val inset=(maxWidth-w*columns)/2
            @Composable fun Spot(span:HomeGrid.Span,content:@Composable BoxScope.()->Unit)=
                Box(Modifier.offset(inset+w*span.col,lines.top(span.row).dp).size(w*span.w,lines.height(span.row,span.h).dp).padding(2.dp),contentAlignment=Alignment.Center,content=content)
            grid.blocks.forEach{(block,span)->Spot(span){
                if(block in HomeCompanions.folderKeys)PreviewFolder(companionMembers(block))
                else Row(Modifier.fillMaxSize().background(Color.White.copy(alpha=.16f),RoundedCornerShape(9.dp)).padding(horizontal=6.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
                    Glyph(if(block==HomeCompanions.GLANCE)"cloud" else workWidgetGlyph(block)?:"widgets",Color.White,14.dp)
                    Text(HomeCompanions.titles[block]?:widgetName(widgetId(index,blockSlot(block)?:0)),color=Color.White,fontSize=10.sp,lineHeight=12.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                }
            }}
            tiles.forEachIndexed{i,tile->if(tile!=null)Spot(HomeGrid.Span(grid.row(i),i%columns)){
                val relatedTile=workApps[tile]
                val a=app(tile)?:relatedTile?.app
                val bitmap=remember(a?.icon){runCatching{a?.icon?.toBitmap(72,72)?.asImageBitmap()}.getOrNull()}
                if(tile.startsWith("folder:"))PreviewFolder(list("members_$tile"))
                else if(bitmap!=null)Image(bitmap,null,Modifier.sizeIn(maxWidth=34.dp,maxHeight=34.dp).fillMaxSize(),contentScale=ContentScale.Fit)
                else Box(Modifier.size(24.dp).background(Color.White.copy(alpha=.24f),RoundedCornerShape(6.dp)))
                if(relatedTile!=null&&!twoHomes())Surface(Modifier.align(Alignment.BottomEnd),shape=CircleShape,color=scheme.primary){Glyph(if(relatedTile.entry.profile==SearchDiscovery.WORK)"briefcase" else "profiles",scheme.onPrimary,10.dp)}
            }}
        }
    }
    private data class HomePageState(val index:Int,val grid:HomeGrid.Page,val cells:List<String?>,val current:Boolean,val iconSize:Int,val labels:Boolean,val shape:String,
        val editing:Boolean,val reducedMotion:Boolean,val workApps:Map<String,SearchApp>,val hidden:List<String>,val dragSource:String?,val dragKey:String,val folderSlot:Int?,val target:HomeGrid.Span?,
        /** Milliseconds since Home was unlocked; at its end nothing moves. */
        val evening:()->Float,val iconMotion:Boolean,val widgetMotion:Boolean,val seen:Boolean,val resizing:String?)
    /** What a page showed a moment ago, to tell a new or removed item from another layout. */
    private class PageMemory{
        var tiles:Map<String,Pair<HomeGrid.Span,Drawable?>>?=null
        var blocks:Map<String,HomeGrid.Span>?=null
        /** Where the blocks were drawn, in dp. The free space of a page moves when its last widget goes. */
        var places:Map<String,Rect> =emptyMap()
        var dragging=false;var handled=0L
        var shownTiles:HomeMotion.News?=null;var shownBlocks:HomeMotion.News?=null
        /** An item that a finger just moved is already where it belongs. */
        fun calm(now:Long)=dragging||now-handled<700
    }
    /** Home is not drawn while the app drawer is open. What it showed before is kept, so that an app added there still lands. */
    private val pageMemories=HashMap<String,PageMemory>()
    /** The app that a menu put on a page, and when. It also lands on a page that was not drawn before. */
    private var justPlaced:Pair<String,Long>?=null
    /** One Home page. Every shortcut, folder, default item and widget has its own grid cells. */
    @Composable private fun BoxWithConstraintsScope.HomePage(state:HomePageState,rev:Int,swipeModifier:Modifier,glance:@Composable (Int,Modifier)->Unit,measured:(HomeLayout.Rows,()->Int)->Unit,
        edit:()->Unit,doubleTap:()->Unit,drawerLabel:String,openDrawer:()->Unit,openItem:(String,String,String,Rect?)->Unit,openBlock:(String,String,Rect?)->Unit,openWidget:(Int,Int)->Unit,resized:(String,Int,Int)->Unit,resizeDone:()->Unit){
        val (index,grid,cells,current,iconSize,labels,shape)=state
        val editing=state.editing;val workApps=state.workApps;val hidden=state.hidden
        val dragSource=state.dragSource;val dragKey=state.dragKey;val folderSlot=state.folderSlot;val target=state.target
        val columns=grid.columns;val scheme=MaterialTheme.colorScheme
        val currentEdit by rememberUpdatedState(edit)
        val currentDouble by rememberUpdatedState(doubleTap)
        val fontScale=LocalDensity.current.fontScale
        val lines=HomeLayout.rows(maxHeight.value,grid.totalRows,iconSize,fontScale,homeRowGap(),grid.topBlockRows)
        val rowHeight=lines.height
        val cellWidth=HomeLayout.columnWidth(maxWidth.value,columns,iconSize,homeGap())
        val inset=(maxWidth.value-cellWidth*columns)/2
        val scrolls=rowHeight*grid.totalRows>maxHeight.value+1f
        val workspaceScroll=rememberScrollState()
        val linePixels=lines.scaled(LocalDensity.current.density)
        SideEffect{
            if(current){homeViewport=maxHeight.value;measured(linePixels){if(scrolls)workspaceScroll.value else 0};homeCellWidth=cellWidth;homeCellHeight=rowHeight}
        }
        Box(Modifier.fillMaxSize().then(if(scrolls)Modifier.verticalScroll(workspaceScroll) else swipeModifier)) {
          Box(Modifier.fillMaxWidth().height((rowHeight*grid.totalRows+lines.slack).dp)){
            // Blank areas keep the Home gestures; items sit above in their own cells.
            Box(Modifier.fillMaxSize().then(if(scrolls)swipeModifier else Modifier)
                .semantics{contentDescription="Home workspace";customActions=listOf(
                    CustomAccessibilityAction(drawerLabel){openDrawer();true},
                    CustomAccessibilityAction("Edit home screen"){edit();true})}
                .pointerInput(Unit){detectTapGestures(onLongPress={currentEdit()},onDoubleTap={currentDouble()})})
            @Composable fun Cell(span:HomeGrid.Span,content:@Composable BoxScope.()->Unit)=
                Box(Modifier.offset((inset+span.col*cellWidth).dp,lines.top(span.row).dp).size((span.w*cellWidth).dp,lines.height(span.row,span.h).dp),contentAlignment=Alignment.Center,content=content)
            if(dragSource!=null&&current){
                // Show every open position, then exactly where the item will land.
                val blocked=grid.blocked
                grid.cells.forEachIndexed{i,k->if(k==null&&i !in blocked)Cell(HomeGrid.Span(grid.row(i),i%columns)){
                    Box(Modifier.fillMaxSize().padding(5.dp).border(1.dp,Color.White.copy(alpha=.16f),RoundedCornerShape(18.dp)))
                }}
                if(target!=null)Cell(target){Box(Modifier.fillMaxSize().padding(3.dp).background(Color.White.copy(alpha=.22f),RoundedCornerShape(20.dp)).border(2.dp,Color.White.copy(alpha=.72f),RoundedCornerShape(20.dp)))}
            }
            fun place(span:HomeGrid.Span)=Rect(inset+span.col*cellWidth,lines.top(span.row),inset+(span.col+span.w)*cellWidth,lines.top(span.row)+lines.height(span.row,span.h))
            val memory=remember(index,columns){pageMemories.getOrPut("$index:$columns:${twoHomes()}"){PageMemory()}}
            val ready=hasPersonalCatalog
            val tiles=cells.mapIndexedNotNull{i,k->k?.let{it to HomeGrid.Span(grid.row(i),i%columns)}}.toMap()
            val quiet=dragSource!=null
            val tileNews=remember(tiles.keys){if(quiet||!ready||!state.iconMotion||memory.calm(android.os.SystemClock.uptimeMillis()))HomeMotion.News() else if(memory.tiles==null)HomeMotion.News(came=justPlaced?.takeIf{it.first in tiles&&android.os.SystemClock.uptimeMillis()-it.second<10_000}?.first) else HomeMotion.news(memory.tiles?.keys,tiles.keys)}
            val blockNews=remember(grid.blocks.keys){if(quiet||!ready||!state.widgetMotion||memory.calm(android.os.SystemClock.uptimeMillis()))HomeMotion.News() else HomeMotion.news(memory.blocks?.keys,grid.blocks.keys)}
            val tilesBefore=remember(tileNews){memory.tiles.orEmpty()};val blocksBefore=remember(blockNews){memory.blocks.orEmpty()};val placesBefore=remember(blockNews){memory.places}
            val newTile=tileNews.came?.takeIf{memory.shownTiles!==tileNews};val newBlock=blockNews.came?.takeIf{memory.shownBlocks!==blockNews}
            SideEffect{
                if(memory.dragging&&!quiet)memory.handled=android.os.SystemClock.uptimeMillis()
                memory.dragging=quiet;memory.shownTiles=tileNews;memory.shownBlocks=blockNews
                memory.tiles=if(ready)tiles.mapValues{(k,at)->at to app(k)?.icon} else null;memory.blocks=if(ready)grid.blocks else null
                memory.places=grid.blocks.mapValues{(_,span)->place(span)}
            }
            val splash=movement(tileNews,newTile!=null,state.seen,HomeMotion.LAND_MS)
            val drift=floating(editing&&current&&state.iconMotion)
            fun lit(row:Int,column:Int)=if(state.iconMotion)HomeMotion.light(state.evening(),HomeMotion.lightDelay(row,grid.totalRows,column)) else HomeMotion.REST
            @Composable fun Held(block:String,span:HomeGrid.Span,interaction:Modifier){
                if(block==HomeCompanions.GLANCE)glance(minOf(rowHeight*span.h,if(span.h>1)112f*fontScale.coerceIn(1f,2f)+56f else maxOf(94f,52f*fontScale.coerceIn(.8f,3f)+34f)).toInt(),interaction)
                else if(block in WorkSpace.widgets)WorkWidgetRoute(block,interaction,{if(state.widgetMotion)HomeMotion.fill(state.evening()) else 1f}){openBlock(block,it,null)}
                else CompanionFolderTile(block,companionMembers(block),interaction)
            }
            val widgetsOff=remember(revision){rawPrefs.getBoolean(Rescue.NO_WIDGETS,false)}
            grid.blocks.forEach{(block,span)->key(block){
                val held=dragSource=="page:$index"&&dragKey.startsWith(block)
                val arriving=movement(Unit,newBlock==block,state.seen,HomeMotion.DOOR_MS)
                val moving=when{
                    block==HomeCompanions.GLANCE->Modifier.door(arriving)
                    block in HomeCompanions.folderKeys->Modifier.door(arriving).posed{lit(span.row,span.col)}
                    else->Modifier.door(arriving).posed{if(state.widgetMotion)HomeMotion.wake(state.evening(),span.row%3) else HomeMotion.REST}
                }
                BlockCell(place(span),span,state.widgetMotion&&current&&!memory.calm(android.os.SystemClock.uptimeMillis()),moving,
                    if(state.resizing==block)ResizeRoom.of(grid,block,cellWidth,lines.height(span.row,span.h)/span.h) else null,{w,h->resized(block,w,h)}){
                    val slot=blockSlot(block)
                    if(widgetsOff&&block !in HomeCompanions.folderKeys)WidgetOff{setWidgetsOff(false)}
                    else if(slot!=null)WidgetArea(index,slot,widgetId(index,slot),(span.w*cellWidth).toInt().coerceAtLeast(1),lines.height(span.row,span.h).toInt().coerceAtLeast(1),current,held){id->openWidget(slot,id)}
                    else {
                        var blockAnchor by remember{mutableStateOf<Rect?>(null)}
                        val registration=remember(block,index,current){Any()}
                        DisposableEffect(registration){onDispose{dragTargets.remove(registration)}}
                        val card=block !in HomeCompanions.folderKeys
                        val options={openBlock(block,"companionOptions",if(card)null else blockAnchor)}
                        val open={if(card)options() else openBlock(block,"companionFolder",blockAnchor)}
                        val fade=LocalTipFade.current.let{if(card)maxOf(it,.5f) else it}
                        val interaction=Modifier.onGloballyPositioned{
                            blockAnchor=it.boundsInWindow()
                            if(current)dragTargets[registration]=DragTarget(block,"page:$index",it.boundsInWindow())
                        }.graphicsLayer{alpha=if(held).15f else fade}.then(iconHoldModifier(open,options)).semantics{onClick{open();true};onLongClick{options();true}}
                        Held(block,span,interaction)
                    }
                }
            }}
            if(state.resizing!=null&&current)Box(Modifier.fillMaxSize().zIndex(1f).pointerInput(Unit){detectTapGestures{resizeDone()}}.semantics{contentDescription="Finish resizing";onClick{resizeDone();true}})
            // What was removed stays for a moment as a picture without a function.
            blockNews.went?.let{block->blocksBefore[block]?.let{span->
                val gone=movement(blockNews,true,state.seen,HomeMotion.SHUT_MS);val there by remember(gone){derivedStateOf{gone()<HomeMotion.SHUT_MS}}
                val picture=remember(blockNews){widgetGhosts.remove("$index:$block")}
                if(there&&(picture!=null||blockSlot(block)==null))(placesBefore[block]?:place(span)).let{at->Box(Modifier.offset(at.left.dp,at.top.dp).size(at.width.dp,at.height.dp).clearAndSetSemantics{}.shutting(gone)){
                    if(picture!=null)Image(picture,null,Modifier.fillMaxSize(),contentScale=ContentScale.FillBounds) else Held(block,span,Modifier)
                }}
            }}
            tileNews.went?.takeIf{remember(tileNews){!stillPlaced(it)}}?.let{k->tilesBefore[k]?.let{(at,picture)->
                val gone=movement(tileNews,true,state.seen,HomeMotion.SINK_MS);val there by remember(gone){derivedStateOf{gone()<HomeMotion.SINK_MS}}
                val image=remember(picture){runCatching{picture?.toBitmap(96,96)?.asImageBitmap()}.getOrNull()}
                if(there&&image!=null)Cell(at){Box(Modifier.fillMaxSize().clearAndSetSemantics{}.rings({HomeMotion.ring(gone(),300f,1000f)},52f).posed{HomeMotion.sink(gone())},contentAlignment=Alignment.Center){
                    Image(image,null,Modifier.padding(bottom=if(labels)16.dp else 0.dp).size(iconSize.dp))
                }}
            }}
            val splashAt=tileNews.came?.let(tiles::get)
            cells.forEachIndexed{i,k->if(k!=null)key(k){
                val here=HomeGrid.Span(grid.row(i),i%columns)
                val land=movement(Unit,newTile==k,state.seen,HomeMotion.LAND_MS)
                val far=if(splashAt!=null&&k!=tileNews.came)cellsApart(here,splashAt) else 0f
                val pose={
                    val t=land()
                    if(t<HomeMotion.LAND_MS)HomeMotion.land(t)
                    else if(editing&&state.iconMotion)HomeMotion.float(drift.value,i)
                    else{val light=lit(here.row,here.col);if(light!=HomeMotion.REST)light else HomeMotion.bob(splash(),far).let{if(it==0f)HomeMotion.REST else HomeMotion.Pose(y=it)}}
                }
                val folderHighlighted=folderSlot==i
                val tileHeight=rowHeight.dp
                Cell(HomeGrid.Span(grid.row(i),i%columns)){
                    val fade=LocalTipFade.current
                    Box(Modifier.fillMaxSize().rings({HomeMotion.ring(land(),HomeMotion.TOUCH-20f,1100f)},84f).posed(pose).graphicsLayer{alpha=fade}.then(if(folderHighlighted)Modifier.border(2.dp,scheme.primary,RoundedCornerShape(12.dp)) else Modifier),contentAlignment=Alignment.Center){
                        var anchor by remember(k){mutableStateOf<Rect?>(null)}
                        val menu={openItem(k,"page:$index",if(k.startsWith("folder:"))"folder" else "app",anchor)}
                        val tileModifier=Modifier.onGloballyPositioned{anchor=it.boundsInWindow()}.graphicsLayer{alpha=if(dragSource=="page:$index"&&dragKey==k).15f else 1f}
                        if(k.startsWith("folder:"))FolderTile(k,tileModifier,menu,{openItem(k,"page:$index","folderMenu",anchor)},editing,rev,tileHeight,dragOrigin="page:$index")
                        else if(ProfileHomePins.valid(k)&&!isWorkPage(index)){
                            val editWork={openItem(k,"workHome","workHome",anchor)}
                            val availableWork=workApps[k]?.takeIf{SearchDiscovery.visible(listOf(it.entry),hidden.toSet()).isNotEmpty()}
                            if(availableWork!=null)AppTile(availableWork.app,iconSize,labels,Color.White,if(editing)editWork else {{launchApp(k)}},editWork,tileModifier,editing,tileHeight=tileHeight,stableHome=true,profile=availableWork.entry.profile)
                            else Text(ProfileHomePins.unavailableLabel(Build.VERSION.SDK_INT),color=Color.White,modifier=tileModifier.clickable(onClick=editWork),fontSize=10.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
                        }
                        else app(k)?.let{a->AppTile(a,iconSize,labels,Color.White,if(editing)menu else {{launchApp(k)}},menu,tileModifier,editing,tileHeight=tileHeight,stableHome=true,dragOrigin="page:$index")}
                            ?:if(AppRefreshPolicy.pendingCatalog(appsLoading,appsLoadFailed)||(isWorkPage(index)&&currentRelated()==null)||(pins==null&&PinnedShortcuts.isPin(k)))Box(tileModifier.fillMaxSize(),contentAlignment=Alignment.Center){Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha=.12f)))} else Text("Unavailable",color=Color.White,modifier=tileModifier.clickable(onClick=menu),fontSize=10.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                    }
                }
            }}
          }
        }
    }
    /** A widget or another block of Home. A new size or place is reached softly, and while [room] is set its edges follow the finger. */
    @Composable private fun BlockCell(goal:Rect,span:HomeGrid.Span,soft:Boolean,moving:Modifier,room:ResizeRoom?,resized:(Int,Int)->Unit,content:@Composable BoxScope.()->Unit){
        val place=remember{Animatable(goal,Rect.VectorConverter)}
        val last=remember{arrayOf(span)}
        val slide=remember(span){(soft&&last[0]!=span).also{last[0]=span}}
        var settled by remember(span){mutableStateOf(!slide)}
        LaunchedEffect(span){if(slide)place.animateTo(goal,spring(.72f,320f));settled=true}
        LaunchedEffect(goal,settled){if(settled&&place.value!=goal)place.snapTo(goal)}
        var pullX by remember(room!=null){mutableFloatStateOf(0f)};var pullY by remember(room!=null){mutableFloatStateOf(0f)}
        val scope=rememberCoroutineScope()
        Box(Modifier.zIndex(if(room!=null)2f else 0f).layout{measurable,_->
            val r=if(settled)goal else place.value
            val w=(r.width+pullX).coerceAtLeast(1f).dp.roundToPx();val h=(r.height+pullY).coerceAtLeast(1f).dp.roundToPx()
            val placed=measurable.measure(Constraints.fixed(w,h))
            layout(w,h){placed.placeRelative(r.left.dp.roundToPx(),r.top.dp.roundToPx())}
        }.then(moving),contentAlignment=Alignment.Center){
            content()
            if(room!=null)ResizeFrame(room,{x,y->pullX=x;pullY=y}){w,h->
                val from=Rect(goal.left,goal.top,goal.right+pullX,goal.bottom+pullY)
                scope.launch{place.snapTo(from);settled=false;pullX=0f;pullY=0f;if(w==0&&h==0){place.animateTo(goal,spring(.72f,320f));settled=true} else{resized(w,h);delay(120);if(last[0]==span){place.animateTo(goal,spring(.72f,320f));settled=true}}}
            }
        }
    }
    /** Is this item still on Home, in the dock or in a folder of Home? */
    private fun stillPlaced(key:String)=prefs.all.any{(name,value)->value is String&&(name=="dock"||name==WorkSpace.DOCK||name.startsWith("members_")||name=="home"||name.startsWith("home_page_"))&&value.lineSequence().any{it==key}}
    /** The last look of a removed widget, only until its door closed. */
    private val widgetGhosts=mutableMapOf<String,androidx.compose.ui.graphics.ImageBitmap>()
    /** Small folder for editor previews. */
    @Composable private fun PreviewFolder(members:List<String>){
        val shown=orderedFolderMembers(members).mapNotNull(::app).take(4)
        Column(Modifier.size(30.dp).background(Color.White.copy(alpha=.34f),RoundedCornerShape(9.dp)).padding(4.dp),verticalArrangement=Arrangement.spacedBy(2.dp)){
            shown.chunked(2).forEach{row->Row(horizontalArrangement=Arrangement.spacedBy(2.dp)){row.forEach{a->
                val image=remember(a.icon){runCatching{a.icon.toBitmap(32,32).asImageBitmap()}.getOrNull()}
                if(image!=null)Image(image,null,Modifier.size(10.dp))
            }}}
        }
    }
    @Composable private fun CompanionFolderTile(folder:String,members:List<String>,interaction:Modifier){
        val name=HomeCompanions.titles.getValue(folder)
        Column(Modifier.fillMaxSize().then(interaction)
            .semantics{contentDescription="Default folder $name";stateDescription="${members.size} apps"},
            horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
            FolderPreview(members)
            if(FolderPreferences.from(prefs.all).title)Text(name,color=Color.White,fontSize=12.sp,letterSpacing=0.sp,maxLines=1,overflow=TextOverflow.Ellipsis,
                textAlign=TextAlign.Center,style=LocalTextStyle.current.copy(shadow=HOME_TEXT_SHADOW))
        }
    }
    @OptIn(ExperimentalFoundationApi::class)
    @Composable private fun FolderTile(id:String,modifier:Modifier,click:()->Unit,long:()->Unit,editing:Boolean,revision:Int,tileHeight:androidx.compose.ui.unit.Dp=88.dp,dragOrigin:String?=null) {
        val name=prefs.getString("name_$id","Folder").orEmpty()
        val registration=dragOrigin?.let{"$it:$id"}
        if(registration!=null)DisposableEffect(registration){onDispose{dragTargets.remove(registration)}}
        val interaction=if(dragOrigin!=null)Modifier.onGloballyPositioned{
            if(registration!=null)dragTargets[registration]=DragTarget(id,dragOrigin,it.boundsInWindow())
        }.then(iconHoldModifier(click,long)).semantics{onClick{click();true};onLongClick{long();true}}
            else if(editing)Modifier.clickable(onClick=click) else Modifier.combinedClickable(onClick=click,onLongClick=long)
        Column(modifier.height(tileHeight).fillMaxWidth().then(interaction).semantics{contentDescription="Folder $name"},horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
            FolderPreview(list("members_$id"))
            if(FolderPreferences.from(prefs.all).title)Text(name,color=Color.White,fontSize=12.sp,letterSpacing=0.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
        }
    }
    @Composable private fun WidgetCatalog(page:Int,close:()->Unit,manage:(WidgetTarget)->Unit,remove:(WidgetTarget)->Unit,add:(AppWidgetProviderInfo)->Unit){
        observeSettings()
        val providers=remember(page) { runCatching { (if(isWorkPage(page))workUser()?.let(manager::getInstalledProvidersForProfile).orEmpty() else manager.installedProviders).sortedBy { it.loadLabel(packageManager).lowercase(Locale.ROOT) } }.getOrDefault(emptyList()) }
        val slots=widgetIds(page)
        val free=WidgetSlots.freeSlot(slots)
        val actions=slots.flatMapIndexed{slot,id->if(id<0)emptyList() else {
            val target=WidgetTarget(page,slot,id)
            val name=widgetName(id)
            listOf<Pair<String,()->Unit>>("Move or resize $name" to {manage(target)},"Remove $name" to {remove(target)})
        }}
        fun builtIn(key:String,detail:String,kind:String):BuiltInWidget{
            val here=HomeCompanions.enabled(prefs.all,key)&&HomeCompanions.page(prefs.all,key)==page
            return BuiltInWidget(HomeCompanions.titles.getValue(key),detail,kind,if(here)null else {{
                if(allowLayoutEdit()){
                    if(!HomeCompanions.enabled(prefs.all,key))setHomeCompanion(key,true)
                    if(HomeCompanions.page(prefs.all,key)!=page)moveCompanionFolder(key,page)
                    close()
                }
            }})
        }
        val own=buildList{
            add(builtIn(HomeCompanions.GLANCE,"Time, weather and what comes next","cloud"))
            if(isWorkPage(page)){add(builtIn(WorkSpace.BRIEF,"Your next meeting and the day","clock"));add(builtIn(WorkSpace.WAITING,"Notifications in your Work apps","notification"));add(builtIn(WorkSpace.SWITCH,"Pause Work with one tap","briefcase"));add(builtIn(WorkSpace.FOLDER,"Your GoreeCloud apps in Work","folder"))}
            else add(builtIn(HomeCompanions.GC,"Your GoreeCloud apps","folder"))
        }
        WidgetPickerDialog(providers,actions,own,if(twoHomes())"For your ${pageTitle(page)} home" else pageTitle(page),free!=null,{kind,ink->Glyph(kind,ink)},close=close,add={info->
            if(allowLayoutEdit()&&WidgetSlots.freeSlot(widgetIds(page))!=null)add(info)
        })
    }
    private fun widgetName(id:Int)=runCatching{manager.getAppWidgetInfo(id)?.loadLabel(packageManager)}.getOrNull()?.takeIf{it.isNotBlank()}?:"Widget"
    @Composable private fun WidgetOptionsRoute(target:WidgetTarget?,hasOtherPages:Boolean,close:()->Unit,drag:()->Unit,movePage:()->Unit,remove:()->Unit){
        if(target==null||!target.matches(widgetId(target.page,target.slot))||!validWidget(target)){
            LaunchedEffect(target){close()}
        }else WidgetOptionsPanel(target,hasOtherPages,close,drag,movePage,remove)
    }
    @Composable private fun WidgetPageMenu(target:WidgetTarget?,primaryHomePage:Int,back:()->Unit,moved:(Int)->Unit,invalid:()->Unit){
        if(target==null||!validWidget(target)){
            LaunchedEffect(target){invalid()}
        }else Menu("Move widget to page",back,(0 until pages()).filter{it!=target.page&&WidgetSlots.freeSlot(widgetIds(it))!=null}.map{destination->
            HomePageSettings.title(destination,prefs.getString(HomePageSettings.nameKey(destination),null),primaryHomePage) to {
                if(moveWidgetToPage(target,destination))moved(destination)
            }
        })
    }
    @Composable private fun WidgetOptionsPanel(target:WidgetTarget,hasOtherPages:Boolean,close:()->Unit,drag:()->Unit,movePage:()->Unit,remove:()->Unit){
        val grid=remember(revision,target){homeGrid(target.page)};val block=widgetBlock(target.slot)
        val span=grid.positions[block]
        val title=widgetName(target.id)
        val otherFree=hasOtherPages&&(0 until pages()).any{it!=target.page&&WidgetSlots.freeSlot(widgetIds(it))!=null}
        val glyph:MenuGlyph={kind,ink,size->Glyph(kind,ink,size)}
        GlassPanel("Widget options",title+(span?.let{" · ${it.w} × ${it.h}"}?:""),"Close widget options",close,glyph,280.dp){
            fun edit(label:String,kind:String,change:(HomeGrid.Page,String)->HomeGrid.Span?)=MenuItem(label,kind,change(grid,block)!=null){widgetEdit(target,change)}
            val columns=LauncherPresentation.menuColumns(8,LocalDensity.current.fontScale)
            Column(Modifier.verticalScroll(rememberScrollState())){
                MenuTiles(listOf(
                    edit("Narrower","minus"){g,k->HomeGrid.resize(g,k,-1,0)},edit("Wider","plus"){g,k->HomeGrid.resize(g,k,1,0)},
                    edit("Shorter","minus"){g,k->HomeGrid.resize(g,k,0,-1)},edit("Taller","plus"){g,k->HomeGrid.resize(g,k,0,1)},
                    edit("Up","up"){g,k->HomeGrid.shift(g,k,-1,0)},edit("Down","down"){g,k->HomeGrid.shift(g,k,1,0)},
                    edit("Left","back"){g,k->HomeGrid.shift(g,k,0,-1)},edit("Right","forward"){g,k->HomeGrid.shift(g,k,0,1)}
                )+listOfNotNull(MenuItem("Drag to resize","size",grid.positions[block]!=null,drag),if(hasOtherPages)MenuItem("Move to another page","pages",otherFree,movePage) else null,MenuItem("Remove widget","trash",true,remove)),columns,glyph)
            }
        }
    }
    /** Stands where a widget is while widgets are off after Rescue Mode. */
    @Composable private fun WidgetOff(turnOn:()->Unit)=Box(Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)).background(Color.Black.copy(alpha=.34f)).clickable(role=Role.Button,onClick=turnOn).padding(8.dp),contentAlignment=Alignment.Center){
        Text("Widget is off. Tap to turn widgets on.",color=Color.White,style=MaterialTheme.typography.bodyMedium,textAlign=TextAlign.Center,overflow=TextOverflow.Ellipsis)
    }
    @OptIn(ExperimentalFoundationApi::class)
    @Composable private fun WidgetArea(page:Int,slot:Int,id:Int,width:Int,height:Int,active:Boolean,dimmed:Boolean,onOptions:(Int)->Unit) {
        val info=manager.getAppWidgetInfo(id)
        val currentOptions by rememberUpdatedState(onOptions)
        val registration=remember(page,slot,id,active){Any()}
        DisposableEffect(registration){onDispose{dragTargets.remove(registration)}}
        val dragRegistration=if(active)Modifier.onGloballyPositioned{
            dragTargets[registration]=DragTarget(widgetBlock(slot)+":$id","page:$page",it.boundsInWindow())
        }else Modifier
        Box(Modifier.fillMaxSize().then(dragRegistration).graphicsLayer{alpha=if(dimmed).15f else 1f}.semantics{
            customActions=listOf(CustomAccessibilityAction("Widget options"){currentOptions(id);true})
        }) {
            if(info==null)Text("Widget unavailable. Hold to manage.",color=Color.White,modifier=Modifier.fillMaxSize().combinedClickable(onClick={currentOptions(id)},onLongClick={currentOptions(id)}))
            else key(id){AndroidView(factory={ctx->widgetHost.createView(ctx,id,info)},modifier=Modifier.fillMaxSize(),update={view->
                (view as? LauncherWidgetView)?.options={currentOptions(id)}
                if(Build.VERSION.SDK_INT>=31)view.updateAppWidgetSize(Bundle(),listOf(android.util.SizeF(width.toFloat(),height.toFloat())))else view.updateAppWidgetSize(null,width,height,width,height)
            })}
        }
    }
    @Composable private fun Menu(title:String,close:()->Unit,options:List<Pair<String,()->Unit>>)=
        GlassListPanel(title,close,options){kind,ink,size->Glyph(kind,ink,size)}
    @Composable private fun CompanionOptionsRoute(target:String,anchor:Rect?,locked:Boolean,count:Int,open:(String)->Unit){
        observeSettings()
        val folder=target in HomeCompanions.folderKeys
        val actions=buildList<Pair<String,()->Unit>>{
            if(folder)add("Open folder" to {open("companionFolder")}) else {
                when(target){
                    HomeCompanions.GLANCE->add("Weather settings" to {open("glanceWeather")})
                    WorkSpace.BRIEF->if(WorkMeeting.supported())add("Next meeting" to {open("workMeeting")})
                    WorkSpace.WAITING->add("Notification counts" to {open("notificationBadges")})
                    else->add("Pause Work" to {open("");pauseWork(true)})
                }
                add("Style" to {open("cardStyle")})
                if(!locked){
                    val page=HomeCompanions.page(prefs.all,target);val grid=homeGrid(page)
                    if((grid.positions[target]?.w?:0)>if(target in WorkSpace.widgets)2 else 3)HomeGrid.resize(grid,target,-1,0)?.let{add("Narrower" to {saveBlock(target,page,page,it)})}
                    HomeGrid.resize(grid,target,1,0)?.let{add("Wider" to {saveBlock(target,page,page,it)})}
                    if(target==HomeCompanions.GLANCE||target==WorkSpace.BRIEF){
                        if((grid.positions[target]?.h?:0)>1)HomeGrid.resize(grid,target,0,-1)?.let{add("Shorter" to {saveBlock(target,page,page,it)})}
                        else HomeGrid.resize(grid,target,0,1)?.let{add("Taller" to {saveBlock(target,page,page,it)})}
                    }
                }
            }
            if(folder&&!locked){add("Folder appearance" to {open("folderAppearance")});addAll(folderStyleActions(open))}
            if(!locked&&count>1&&(folder||target==HomeCompanions.GLANCE))add("Move page" to {open("companionMovePage")})
            if(!locked)add("Remove from Home" to {setHomeCompanion(target,false);open("")})
        }
        key(target){AppContextMenu(null,anchor,{open("")},actions,iconHoldActive,header=HomeCompanions.titles.getValue(target),folder=true,note=if(folder&&!locked)FOLDER_STYLE_NOTE else null,headerGlyph=if(folder)"folder" else workWidgetGlyph(target)?:"cloud")}
    }
    /** Only the blur surface needs the wallpaper of this home. */
    @Composable private fun cardPicture(style:String,work:Boolean):androidx.compose.ui.graphics.ImageBitmap?{
        observeSettings()
        if(style !in HomeSurface.sampled)return null
        val root=androidx.compose.ui.platform.LocalView.current.rootView
        return loadedWallpaper(this,rawPrefs.all,work,root.width,root.height)?.soft
    }
    private fun workWidgetGlyph(key:String)=when(key){WorkSpace.BRIEF->"clock";WorkSpace.WAITING->"notification";WorkSpace.SWITCH->"briefcase";else->null}
    /** One of the three Work widgets. [open] shows the dialog that turns on what the widget still needs. */
    @Composable private fun WorkWidgetRoute(widget:String,interaction:Modifier,fill:()->Float,open:(String)->Unit){
        observeSettings()
        val style=HomeSurface.of(prefs.all,widget)
        val look=WorkLook(style,cardPicture(style,true)){kind,ink,size->Glyph(kind,ink,size)}
        when(widget){
            WorkSpace.BRIEF->WorkDayRoute(look,interaction,fill){open("workMeeting")}
            WorkSpace.WAITING->WorkWaitingRoute(look,interaction){open("notificationBadges")}
            else->WorkSwitchWidget(look,{pauseWork(true)},interaction)
        }
    }
    @Composable private fun WorkWaitingRoute(look:WorkLook,interaction:Modifier,allow:()->Unit){
        val serial=workSerial?:return
        val access=badgeEnabled()&&NotificationBadges.connected.value&&NotificationBadges.granted(this)
        val hidden=list("hidden").toSet();val keys=workIndex.keys.filter{it !in hidden}
        val waiting=if(access)WorkBrief.waiting(NotificationBadges.counts.value,serial,keys) else emptyList()
        val recent=WorkBrief.recent(localUsageRecords(),keys)
        val apps=WorkBrief.row(waiting,WorkBrief.fill(recent,keys.sortedBy{workIndex[it]?.label?.lowercase(Locale.ROOT)})).mapNotNull{item->workIndex[item.key]?.let{app->
            val icon=remember(app.icon){runCatching{app.icon.toBitmap(132,132).asImageBitmap()}.getOrNull()}
            BriefApp(item.key,app.label,icon,item.count)
        }}
        WorkWaitingWidget(access,waiting.sumOf{it.count},apps,WorkBrief.headline(access,waiting),look,{launchApp(it)},allow,interaction)
    }
    @Composable private fun WorkDayRoute(look:WorkLook,interaction:Modifier,fill:()->Float,turnOn:()->Unit){
        val meetings=WorkMeeting.supported()&&prefs.getBoolean(WorkMeeting.ENABLED,false)&&WorkMeeting.granted(this)
        var now by remember{mutableLongStateOf(System.currentTimeMillis())}
        LaunchedEffect(Unit){while(true){now=System.currentTimeMillis();delay(60_000L-now%60_000L)}}
        // Null while Android has not answered yet, so the widget does not claim anything too early.
        val answer by produceState<WorkMeeting.Answer?>(null,meetings,now,revision,profileRevision){
            val user=if(meetings)workUser() else null
            value=if(user==null)null else withContext(Dispatchers.IO){WorkMeeting.load(this@HomeActivity,user,now)}
        }
        val locale=resources.configuration.locales[0];val time=WorkMeeting.time(this);val full=android.text.format.DateFormat.is24HourFormat(this)
        val zone=java.time.ZoneId.systemDefault()
        fun day(pattern:String,at:Long)=java.text.SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(locale,pattern),locale).format(java.util.Date(at))
        val say=WorkDay.say(day("EEEEMMMMd",now),answer,now,object:WorkDay.Words{
            override fun clock(at:Long)=time(at)
            override fun weekday(at:Long)=day("EEEE",at)
            override fun days(from:Long,to:Long)=java.time.temporal.ChronoUnit.DAYS.between(java.time.Instant.ofEpochMilli(from).atZone(zone).toLocalDate(),java.time.Instant.ofEpochMilli(to).atZone(zone).toLocalDate()).toInt()
        })
        val start=WorkDay.startOfDay(now);val meeting=answer?.meeting
        // Hours are read from the clock, not from the time since midnight, so the line is right on the day the clocks change.
        val line=WorkDay.line(answer?.today.orEmpty(),meeting,now){at->if(at<start)0f else java.time.Instant.ofEpochMilli(at).atZone(zone).let{if(it.toLocalDate()!=java.time.Instant.ofEpochMilli(start).atZone(zone).toLocalDate())24f else it.hour+it.minute/60f}}
        WorkDayWidget(say,line,listOf(say.title,say.detail).filter{it.isNotBlank()}.joinToString(". "),full,look,meeting?.let{{if(!WorkMeeting.open(this,it))toast("Your Work calendar app cannot open this meeting from here")}},
            if(!meetings&&WorkMeeting.supported())turnOn else null,fill,interaction)
    }
    @Composable private fun WorkMeetingDialog(close:()->Unit){
        observeSettings()
        val on=prefs.getBoolean(WorkMeeting.ENABLED,false)&&WorkMeeting.granted(this)
        GlassDialog(onDismissRequest=close,title={Text("Next Work meeting")},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text(if(on)"On. Workday shows today's meetings and the next one, up to 4 days ahead. Tap it to open your Work calendar." else "Show the next meeting from your Work calendar in the Workday widget. Android will ask for calendar access.")
            Text("Android shares a Work calendar only when GoreeCloud Launcher is also installed in your Work profile and your organization allows it. The widget says when that is missing. Only your main Work calendar is included.",style=MaterialTheme.typography.bodySmall)
            Text("Only the title, time and place are read, only to show them here. They are not saved or sent.",style=MaterialTheme.typography.bodySmall)
        }},confirmButton={TextButton(onClick={close();showWorkMeeting(!on)}){Text(if(on)"Turn off" else "Turn on")}},dismissButton={TextButton(onClick=close){Text("Cancel")}})
    }
    @Composable private fun CardStyleDialog(card:String,close:()->Unit){
        observeSettings()
        val current=HomeSurface.of(prefs.all,card);val picture=cardPicture("blur",card in WorkSpace.widgets||isWorkPage(HomeCompanions.page(prefs.all,card)))
        GlassDialog(onDismissRequest=close,title={Text(if(card in WorkSpace.widgets)"Work widget style" else HomeCompanions.titles.getValue(card)+" style")},text={
            Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
                HomeSurface.choices(card).forEach{(id,label)->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).selectable(selected=id==current,role=androidx.compose.ui.semantics.Role.RadioButton,onClick={prefs.edit{putString(HomeSurface.key(card),id)};revision++}).padding(4.dp).heightIn(min=52.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        Box(Modifier.size(92.dp,48.dp).clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(Color(0xFFB7D3C6),Color(0xFF3C6E86),Color(0xFF2A2F55)))).padding(6.dp)){
                            Box(Modifier.fillMaxSize().homeSurface(id,9.dp,picture),contentAlignment=Alignment.Center){Text("Aa",color=HomeSurface.ink(id),style=MaterialTheme.typography.labelLarge.copy(shadow=HomeSurface.shadow(id)))}
                        }
                        Text(label,Modifier.weight(1f),style=MaterialTheme.typography.titleSmall)
                        RadioButton(selected=id==current,onClick=null)
                    }
                }
                if(card==HomeCompanions.GLANCE)Text("Weather picture shows the current weather when it is set up.",style=MaterialTheme.typography.bodySmall)
            }
        },confirmButton={TextButton(onClick=close){Text("Done")}})
    }
    @Composable private fun CompanionMovePageRoute(target:String,count:Int,back:()->Unit,moved:(Int)->Unit){
        Menu(if(target==HomeCompanions.GLANCE)"Move GoreeCloud Glance" else "Move default folder",back,(0 until count).filter{it!=HomeCompanions.page(prefs.all,target)}.map{destination->
            val name=pageTitle(destination)
            (if(twoHomes())name else "Page ${destination+1} · $name") to {
                if(moveCompanionFolder(target,destination))moved(destination)
                else toast("Could not move this item")
            }
        })
    }
    @Composable private fun CompanionFolderRoute(target:String,size:Int,shape:String,locked:Boolean,count:Int,open:(String)->Unit){
        FolderContents(HomeCompanions.titles.getValue(target),companionMembers(target),size,shape,{open("")},{key->open("");launchApp(key)},
            {},{},{setHomeCompanion(target,false);open("")},
            if(!locked&&count>1){{open("companionMovePage")}}else null,style={open("folderAppearance")},editable=!locked,live=true)
    }
    @Composable private fun UserFolderPanel(id:String,page:Int,size:Int,shape:String,locked:Boolean,count:Int,open:(String)->Unit){
        val members=list("members_$id")
        var transferMember by remember(id){mutableStateOf<String?>(null)}
        FolderContents(prefs.getString("name_$id","Folder").orEmpty(),members,size,shape,{open("")},{key->open("");launchApp(key)},
            {if(allowLayoutEdit())open("editFolder")},{if(allowLayoutEdit())open("folderOrder")},{if(allowLayoutEdit())open("removeFolder")},
            if(count>1&&!locked){{open("movePage")}}else null,style={open("folderAppearance")},editable=!locked,
            removeMember={member->if(removeFolderMember(page,id,member))open("")},
            moveMember={member,destination->if(placeShortcut(member,"member:$id",if(destination=="dock")"dock" else "page:$page",Int.MAX_VALUE))open("")},
            folderSource="member:$id",canTransfer={member->!locked&&folderTransferTargets(id,member).isNotEmpty()},
            transferMemberToFolder={member->transferMember=member})
        transferMember?.let{member->
            val targets=folderTransferTargets(id,member)
            Menu("Move to folder",{transferMember=null},targets.map{target->
                val name=prefs.getString("name_${target.key}","Folder").orEmpty()
                val pageName=pageTitle(target.page)
                "$name · $pageName · Position ${target.slot+1}" to {
                    if(transferFolderMember(member,id,target)){transferMember=null;open("")}
                    else toast("Could not move to folder")
                }
            })
        }
    }
    @OptIn(ExperimentalLayoutApi::class)
    @Composable private fun FolderContents(name:String,members:List<String>,size:Int,shape:String,close:()->Unit,launch:(String)->Unit,edit:()->Unit,reorder:()->Unit,remove:()->Unit,move:(()->Unit)?,style:()->Unit={},editable:Boolean=true,live:Boolean=false,removeMember:((String)->Unit)?=null,moveMember:((String,String)->Unit)?=null,folderSource:String?=null,canTransfer:((String)->Boolean)?=null,transferMemberToFolder:((String)->Unit)?=null){
        val settings=FolderPreferences.from(prefs.all)
        val scheme=MaterialTheme.colorScheme
        val visible=orderedFolderMembers(members)
        val names=(apps+workIndex.values+pinIndex.values).associate{it.key to it.label}
        var query by remember(name){mutableStateOf("")}
        val filtered=if(settings.search)FolderPreferences.filtered(visible,names,query) else visible
        val expanded=settings.window=="expanded"
        @Composable fun MemberTile(k:String,tileHeight:Dp,ink:Color){
            val a=app(k)?:return
            var actionsOpen by remember(k){mutableStateOf(false)}
            Box{
                AppTile(a,size,settings.labels,ink,{launch(k)},{actionsOpen=true},tileHeight=tileHeight,dragOrigin=folderSource?.takeIf{editable&&!live},folderLabel=true)
                GlassDropdown(expanded=actionsOpen,onDismissRequest={actionsOpen=false}){
                    if(editable&&!live&&removeMember!=null)DropdownMenuItem(text={Text("Remove from folder")},leadingIcon={Glyph("minus",scheme.onSurfaceVariant)},
                        onClick={actionsOpen=false;removeMember(k)})
                    if(editable&&!live&&moveMember!=null){
                        DropdownMenuItem(text={Text("Move to home screen")},leadingIcon={Glyph("home",scheme.onSurfaceVariant)},onClick={actionsOpen=false;moveMember(k,"home")})
                        DropdownMenuItem(text={Text("Move to dock")},leadingIcon={Glyph("pin",scheme.onSurfaceVariant)},onClick={actionsOpen=false;moveMember(k,"dock")})
                    }
                    if(editable&&!live&&transferMemberToFolder!=null&&canTransfer?.invoke(k)==true)
                        DropdownMenuItem(text={Text("Move to folder")},leadingIcon={Glyph("folder",scheme.onSurfaceVariant)},onClick={actionsOpen=false;transferMemberToFolder(k)})
                    DropdownMenuItem(text={Text("App info")},leadingIcon={Glyph("info",scheme.onSurfaceVariant)},onClick={actionsOpen=false;close();appInfo(k)})
                    if(actionsOpen&&removable(k)!=null)DropdownMenuItem(text={Text(AppRemoval.LABEL,color=scheme.error)},leadingIcon={Glyph("trash",scheme.error)},onClick={actionsOpen=false;close();uninstall(k)})
                }
            }
        }
        // User-created folders share Activity coordinates with Home and dock.
        // Live companion folders retain native dialog focus; both reuse the same panel.
        val panel:@Composable ()->Unit={
            BoxWithConstraints(Modifier.fillMaxSize().then(if(folderSource!=null)Modifier.background(Color.Black.copy(alpha=if(expanded).38f else .12f)) else Modifier).safeDrawingPadding().imePadding()){
                val viewportHeight=maxHeight
                val viewportWidth=maxWidth
                val panelWidth=minOf(viewportWidth-16.dp,480.dp)
                val material=folderMaterial(settings,scheme)
                val ink=material.ink
                val gapPx=with(LocalDensity.current){8.dp.roundToPx()}
                val content:@Composable ()->Unit={
                    Surface(shape=RoundedCornerShape(30.dp),color=Color.Transparent,contentColor=ink,
                        modifier=Modifier.width(panelWidth).heightIn(max=viewportHeight.coerceAtLeast(1.dp)).folderPanelSurface(RoundedCornerShape(30.dp),material,if(expanded)2.dp else 8.dp)
                            .semantics{paneTitle=if(expanded)"Expanded folder" else "Compact folder";isTraversalGroup=true}){
                        BoxWithConstraints(Modifier.padding(horizontal=12.dp,vertical=10.dp)){
                            val columns=FolderPreferences.effectiveColumns(settings.columns,maxWidth.value.toInt(),LocalDensity.current.fontScale)
                            val tileHeight=FolderPreferences.tileHeight(size,settings.labels,expanded,LocalDensity.current.fontScale).dp
                            var actionsOpen by remember(name){mutableStateOf(false)}
                            Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(if(expanded)6.dp else 2.dp)){
                                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                                    Text(name,color=ink,style=if(expanded)MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                                        fontWeight=if(expanded)FontWeight.Normal else FontWeight.SemiBold,modifier=Modifier.weight(1f),maxLines=2,overflow=TextOverflow.Ellipsis)
                                    if(editable&&!live)IconButton(onClick=edit,modifier=Modifier.semantics{contentDescription="Edit folder apps"}){Glyph("plus",ink)}
                                    if(visible.isNotEmpty()||editable)Box{
                                        IconButton(onClick={actionsOpen=true},modifier=Modifier.semantics{contentDescription="Folder actions"}){Glyph("more",ink)}
                                        GlassDropdown(expanded=actionsOpen,onDismissRequest={actionsOpen=false}){
                                            if(editable&&!live){
                                                DropdownMenuItem(text={Text("Edit apps")},onClick={actionsOpen=false;edit()})
                                                DropdownMenuItem(text={Text("Reorder")},onClick={actionsOpen=false;reorder()})
                                            }
                                            if(editable)DropdownMenuItem(text={Text("Appearance")},onClick={actionsOpen=false;style()})
                                            if(editable&&move!=null)DropdownMenuItem(text={Text("Move page")},onClick={actionsOpen=false;move()})
                                            if(visible.isNotEmpty())DropdownMenuItem(text={Text("Open first app")},onClick={actionsOpen=false;launch(visible.first())})
                                            if(editable)DropdownMenuItem(text={Text(if(live)"Remove from Home" else "Remove",color=scheme.error)},onClick={actionsOpen=false;remove()})
                                        }
                                    }
                                    IconButton(onClick=close,modifier=Modifier.semantics{contentDescription="Close folder"}){Glyph("close",ink)}
                                }
                                if(settings.search)LauncherSearchField(query,{query=it.take(120)},Modifier.fillMaxWidth(),"Find apps in folder",
                                    {Glyph("search",scheme.onSurfaceVariant,20.dp)},{GlyphButton("Clear folder search","close"){query=""}})
                                if(filtered.isEmpty())Text(if(query.isBlank())"No matching installed apps" else "No matching apps",Modifier.padding(vertical=12.dp),color=ink)
                                else if(settings.scroll=="horizontal"){
                                    val rows=minOf(settings.rows.takeIf{it>0}?:if(expanded)5 else 4,maxOf(1,(filtered.size+columns-1)/columns))
                                    val pages=rememberPagerState(pageCount={(filtered.size+columns*rows-1)/(columns*rows)})
                                    val scope=rememberCoroutineScope()
                                    val controls:@Composable ()->Unit={
                                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
                                            IconButton(enabled=pages.currentPage>0,onClick={scope.launch{pages.animateScrollToPage(pages.currentPage-1)}},modifier=Modifier.semantics{contentDescription="Previous folder page"}){Glyph("back",ink.copy(alpha=if(pages.currentPage>0)1f else .45f))}
                                            Text("${pages.currentPage+1} / ${pages.pageCount}",color=ink,style=MaterialTheme.typography.labelMedium)
                                            IconButton(enabled=pages.currentPage+1<pages.pageCount,onClick={scope.launch{pages.animateScrollToPage(pages.currentPage+1)}},modifier=Modifier.semantics{contentDescription="Next folder page"}){Glyph("forward",ink.copy(alpha=if(pages.currentPage+1<pages.pageCount)1f else .45f))}
                                        }
                                    }
                                    if(!expanded)controls()
                                    HorizontalPager(state=pages,modifier=Modifier.fillMaxWidth().height(tileHeight*rows).weight(1f,fill=false)){
                                        pageIndex->Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                                            filtered.drop(pageIndex*columns*rows).take(columns*rows).chunked(columns).forEach{row->
                                                Row(Modifier.fillMaxWidth()){
                                                    row.forEach{k->Box(Modifier.weight(1f)){MemberTile(k,tileHeight,ink)}}
                                                    repeat(columns-row.size){Spacer(Modifier.weight(1f))}
                                                }
                                            }
                                        }
                                    }
                                    if(expanded)controls()
                                }else {
                                    val gridRows=(filtered.size+columns-1)/columns
                                    val gridHeight=(tileHeight*(if(settings.rows>0)minOf(gridRows,settings.rows) else gridRows)).coerceAtMost(viewportHeight*.78f)
                                    LazyVerticalGrid(GridCells.Fixed(columns),Modifier.fillMaxWidth().height(gridHeight).weight(1f,fill=false)){
                                        items(filtered,key={it}){k->MemberTile(k,tileHeight,ink)}
                                    }
                                }
                            }
                        }
                    }
                }
                Box(Modifier.matchParentSize()
                    .clickable(interactionSource=remember{MutableInteractionSource()},indication=null,onClick=close).clearAndSetSemantics{})
                Layout(content=content,modifier=Modifier.fillMaxSize()){measurables,constraints->
                    val child=measurables.single().measure(constraints.copy(minWidth=0,minHeight=0))
                    val w=constraints.maxWidth;val h=constraints.maxHeight
                    val (x,y)=LauncherPresentation.folderPosition(w,h,child.width,child.height,gapPx)
                    layout(w,h){child.place(x,y)}
                }
            }
        }
        if(folderSource!=null){
            BackHandler(onBack=close)
            panel()
        }else Dialog(onDismissRequest=close,properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false,dismissOnClickOutside=false)){
            val provider=androidx.compose.ui.platform.LocalView.current.parent as? androidx.compose.ui.window.DialogWindowProvider
            SideEffect{provider?.window?.setDimAmount(if(expanded).38f else .12f)}
            panel()
        }
    }

    @Composable private fun FolderEditor(title:String,initial:String,initialMembers:List<String>,close:()->Unit,save:(String,List<String>)->Unit) {
        var name by remember{mutableStateOf(initial)}
        var members by remember{mutableStateOf(initialMembers)}
        var filter by remember{mutableStateOf("")}
        GlassDialog(onDismissRequest=close,title={Text(title)},text={Column {
            OutlinedTextField(name,{name=it.take(40)},label={Text("Folder name")},singleLine=true)
            OutlinedTextField(filter,{filter=it},label={Text("Find apps")},singleLine=true)
            LazyColumn(Modifier.heightIn(max=300.dp)){
                val choices=homeApps().filter{it.label.contains(filter,true)}
                items(choices.size){i->val a=choices[i];Row(Modifier.fillMaxWidth().clickable{members=Workspace.toggle(members,a.key,40)},verticalAlignment=Alignment.CenterVertically){Checkbox(a.key in members,{members=Workspace.toggle(members,a.key,40)});Text(a.label)}}
            }
        }},confirmButton={TextButton(enabled=Personalization.validText(name.trim(),40)&&members.isNotEmpty(),onClick={save(name.trim(),members)}){Text("Save")}},dismissButton={TextButton(onClick=close){Text("Cancel")}})
    }
}
