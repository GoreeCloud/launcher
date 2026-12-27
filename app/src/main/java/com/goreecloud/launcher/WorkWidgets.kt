package com.goreecloud.launcher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The look that the three Work widgets share. */
internal class WorkLook(val style:String,val picture:ImageBitmap?,val glyph:@Composable (String,Color,Dp)->Unit){
    val ink=HomeSurface.ink(style)
    val soft=ink.copy(alpha=.90f)
    val accent=HomeSurface.accent("waiting",style)
    /** The line around a count, in the color of the widget. */
    val edge=if(style=="frosted")Color.White else Color(0xFF241D1C)
    /** Text on [accent]. */
    val onAccent=if(style=="frosted")Color.White else Color(0xFF2A1A10)
}
/** Large type grows a little with the system text size, never past its place. */
@Composable private fun big(size:Float)=(size/LocalDensity.current.fontScale.coerceAtLeast(1f)*LocalDensity.current.fontScale.coerceIn(1f,1.15f)).sp
@Composable private fun Words(text:String,size:Float,color:Color,weight:FontWeight=FontWeight.Normal,modifier:Modifier=Modifier,lines:Int=1)=
    Text(text,modifier,color=color,style=TextStyle(fontSize=big(size),lineHeight=big(size*1.2f),fontWeight=weight),maxLines=lines,overflow=TextOverflow.Ellipsis)
@Composable private fun WorkTile(look:WorkLook,name:String,state:String,interaction:Modifier,content:@Composable BoxWithConstraintsScope.()->Unit)=
    Box(Modifier.fillMaxSize().padding(4.dp).then(interaction).semantics{contentDescription=name;stateDescription=state}){
        WidgetTile(look.style,look.picture,Modifier.fillMaxSize()){BoxWithConstraints(Modifier.fillMaxSize(),content=content)}
    }

