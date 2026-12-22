package com.goreecloud.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** All folder surfaces share this local material. No wallpaper capture or backdrop sampling. */
internal data class FolderMaterial(val colors:List<Color>,val ink:Color,val edge:Color?=null){
    /** Only an opaque material may cast a platform shadow; translucent ones would show it inside the panel. */
    val opaque:Boolean get()=colors.all{it.alpha>=1f}
}
internal fun folderMaterial(settings:FolderPreferences,scheme:ColorScheme):FolderMaterial{
    val tone=settings.tone
    val colors=when(tone){
        "dark"->listOf(Color(0xFF14222C))
        "themed"->listOf(scheme.surfaceContainerHigh)
        "frosted"->listOf(Color.White,Color(0xFFE3EDF2),Color(0xFFCAD8E0))
        "glass"->listOf(Color(0xFF283B49),Color(0xFF14222C))
        "lagoon"->listOf(Color(0xFFD5EDE9))
        "lavender"->listOf(Color(0xFFECE3F6))
        "rose"->listOf(Color(0xFFF6E2E8))
        "sand"->listOf(Color(0xFFF2E8D6))
        "mint"->listOf(Color(0xFFE0F0E4))
        else->listOf(Color.White)
    }
    // Keep the effective material alpha at least .72 so text stays readable over arbitrary wallpaper.
    val opacity=(FolderPreferences.opacity(settings.opacity)/100f * when(tone){"glass"->.90f;"frosted"->.78f;else->1f}).coerceAtLeast(.72f)
    val ink=if(tone=="themed")scheme.onSurface else if(colors.first().luminance()>.45f)Color.Black else Color.White
    val edge=if(tone=="frosted"||tone=="glass")Color.White.copy(alpha=.65f) else null
    return FolderMaterial(colors.map{it.copy(alpha=opacity)},ink,edge)
}
/** Closed folders carry icons only, so frosted glass can show more wallpaper than an open panel with text. */
internal fun FolderMaterial.closed(tone:String)=if(tone!="frosted")this else copy(colors=colors.map{it.copy(alpha=it.alpha*.58f)})
internal fun Modifier.folderMaterial(shape:Shape,material:FolderMaterial):Modifier{
    val clipped=clip(shape)
    val painted=if(material.colors.size==1)clipped.background(material.colors.first()) else clipped.background(Brush.verticalGradient(material.colors))
    return material.edge?.let{painted.border(1.dp,it,shape)}?:painted
}

/** Draw the shadow behind the material. Elevation on a transparent Surface paints it over the folder color. */
internal fun Modifier.folderPanelSurface(shape:Shape,material:FolderMaterial,elevation:Dp):Modifier=
    (if(material.opaque)shadow(elevation,shape) else this).folderMaterial(shape,material)

@Composable
internal fun FolderSurfacePicker(initial:FolderPreferences,close:()->Unit,save:(String,Int)->Unit){
    var tone by remember(initial){mutableStateOf(initial.tone)}
    var opacity by remember(initial){mutableIntStateOf(initial.opacity)}
    val scheme=MaterialTheme.colorScheme
    val material=folderMaterial(initial.copy(tone=tone,opacity=opacity),scheme)
    GlassDialog(onDismissRequest=close,title={Text("Folder surface")},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
            Box(Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF527987),Color(0xFF29354B))))
                .padding(10.dp),contentAlignment=Alignment.Center){
                Column(Modifier.fillMaxWidth().folderMaterial(RoundedCornerShape(20.dp),material).padding(10.dp),
                    horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(6.dp)){
                    Text("Folder preview",color=material.ink,style=MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                        listOf(Color(0xFF528ACE),Color(0xFF4AA887),Color(0xFFBA80CA)).forEach{color->
                            Box(Modifier.size(24.dp).clip(RoundedCornerShape(7.dp)).background(color))
                        }
                    }
                }
            }
            Text("Opacity",style=MaterialTheme.typography.titleSmall)
            Row(Modifier.horizontalScroll(rememberScrollState()).selectableGroup(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                for(value in listOf(80,85,90,95,100))FilterChip(selected=opacity==value,onClick={opacity=value},
                    label={Text("$value%")},modifier=Modifier.semantics{contentDescription="Folder opacity $value percent"})
            }
            Text("Material and color",style=MaterialTheme.typography.titleSmall)
            Column(Modifier.selectableGroup()){
                FolderPreferences.tones.forEach{(id,label)->
                    val swatch=folderMaterial(initial.copy(tone=id,opacity=opacity),scheme)
                    Row(Modifier.fillMaxWidth().heightIn(min=48.dp).clip(RoundedCornerShape(12.dp))
                        .selectable(selected=tone==id,role=Role.RadioButton,onClick={tone=id})
                        .semantics{contentDescription="Folder surface: "+label}.padding(horizontal=4.dp,vertical=4.dp),
                        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                        Box(Modifier.size(42.dp,28.dp).background(Color(0xFF527987),RoundedCornerShape(8.dp))
                            .padding(2.dp).folderMaterial(RoundedCornerShape(6.dp),swatch))
                        Text(label,modifier=Modifier.weight(1f))
                        RadioButton(selected=tone==id,onClick=null)
                    }
                }
            }
            Text("Frosted and Soft glass are translucent. Android 12 and later also softens what is behind an open folder.",style=MaterialTheme.typography.bodySmall,color=glassScheme().onSurfaceVariant)
        }
    },confirmButton={TextButton(onClick={save(tone,opacity)}){Text("Apply")}},
        dismissButton={TextButton(onClick=close){Text("Cancel")}})
}
