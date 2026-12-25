package com.goreecloud.launcher

import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.os.Bundle
import android.os.Process
import android.os.UserManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Asks before an icon that another app offers goes to Home. Android opens this screen; nothing is added without the Add button. */
class PinRequestActivity:ComponentActivity(){
    private val raw by lazy{getSharedPreferences(LauncherWidgets.PREFS,Context.MODE_PRIVATE)}
    private val prefs by lazy{ScopedPreferences(raw)}
    private var busy by mutableStateOf(false)
    /** A place the icon can go to, in the words of the launcher. */
    private data class Place(val page:Int,val name:String)
    private data class Owner(val name:String,val icon:Bitmap?)

    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        val apps=getSystemService(LauncherApps::class.java)
        val request=if(intent?.action==LauncherApps.ACTION_CONFIRM_PIN_SHORTCUT)runCatching{apps.getPinItemRequest(intent)}.getOrNull() else null
        val info=request?.takeIf{it.requestType==LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT&&runCatching{it.isValid}.getOrDefault(false)}?.shortcutInfo
        if(request==null||info==null){leave("This request is no longer valid");return}
        enableEdgeToEdge(statusBarStyle=SystemBarStyle.auto(android.graphics.Color.TRANSPARENT,android.graphics.Color.TRANSPARENT),navigationBarStyle=SystemBarStyle.auto(android.graphics.Color.TRANSPARENT,android.graphics.Color.TRANSPARENT))
        if(android.os.Build.VERSION.SDK_INT>=29)window.isNavigationBarContrastEnforced=false
        window.softenBehind(true,resources.displayMetrics.density)
        val all=prefs.all
        val own=info.userHandle==Process.myUserHandle()
        val serial=if(own)null else getSystemService(UserManager::class.java).getSerialNumberForUser(info.userHandle).takeIf{it>=0}
        val key=PinnedShortcuts.key(info.`package`,info.id,serial)
        val work=!own
        val refusal=when{
            !raw.getBoolean("seeded",false)->"Finish setting up GoreeCloud Launcher first."
            work&&(serial==null||serial!=WorkSpace.serial(raw.all))->"This app belongs to another profile. Set up its home in GoreeCloud Launcher first."
            key in PinnedShortcuts.used(raw.all)->"It is already on your Home."
            all[WorkspaceEditLock.KEY]==true->"Home and dock are locked. Unlock them in Launcher Settings first."
            else->null
        }
        val places=if(refusal!=null)emptyList() else pages(all,work).filter{HomePages.add(all,it.page,key)!=null}
        val problem=refusal?:if(places.isEmpty())"There is no free place. Remove something from Home first." else null
        setContent{
            val light=raw.getBoolean("light_drawer",true)
            MaterialTheme(colorScheme=launcherColorScheme(this,light)){
                val icon by produceState<Bitmap?>(null){value=withContext(Dispatchers.IO){PinnedShortcuts.picture(this@PinRequestActivity,info)}}
                val owner by produceState(Owner("",null)){value=withContext(Dispatchers.IO){runCatching{
                    val app=apps.getApplicationInfo(info.`package`,0,info.userHandle)
                    Owner(app.loadLabel(packageManager).toString().trim().take(80),app.loadIcon(packageManager).toBitmap(96,96))
                }.getOrDefault(Owner(info.`package`,null))}}
                Sheet(PinnedShortcuts.label(info),icon,owner,places,problem,work,::finish){place->
                    if(!busy){busy=true;lifecycleScope.launch{
                        val result=withContext(Dispatchers.IO){PinnedShortcuts.add(applicationContext,request,info,key,place.page,prefs)}
                        leave(when(result){
                            PinnedShortcuts.Result.ADDED->"Added to ${place.name}"
                            PinnedShortcuts.Result.EXPIRED->"This request is no longer valid"
                            PinnedShortcuts.Result.FULL->"There is no free place there"
                            PinnedShortcuts.Result.FAILED->"The icon could not be saved"
                        })
                    }}
                }
            }
        }
    }
    private fun leave(text:String){Toast.makeText(this,text,Toast.LENGTH_SHORT).show();finish()}
    private fun pages(all:Map<String,*>,work:Boolean):List<Place>{
        if(HomePages.twoHomes(all))return listOf(if(work)Place(WorkSpace.PAGE,"Work Home") else Place(WorkSpace.PERSONAL_PAGE,"Personal Home"))
        val main=HomeDefaults.primaryPage(all)
        return (0 until HomeDefaults.pageCount(all)).sortedByDescending{it==main}.map{Place(it,HomePageSettings.title(it,all[HomePageSettings.nameKey(it)] as? String,main))}
    }

    @Composable private fun Sheet(name:String,icon:Bitmap?,owner:Owner,places:List<Place>,problem:String?,work:Boolean,cancel:()->Unit,add:(Place)->Unit){
        var chosen by rememberSaveable{mutableIntStateOf(0)}
        var choosing by rememberSaveable{mutableStateOf(false)}
        val place=places.getOrNull(chosen)?:places.firstOrNull()
        Box(Modifier.fillMaxSize().pointerInput(Unit){detectTapGestures{cancel()}},contentAlignment=Alignment.BottomCenter){GlassTheme{AskTheme{
            Column(Modifier.safeDrawingPadding().padding(12.dp).widthIn(max=520.dp).fillMaxWidth().glass(RoundedCornerShape(30.dp))
                .pointerInput(Unit){awaitEachGesture{awaitFirstDown(requireUnconsumed=false).consume()}}.semantics{paneTitle="Add to Home"}
                .verticalScroll(rememberScrollState()).padding(start=18.dp,end=18.dp,top=20.dp,bottom=14.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
                Text(if(problem==null)"Add to Home?" else "Add to Home",Modifier.semantics{heading()},style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold)
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)){
                    Box(Modifier.size(70.dp)){
                        if(icon!=null)Image(icon.asImageBitmap(),null,Modifier.size(64.dp))
                        else Box(Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.primary),contentAlignment=Alignment.Center){Text(name.take(1),color=MaterialTheme.colorScheme.onPrimary,style=MaterialTheme.typography.headlineSmall)}
                        owner.icon?.let{Image(it.asImageBitmap(),null,Modifier.align(Alignment.BottomEnd).size(26.dp))}
                    }
                    Column(Modifier.weight(1f)){
                        Text(name,style=MaterialTheme.typography.titleMedium,maxLines=2,overflow=TextOverflow.Ellipsis)
                        if(owner.name.isNotEmpty())Text("Asked by ${owner.name}"+if(work)", Work" else "",style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant,maxLines=2,overflow=TextOverflow.Ellipsis)
                    }
                }
                if(problem!=null)Text(problem,style=MaterialTheme.typography.bodyLarge)
                else if(place!=null)Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainer)){
                    Row(Modifier.fillMaxWidth().heightIn(min=60.dp).padding(horizontal=14.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(13.dp)){
                        Preview(work)
                        Column(Modifier.weight(1f)){
                            Text(place.name,style=MaterialTheme.typography.titleSmall,maxLines=1,overflow=TextOverflow.Ellipsis)
                            Text("First free place",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if(places.size>1)TextButton({choosing=!choosing},Modifier.semantics{contentDescription=if(choosing)"Close the list of pages" else "Change the page"}){Text(if(choosing)"Close" else "Change")}
                    }
                    if(choosing)places.forEachIndexed{index,item->
                        Row(Modifier.fillMaxWidth().heightIn(min=48.dp).clickable(role=Role.RadioButton){chosen=index;choosing=false}.semantics{selected=item==place}.padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically){
                            Text(item.name,Modifier.weight(1f),style=MaterialTheme.typography.bodyLarge,fontWeight=if(item==place)FontWeight.SemiBold else FontWeight.Normal)
                            if(item==place)Text("Chosen",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    if(problem!=null||place==null)Button(cancel,Modifier.weight(1f).heightIn(min=50.dp)){Text("Close")}
                    else{
                        OutlinedButton(cancel,Modifier.weight(1f).heightIn(min=50.dp),enabled=!busy){Text("Cancel")}
                        Button({add(place)},Modifier.weight(1.6f).heightIn(min=50.dp),enabled=!busy){Text("Add")}
                    }
                }
            }
        }}}
    }
    /** The same button color and outline as the photo screen; dark glass keeps its own. */
    @Composable private fun AskTheme(content:@Composable ()->Unit){
        val glass=MaterialTheme.colorScheme
        val scheme=if(raw.getBoolean("light_drawer",true))glass.copy(primary=Color(0xFF00677A),onPrimary=Color.White,outlineVariant=glass.onSurface.copy(alpha=.42f)) else glass.copy(outlineVariant=glass.onSurface.copy(alpha=.42f))
        MaterialTheme(colorScheme=scheme,shapes=MaterialTheme.shapes,typography=MaterialTheme.typography,content=content)
    }
    /** The wallpaper of that home, so that Personal and Work are told apart at a glance. */
    @Composable private fun Preview(work:Boolean){
        val index=remember{HomeWallpaper.design(HomeWallpaper.choice(raw.all,work),work)}
        val picture by produceState<Bitmap?>(null){if(index>=0)value=withContext(Dispatchers.IO){runCatching{WallpaperCollection.load(this@PinRequestActivity,index,102,132)}.getOrNull()}}
        picture?.let{Image(it.asImageBitmap(),null,Modifier.size(34.dp,44.dp).clip(RoundedCornerShape(10.dp)),contentScale=ContentScale.Crop)}
    }
}
