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

/** Three tiles: what is waiting, what comes next, and the four Work apps that matter now. */
@Composable internal fun WorkBriefCard(access:Boolean,headline:String,apps:List<BriefApp>,meeting:String?,openMeeting:(()->Unit)?,style:String,picture:ImageBitmap?,glyph:@Composable (String,Color)->Unit,
    launch:(String)->Unit,allow:()->Unit,pause:()->Unit,interaction:Modifier){
    val ink=HomeSurface.ink(style);val soft=ink.copy(alpha=.92f);val accent=HomeSurface.accent("waiting",style)
    Row(Modifier.fillMaxSize().padding(4.dp).then(interaction).semantics{contentDescription="Work Brief";stateDescription=headline},horizontalArrangement=Arrangement.spacedBy(TILE_GAP)){
        Column(Modifier.weight(1.32f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(TILE_GAP)){
            WidgetTile(style,picture,Modifier.fillMaxWidth().weight(1.6f)){
                Column(Modifier.fillMaxSize().padding(horizontal=18.dp,vertical=10.dp),verticalArrangement=Arrangement.SpaceBetween){
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
                        glyph("briefcase",if(access)accent else ink);Text("Work Brief",color=soft,style=MaterialTheme.typography.titleSmall,maxLines=1,modifier=Modifier.weight(1f))
                    }
                    if(!access)Text("Turn on counts",color=ink,style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.SemiBold,maxLines=1,textAlign=androidx.compose.ui.text.style.TextAlign.Center,
                        modifier=Modifier.fillMaxWidth().clip(CircleShape).background(ink.copy(alpha=.16f)).clickable(role=Role.Button,onClickLabel="Turn on notification counts",onClick=allow).padding(horizontal=12.dp,vertical=9.dp))
                    else Text(headline,color=ink,style=MaterialTheme.typography.titleLarge.copy(fontSize=19.sp,lineHeight=23.sp,letterSpacing=(-.2).sp),fontWeight=FontWeight.SemiBold,maxLines=2,overflow=TextOverflow.Ellipsis)
                }
            }
            // The next meeting, or the reason there is none to show; without meetings, the way to stop for the day.
            val action=openMeeting?:pause.takeIf{meeting==null}
            WidgetTile(style,picture,Modifier.fillMaxWidth().weight(1f)){
                Row(Modifier.fillMaxSize().then(if(action!=null)Modifier.clickable(role=Role.Button,onClick=action) else Modifier)
                    .then(if(openMeeting!=null)Modifier.semantics(mergeDescendants=true){contentDescription="Next meeting: $meeting"} else Modifier).padding(horizontal=18.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    glyph(if(meeting!=null)"clock" else "moon",ink)
                    Text(meeting?:"Pause Work",color=ink,style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.SemiBold,maxLines=if(openMeeting==null)2 else 1,overflow=TextOverflow.Ellipsis)
                }
            }
        }
        WidgetTile(style,picture,Modifier.weight(1f).fillMaxHeight()){
            Column(Modifier.fillMaxSize().padding(8.dp),verticalArrangement=Arrangement.SpaceEvenly){
                (0 until 2).forEach{row->Row(Modifier.fillMaxWidth().weight(1f)){
                    (0 until 2).forEach{column->val app=apps.getOrNull(row*2+column)
                        if(app==null)Spacer(Modifier.weight(1f)) else BriefIcon(app,ink,accent,style,Modifier.weight(1f).fillMaxHeight()){launch(app.key)}
                    }
                }}
            }
        }
    }
}
@Composable private fun BriefIcon(app:BriefApp,ink:Color,accent:Color,style:String,modifier:Modifier,open:()->Unit){
    Box(modifier.clip(RoundedCornerShape(20.dp)).clickable(role=Role.Button,onClick=open)
        .semantics(mergeDescendants=true){contentDescription=if(app.count>0)"${app.label}, ${app.count} waiting" else "Open ${app.label}"},contentAlignment=Alignment.Center){
        Box{
            if(app.icon!=null)Image(app.icon,null,Modifier.padding(4.dp).size(44.dp)) else Text(app.label.take(1),color=ink,style=MaterialTheme.typography.titleLarge)
            if(app.count>0)Box(Modifier.align(Alignment.TopEnd).heightIn(min=20.dp).widthIn(min=20.dp).background(accent,CircleShape).padding(horizontal=5.dp),contentAlignment=Alignment.Center){
                Text(BadgeCounts.label(app.count),color=if(style=="frosted")Color.White else HomeSurface.dark,fontSize=12.sp,fontWeight=FontWeight.Bold,maxLines=1)}
        }
    }
}