@Composable private fun Countdown(ring:WorkDay.Ring,look:WorkLook,size:Dp,fill:()->Float){
    Box(Modifier.size(size),contentAlignment=Alignment.Center){
        Canvas(Modifier.fillMaxSize().padding(3.dp)){
            val stroke=Stroke(6.dp.toPx(),cap=StrokeCap.Round)
            drawCircle(look.ink.copy(alpha=.16f),style=stroke)
            if(ring.share>.005f)drawArc(look.accent,-90f,360f*ring.share*fill(),false,style=stroke)
        }
        Column(horizontalAlignment=Alignment.CenterHorizontally){
            Words(ring.value,if(size<70.dp)20f else 23f,look.ink,FontWeight.SemiBold);Words(ring.unit,11f,look.soft)
        }
    }
}
@Composable private fun DayLine(line:WorkDay.Line,look:WorkLook,labels:Boolean,twentyFour:Boolean){
    Canvas(Modifier.fillMaxWidth().height(16.dp).clearAndSetSemantics{}){
        val h=8.dp.toPx();val top=(size.height-h)/2;val round=CornerRadius(h/2)
        drawRoundRect(look.ink.copy(alpha=.14f),Offset(0f,top),Size(size.width,h),round)
        line.pieces.forEach{p->
            val x=p.from*size.width;val w=((p.to-p.from)*size.width).coerceAtLeast(h)
            drawRoundRect(when(p.kind){WorkDay.Kind.NEXT->look.accent;WorkDay.Kind.PAST->look.ink.copy(alpha=.30f);else->look.ink.copy(alpha=.58f)},Offset(x.coerceAtMost(size.width-w),top),Size(w,h),round)
        }
        line.now?.let{val w=3.dp.toPx();drawRoundRect(look.ink,Offset((it*size.width-w/2).coerceIn(0f,size.width-w),0f),Size(w,size.height),CornerRadius(w/2))}
    }
    if(labels)Row(Modifier.fillMaxWidth().padding(top=3.dp).clearAndSetSemantics{},horizontalArrangement=Arrangement.SpaceBetween){
        line.hours.forEach{Words(WorkDay.hourLabel(it,twentyFour),11.5f,look.ink.copy(alpha=.82f))}
    }
}
/** The next meeting with a countdown, and the whole workday as one line. [setUp] offers to show meetings while they are off. */
@Composable internal fun WorkDayWidget(say:WorkDay.Say,line:WorkDay.Line,spoken:String,twentyFour:Boolean,look:WorkLook,open:(()->Unit)?,setUp:(()->Unit)?,fill:()->Float,interaction:Modifier)=
    WorkTile(look,"Workday",spoken,interaction){
        val scale=LocalDensity.current.fontScale.coerceAtLeast(1f);val large=maxHeight>=128.dp*scale.coerceAtMost(1.3f)&&maxWidth>=250.dp
        val press=if(open!=null)Modifier.clickable(role=Role.Button,onClickLabel="Open meeting",onClick=open).semantics(mergeDescendants=true){contentDescription="Next meeting: $spoken"} else Modifier
        @Composable fun Offer()=Words("Show my meetings",14f,look.ink,FontWeight.SemiBold,Modifier.padding(top=8.dp).clip(CircleShape).background(look.ink.copy(alpha=.16f)).clickable(role=Role.Button,onClick=setUp!!).heightIn(min=36.dp).padding(horizontal=16.dp,vertical=9.dp))
        if(large)Column(Modifier.fillMaxSize().then(press).padding(start=20.dp,end=18.dp,top=16.dp,bottom=12.dp)){
            Row(horizontalArrangement=Arrangement.spacedBy(14.dp),verticalAlignment=Alignment.Top){
                Column(Modifier.weight(1f)){
                    Words(say.label,13.5f,look.soft,FontWeight.Medium);Spacer(Modifier.height(7.dp))
                    Words(say.title,if(say.title.length>19)20f else 23f,look.ink,FontWeight.SemiBold)
                    if(setUp!=null)Offer() else if(say.detail.isNotBlank())Words(say.detail,14.5f,look.soft,modifier=Modifier.padding(top=3.dp),lines=if(say.ring==null&&!say.free)2 else 1)
                }
                if(say.ring!=null)Countdown(say.ring,look,74.dp,fill)
                else if(say.free)Box(Modifier.size(52.dp).background(look.ink.copy(alpha=.13f),CircleShape),contentAlignment=Alignment.Center){look.glyph("check",look.ink,26.dp)}
            }
            Spacer(Modifier.weight(1f));DayLine(line,look,this@WorkTile.maxHeight>=150.dp*scale,twentyFour)
        }else Row(Modifier.fillMaxSize().then(press).then(if(setUp!=null)Modifier.clickable(role=Role.Button,onClickLabel="Show my meetings",onClick=setUp) else Modifier).padding(horizontal=14.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
            if(say.ring!=null)Countdown(say.ring,look,minOf(66.dp,this@WorkTile.maxHeight-16.dp),fill) else look.glyph(if(say.free)"check" else "clock",look.ink,24.dp)
            Column(Modifier.weight(1f)){
                Words(say.title,16f,look.ink,FontWeight.SemiBold,lines=2)
                val detail=if(setUp!=null)"Show my meetings" else say.short;if(detail.isNotBlank())Words(detail,12.5f,look.soft,modifier=Modifier.padding(top=2.dp),lines=if(this@WorkTile.maxWidth>=250.dp)1 else 2)
            }
        }
    }

/** How much is waiting, and the Work apps that matter now. */
@Composable internal fun WorkWaitingWidget(access:Boolean,total:Int,apps:List<BriefApp>,spoken:String,look:WorkLook,launch:(String)->Unit,allow:()->Unit,interaction:Modifier)=
    WorkTile(look,"Waiting",spoken,interaction){
        val flat=maxHeight<76.dp
        // In a low row the count is a little smaller, so that the icons keep their size.
        val low=maxHeight<96.dp
        val size=if(flat)minOf(40.dp,maxHeight-14.dp) else if(low)(maxHeight-47.dp).coerceIn(28.dp,40.dp) else (maxHeight-62.dp).coerceIn(34.dp,44.dp)
        @Composable fun Head()=Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
            when{
                !access->Words("Turn on counts",14f,look.ink,FontWeight.SemiBold,Modifier.clip(CircleShape).background(look.ink.copy(alpha=.16f)).clickable(role=Role.Button,onClickLabel="Turn on notification counts",onClick=allow).padding(horizontal=13.dp,vertical=if(low)2.dp else 6.dp))
                total==0->{look.glyph("check",look.accent,19.dp);Words("Nothing is waiting",14.5f,look.ink,FontWeight.Medium)}
                else->{Words(BadgeCounts.label(total),if(low)20f else 26f,look.ink,FontWeight.SemiBold,Modifier.alignByBaseline());Words("waiting",14.5f,look.soft,FontWeight.Medium,Modifier.alignByBaseline())}
            }
        }
        @Composable fun Apps(room:Dp)=Row(horizontalArrangement=Arrangement.spacedBy(11.dp)){
            apps.take(((room+11.dp)/(size+11.dp)).toInt().coerceIn(1,WorkBrief.SHOWN)).forEach{app->
                Box(Modifier.size(size).clip(RoundedCornerShape(size*.29f)).clickable(role=Role.Button){launch(app.key)}
                    .semantics(mergeDescendants=true){contentDescription=if(app.count>0)"${app.label}, ${app.count} waiting" else "Open ${app.label}"},contentAlignment=Alignment.Center){
                    if(app.icon!=null)Image(app.icon,null,Modifier.fillMaxSize()) else Words(app.label.take(1),20f,look.ink)
                }
            }
        }
        /** The counts stand on the corner of an icon and are drawn above all of them, so that nothing cuts them. */
        @Composable fun Counts(room:Dp)=Row(Modifier.clearAndSetSemantics{},horizontalArrangement=Arrangement.spacedBy(11.dp)){
            apps.take(((room+11.dp)/(size+11.dp)).toInt().coerceIn(1,WorkBrief.SHOWN)).forEach{app->Box(Modifier.size(size)){
                if(app.count>0)Box(Modifier.align(Alignment.TopEnd).offset(6.dp,(-6).dp).heightIn(min=22.dp).widthIn(min=22.dp).background(look.accent,CircleShape).border(2.dp,look.edge,CircleShape).padding(horizontal=6.dp),contentAlignment=Alignment.Center){Words(BadgeCounts.label(app.count),12f,look.onAccent,FontWeight.Bold)}
            }}
        }
        val room=maxWidth-32.dp
        if(flat)Row(Modifier.fillMaxSize().padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
            Box(Modifier.weight(1f)){Head()};if(this@WorkTile.maxWidth>=220.dp)Box{Apps(room*.5f);Counts(room*.5f)}
        }else Column(Modifier.fillMaxSize().padding(start=16.dp,end=12.dp,top=if(low)8.dp else 10.dp,bottom=if(low)9.dp else 11.dp),verticalArrangement=Arrangement.SpaceBetween){Head();Box{Apps(room);Counts(room)}}
    }

