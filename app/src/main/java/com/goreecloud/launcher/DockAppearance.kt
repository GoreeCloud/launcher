package com.goreecloud.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Shared dock material for the Home, editor preview and settings swatches.
 * Frost shows a softened copy of the launcher wallpaper, never a screen capture. */
internal fun dockInk(style:String)=if(DockLayout.darkInk(style))Color(0xFF14222C) else Color.White

internal fun Modifier.dockMaterial(radius:Dp,style:String,darkSurface:Color,softened:Boolean=false):Modifier{
    val resolved=DockLayout.style(style)
    if(resolved=="transparent")return this
    val shape=RoundedCornerShape(radius)
    val clipped=clip(shape)
    if(resolved=="solid")return clipped.background(darkSurface)
    if(resolved=="light")return clipped.background(Color(0xFFF5F7FA)).border(1.dp,Color.White,shape)
    val (colors,edge)=when(resolved){
        "frosted"->(if(softened)listOf(Color(0xA8F2F7FA),Color(0xA0DDE8EE)) else listOf(Color(0xD9F6F9FB),Color(0xCCDDE7EC))) to listOf(Color.White.copy(alpha=.95f),Color.White.copy(alpha=.35f))
        "dark"->listOf(Color(0xE91D2732),Color(0xF00E151D)) to listOf(Color.White.copy(alpha=.18f),Color.White.copy(alpha=.06f))
        "tinted"->listOf(Color(0xE3205260),Color(0xEB15343F)) to listOf(Color(0xB38EDBE8),Color(0x4068A9B8))
        "clear_glass"->listOf(Color.White.copy(alpha=.17f),darkSurface.copy(alpha=.12f)) to listOf(Color.White.copy(alpha=.46f),Color.White.copy(alpha=.12f))
        else->listOf(darkSurface.copy(alpha=.30f),darkSurface.copy(alpha=.40f)) to listOf(Color.White.copy(alpha=.14f),Color.White.copy(alpha=.14f))
    }
    return clipped.background(Brush.verticalGradient(colors)).border(1.dp,Brush.verticalGradient(edge),shape)
}

@Composable
internal fun DockAppearancePicker(selected:String,darkSurface:Color,close:()->Unit,select:(String)->Unit){
    GlassDialog(onDismissRequest=close,title={Text("Dock appearance")},text={
        LazyColumn(Modifier.heightIn(max=420.dp).selectableGroup().semantics{contentDescription="Dock style choices"},verticalArrangement=Arrangement.spacedBy(4.dp)){
            items(DockLayout.styles.size,key={DockLayout.styles.keys.elementAt(it)}){i->
                val (id,label)=DockLayout.styles.entries.elementAt(i)
                val active=id==selected
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .selectable(selected=active,role=Role.RadioButton,onClick={select(id)})
                    .semantics{contentDescription="Dock style: "+label}
                    .padding(horizontal=4.dp,vertical=6.dp).heightIn(min=56.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    Box(Modifier.size(width=82.dp,height=48.dp).clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF547B85),Color(0xFF242D43))))
                        .padding(4.dp),contentAlignment=Alignment.Center){
                        Row(Modifier.fillMaxWidth().dockMaterial(8.dp,id,darkSurface).padding(5.dp),
                            horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically){
                            repeat(3){Box(Modifier.size(8.dp).clip(CircleShape).background(dockInk(id)))}
                        }
                    }
                    Column(Modifier.weight(1f)){
                        Text(label,style=MaterialTheme.typography.titleSmall)
                        Text(DockLayout.styleDetail(id),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    RadioButton(selected=active,onClick=null)
                }
            }
        }
    },confirmButton={TextButton(onClick=close){Text("Close")}})
}
