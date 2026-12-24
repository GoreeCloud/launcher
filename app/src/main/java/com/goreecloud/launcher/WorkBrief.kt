package com.goreecloud.launcher

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** What the Work home can say from this device alone: how many notifications wait in which app, never what they contain. */
internal object WorkBrief {
    const val SHOWN=4
    data class Waiting(val key:String,val count:Int)
    /** One entry per app, with the most waiting first. */
    fun waiting(counts:Map<String,Int>,serial:Long,keys:List<String>):List<Waiting> =keys
        .filter{WorkSpace.owns(it,serial)}.distinctBy{SearchDiscovery.component(it).substringBefore('/')}
        .mapNotNull{key->counts[BadgeCounts.key(SearchDiscovery.component(key).substringBefore('/'),serial)]?.takeIf{it>0}?.let{Waiting(key,it)}}
        .sortedByDescending{it.count}
    /** Work apps that were opened last. Only launches from this launcher are known. */
    fun recent(records:Map<String,UsageRank.Record>,keys:List<String>):List<String> =
        UsageRank.recommendations(keys.filter{it in records},emptySet(),records,"recent",SHOWN)
    /** Fills the free places with other Work apps, so the card is useful from the first day. */
    fun fill(recent:List<String>,keys:List<String>)=(recent+keys).distinct().take(SHOWN)
    /** Apps with notifications first, then others, so the row has no empty places. */
    fun row(waiting:List<Waiting>,others:List<String>)=(waiting+others.filter{key->waiting.none{it.key==key}}.map{Waiting(it,0)}).take(SHOWN)
    fun headline(access:Boolean,waiting:List<Waiting>):String{
        if(!access)return "Notification counts are off"
        val total=waiting.sumOf{it.count}
        return if(total==0)"Nothing is waiting" else "$total ${if(total==1)"notification" else "notifications"} in ${waiting.size} ${if(waiting.size==1)"app" else "apps"}"
    }
}
internal data class BriefApp(val key:String,val label:String,val icon:ImageBitmap?,val count:Int)

@Composable internal fun WorkBriefCard(access:Boolean,headline:String,apps:List<BriefApp>,waiting:Boolean,known:Boolean,meeting:String?,openMeeting:(()->Unit)?,style:String,picture:ImageBitmap?,glyph:@Composable (String,Color)->Unit,
    launch:(String)->Unit,allow:()->Unit,pause:()->Unit,interaction:Modifier){
    val ink=HomeSurface.ink(style)
    Column(Modifier.fillMaxSize().padding(4.dp).homeSurface(style,22.dp,picture).then(interaction)
        .semantics{contentDescription="Work Brief";stateDescription=headline}.padding(horizontal=14.dp,vertical=8.dp),verticalArrangement=Arrangement.SpaceBetween){
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
            glyph("briefcase",ink)
            Column(Modifier.weight(1f)){
                Text("Work Brief",color=ink,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold,maxLines=1)
                Text(headline,color=ink.copy(alpha=.92f),style=MaterialTheme.typography.bodySmall,maxLines=2,overflow=TextOverflow.Ellipsis)
            }
            if(!access)TextButton(onClick=allow,contentPadding=PaddingValues(horizontal=10.dp)){Text("Turn on",color=ink,fontWeight=FontWeight.SemiBold)}
            TextButton(onClick=pause,contentPadding=PaddingValues(horizontal=10.dp)){Text("Pause",color=ink)}
        }
        if(meeting!=null&&openMeeting!=null)Row(Modifier.fillMaxWidth().heightIn(min=48.dp).clip(RoundedCornerShape(14.dp)).clickable(role=Role.Button,onClick=openMeeting).semantics(mergeDescendants=true){contentDescription="Next meeting: $meeting"},
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
            glyph("clock",ink);Text(meeting,color=ink,style=MaterialTheme.typography.titleSmall,maxLines=1,overflow=TextOverflow.Ellipsis)
        }
        if(apps.isNotEmpty()){
            if(openMeeting==null)Text(meeting?:if(waiting)"Waiting first, then recent" else if(known)"Continue with" else "Work apps",color=ink.copy(alpha=.92f),style=MaterialTheme.typography.labelMedium)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                apps.forEach{app->
                    Row(Modifier.weight(1f).heightIn(min=48.dp).clip(RoundedCornerShape(14.dp)).background(ink.copy(alpha=.10f)).clickable(role=Role.Button,onClick={launch(app.key)})
                        .semantics(mergeDescendants=true){contentDescription=if(app.count>0)"${app.label}, ${app.count} waiting" else "Open ${app.label}"}.padding(horizontal=8.dp),
                        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center){
                        if(app.icon!=null)Image(app.icon,null,Modifier.size(30.dp)) else Text(app.label.take(1),color=ink)
                        if(app.count>0){Spacer(Modifier.width(6.dp));Box(Modifier.heightIn(min=20.dp).widthIn(min=20.dp).background(ink,CircleShape).padding(horizontal=5.dp),contentAlignment=Alignment.Center){
                            Text(BadgeCounts.label(app.count),color=if(style=="frosted")Color.White else HomeSurface.dark,fontSize=12.sp,fontWeight=FontWeight.Bold,maxLines=1)}}
                    }
                }
                repeat(WorkBrief.SHOWN-apps.size){Spacer(Modifier.weight(1f))}
            }
        }
    }
}