/** Turns Work off for the day. The switch is always on here, because a paused Work home has its own page with the way back. */
@Composable internal fun WorkSwitchWidget(look:WorkLook,pause:()->Unit,interaction:Modifier)=WorkTile(look,"Work switch","On. Tap to pause Work",interaction){
    val press=Modifier.fillMaxSize().clickable(role=Role.Switch,onClickLabel="Pause Work",onClick=pause)
    @Composable fun Toggle()=Box(Modifier.size(50.dp,30.dp).background(look.accent,CircleShape).padding(4.dp),contentAlignment=Alignment.CenterEnd){Box(Modifier.size(22.dp).background(look.onAccent,CircleShape))}
    if(maxWidth>=190.dp||maxHeight<70.dp)Row(press.padding(horizontal=if(maxWidth>=150.dp)18.dp else 12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
        look.glyph("briefcase",look.ink,22.dp);if(this@WorkTile.maxWidth>=170.dp)Words("Work is on",15.5f,look.ink,FontWeight.SemiBold,Modifier.weight(1f)) else Spacer(Modifier.weight(1f));Toggle()
    }else Column(press.padding(horizontal=14.dp,vertical=11.dp),verticalArrangement=Arrangement.SpaceBetween){
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){look.glyph("briefcase",look.ink,22.dp);Toggle()}
        Column{Words("Work is on",15f,look.ink,FontWeight.SemiBold);if(this@WorkTile.maxHeight>=92.dp)Words("Tap to pause",12.5f,look.soft)}
    }
}
