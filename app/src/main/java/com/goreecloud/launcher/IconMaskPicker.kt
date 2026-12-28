package com.goreecloud.launcher

import android.graphics.RectF
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Icon masking: a switch, and the shape that every icon takes. */
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun IconMaskPicker(shape:String,close:()->Unit,select:(String)->Unit){
    val on=IconMask.on(shape)
    var last by remember{mutableStateOf(if(on)shape else IconMask.FIRST)}
    GlassDialog(onDismissRequest=close,title={Text("Icon masking")},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(14.dp)){
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).toggleable(on,role=Role.Switch){select(if(it)last else IconMask.OFF)}
                .semantics{contentDescription="One shape for all icons"}.padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
                Column(Modifier.weight(1f)){
                    Text("One shape for all icons",style=MaterialTheme.typography.titleMedium)
                    Text("A small icon gets a plate in its own color, so nothing is cut off.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(on,null)
            }
            Text("Shape",style=MaterialTheme.typography.titleSmall)
            FlowRow(Modifier.fillMaxWidth().selectableGroup(),horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                IconMask.names.forEach{(id,name)->
                    val chosen=on&&id==shape;val ring=MaterialTheme.colorScheme.primary
                    Column(Modifier.clip(RoundedCornerShape(20.dp)).selectable(chosen,role=Role.RadioButton){last=id;select(id)}
                        .semantics{contentDescription="Shape: $name"}.then(if(chosen)Modifier.border(2.dp,ring,RoundedCornerShape(20.dp)) else Modifier).padding(horizontal=8.dp,vertical=9.dp).width(60.dp),
                        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(6.dp)){
                        Spacer(Modifier.size(46.dp).drawBehind{
                            drawPath(IconMask.path(id,RectF(0f,0f,size.width,size.height)).asComposePath(),Brush.verticalGradient(listOf(Color(0xFFFFB06A),Color(0xFFD9467F))),alpha=if(on)1f else .45f)
                        })
                        Text(name,style=MaterialTheme.typography.labelMedium,fontWeight=if(chosen)FontWeight.SemiBold else FontWeight.Normal,maxLines=1)
                    }
                }
            }
            Text("The same on Home, in the dock, app drawer, folders, search and the Favorites widget, for Personal and Work.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
    },confirmButton={TextButton(onClick=close){Text("Done")}})
}
