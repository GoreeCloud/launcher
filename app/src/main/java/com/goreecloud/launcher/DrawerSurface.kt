package com.goreecloud.launcher

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** What lies behind the app drawer. The launcher covers and softens its own wallpaper; nothing on screen is captured. */
internal object DrawerSurface {
    const val KEY="drawer_surface"
    const val DEFAULT="frosted"
    const val BLUR=26
    val styles=linkedMapOf("frosted" to "Frosted glass","blur" to "Blurred","tinted" to "Tinted","glass" to "Dark glass","transparent" to "Transparent","solid" to "Solid")
    fun style(raw:String?)=raw?.takeIf{it in styles}?:DEFAULT
    fun detail(style:String)=when(style){
        "frosted"->"Default · follows the light or dark theme"
        "blur"->"Your wallpaper, out of focus"
        "tinted"->"A lagoon color over the wallpaper"
        "glass"->"A dark, sharp view of the wallpaper"
        "transparent"->"Only the wallpaper"
        else->"One plain color"
    }
    /** These styles show the wallpaper out of focus. */
    fun softened(style:String)=style in setOf("frosted","blur","tinted")
    /** Only the frosted and plain backgrounds follow the light theme; the others always carry white text. */
    fun light(style:String,lightTheme:Boolean)=lightTheme&&style in setOf("frosted","solid")
    fun cover(style:String,lightTheme:Boolean,plain:Color):List<Color> =when(style){
        "frosted"->if(lightTheme)listOf(Color(0xC4F2F7FA),Color(0xC4DDE8EE)) else listOf(Color(0xCC1E2F3B),Color(0xCC101C25))
        "blur"->listOf(Color.Black.copy(alpha=.52f),Color.Black.copy(alpha=.56f))
        "tinted"->listOf(Color(0xCC1C4C59),Color(0xD6123039))
        "glass"->listOf(Color(0xB80C141C),Color(0xC70A1118))
        // Text and icons carry a shadow here; the light shade only calms a busy picture.
        "transparent"->listOf(Color.Black.copy(alpha=.22f),Color.Black.copy(alpha=.30f))
        else->listOf(plain,plain)
    }
    fun scheme(context:Context,base:ColorScheme,style:String,lightTheme:Boolean):ColorScheme=if(style=="solid")base
        else glassScheme(if(light(style,lightTheme)==lightTheme)base else launcherColorScheme(context,light(style,lightTheme)))
}

@Composable internal fun DrawerSurfacePicker(selected:String,lightTheme:Boolean,plain:Color,close:()->Unit,select:(String)->Unit){
    val picture=remember{Brush.linearGradient(listOf(Color(0xFFE9A06A),Color(0xFF8F5A93),Color(0xFF1E6E86)))}
    GlassDialog(onDismissRequest=close,title={Text("Drawer background")},text={
        LazyColumn(Modifier.heightIn(max=440.dp).selectableGroup().semantics{contentDescription="Drawer background choices"},verticalArrangement=Arrangement.spacedBy(2.dp)){
            items(DrawerSurface.styles.size,key={DrawerSurface.styles.keys.elementAt(it)}){i->
                val (id,label)=DrawerSurface.styles.entries.elementAt(i);val active=id==selected
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).selectable(selected=active,role=Role.RadioButton,onClick={select(id)})
                    .semantics{contentDescription="Drawer background: "+label}.padding(horizontal=4.dp,vertical=7.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
                    val dots=if(DrawerSurface.light(id,lightTheme))Color(0xFF14222C) else Color.White
                    Column(Modifier.size(width=52.dp,height=56.dp).clip(RoundedCornerShape(14.dp)).background(picture).background(Brush.verticalGradient(DrawerSurface.cover(id,lightTheme,plain)))
                        .border(1.dp,Color.White.copy(alpha=.35f),RoundedCornerShape(14.dp)).padding(8.dp),verticalArrangement=Arrangement.SpaceEvenly){
                        repeat(3){Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){repeat(3){Box(Modifier.size(7.dp).clip(RoundedCornerShape(2.dp)).background(dots.copy(alpha=.9f)))}}}
                    }
                    Column(Modifier.weight(1f)){
                        Text(label,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Medium)
                        Text(DrawerSurface.detail(id),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    RadioButton(selected=active,onClick=null)
                }
            }
        }
    },confirmButton={TextButton(onClick=close){Text("Close")}})
}
