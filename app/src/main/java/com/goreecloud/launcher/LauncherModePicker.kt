package com.goreecloud.launcher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private val previewIcons=listOf(Color(0xFFF7C873),Color(0xFF9CD3FF),Color(0xFFF59CB5),Color(0xFFA6E3B4),Color(0xFFD0BCFF),Color(0xFFFFFFFF))

/** Schematic home screens drawn from the actual mode structure; no app names or personal content. */
private fun DrawScope.modePreview(mode:String){
    val w=size.width;val h=size.height
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF3C8C90),Color(0xFF0E3947))),cornerRadius=CornerRadius(w*.15f))
    val wave=Path().apply{moveTo(0f,h*.46f);cubicTo(w*.3f,h*.34f,w*.55f,h*.60f,w,h*.42f);lineTo(w,h*.80f);cubicTo(w*.6f,h*.92f,w*.35f,h*.66f,0f,h*.78f);close()}
    drawPath(wave,Color.White.copy(alpha=.07f))
    val margin=w*.12f;val inner=w-margin*2
    fun icon(col:Int,cols:Int,y:Float,index:Int){
        val cell=inner/cols
        drawCircle(previewIcons[index%previewIcons.size],w*.058f,Offset(margin+cell*(col+.5f),y))
    }
    fun pill(y:Float,height:Float,color:Color)=drawRoundRect(color,Offset(margin*.75f,y),Size(w-margin*1.5f,height),CornerRadius(height/2))
    fun dots(y:Float)=repeat(3){drawCircle(Color.White.copy(alpha=if(it==0).95f else .45f),w*.016f,Offset(w/2+(it-1)*w*.065f,y))}
    when(mode){
        LauncherLayoutMode.SEARCH->{
            pill(h*.84f,h*.085f,Color.White.copy(alpha=.94f))
            val c=Offset(margin*.75f+h*.05f,h*.8825f)
            drawCircle(Color(0xFF0E5663),w*.028f,c,style=androidx.compose.ui.graphics.drawscope.Stroke(w*.014f))
            drawLine(Color(0xFF0E5663),c+Offset(w*.022f,w*.022f),c+Offset(w*.045f,w*.045f),w*.014f,StrokeCap.Round)
        }
        LauncherLayoutMode.APPS->{
            repeat(6){row->repeat(4){icon(it,4,h*(.12f+row*.128f),row*4+it+row)}}
            dots(h*.91f)
        }
        else->{
            drawRoundRect(Color.White.copy(alpha=.22f),Offset(margin*.75f,h*.085f),Size(w-margin*1.5f,h*.11f),CornerRadius(w*.06f))
            repeat(2){row->repeat(4){icon(it,4,h*(.575f+row*.11f),row*4+it)}}
            dots(h*.775f)
            pill(h*.825f,h*.115f,Color.White.copy(alpha=.20f))
            repeat(4){icon(it,4,h*.8825f,it+2)}
        }
    }
}

/** Same accessible mode controls in setup, editor and settings. */
@Composable
internal fun LauncherModePicker(value:String,onSelect:(String)->Unit){
    val scheme=MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(16.dp)){
        Row(Modifier.fillMaxWidth().widthIn(max=420.dp).selectableGroup(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
            LauncherLayoutMode.labels.forEach{(id,title)->
                val selected=id==value
                Column(Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).selectable(selected=selected,role=Role.RadioButton,onClick={onSelect(id)})
                    .semantics{contentDescription="Layout mode: $title"}.padding(4.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){
                    Box(Modifier.fillMaxWidth().aspectRatio(.56f).then(if(selected)Modifier.border(2.5.dp,scheme.primary,RoundedCornerShape(20.dp)) else Modifier).padding(5.dp)){
                        Canvas(Modifier.fillMaxSize()){modePreview(id)}
                        if(selected)Canvas(Modifier.align(Alignment.TopEnd).padding(5.dp).size(22.dp)){
                            drawCircle(scheme.primary)
                            val u=size.width
                            drawLine(scheme.onPrimary,Offset(u*.28f,u*.52f),Offset(u*.44f,u*.67f),u*.09f,StrokeCap.Round)
                            drawLine(scheme.onPrimary,Offset(u*.44f,u*.67f),Offset(u*.72f,u*.36f),u*.09f,StrokeCap.Round)
                        }
                    }
                    Text(LauncherLayoutMode.short.getValue(id),style=MaterialTheme.typography.titleSmall,fontWeight=if(selected)FontWeight.Bold else FontWeight.Medium,
                        color=if(selected)scheme.primary else scheme.onSurfaceVariant,textAlign=TextAlign.Center,modifier=Modifier.clearAndSetSemantics{})
                }
            }
        }
        Text(LauncherLayoutMode.descriptions.getValue(LauncherLayoutMode.sanitize(value)),style=MaterialTheme.typography.bodyLarge,
            color=scheme.onSurface,minLines=2,modifier=Modifier.padding(horizontal=4.dp))
    }
}
