package com.goreecloud.launcher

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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Frequent, position-stable action. The visible word stays short; the full action is announced. */
@Composable
internal fun MenuQuickAction(label:String,kind:String,modifier:Modifier,glyph:@Composable (String,Color,Dp)->Unit,onClick:()->Unit){
    val scheme=MaterialTheme.colorScheme
    Column(modifier.clip(RoundedCornerShape(18.dp)).clickable(onClickLabel=label,role=Role.Button,onClick=onClick).padding(vertical=6.dp),
        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(5.dp)){
        Box(Modifier.size(46.dp).clip(CircleShape).background(scheme.primaryContainer),contentAlignment=Alignment.Center){glyph(kind,scheme.onPrimaryContainer,21.dp)}
        Text(LauncherPresentation.quickLabel(label),style=MaterialTheme.typography.labelMedium,color=scheme.onSurface,maxLines=1,
            overflow=TextOverflow.Ellipsis,textAlign=TextAlign.Center)
    }
}

@Composable
internal fun MenuActionRow(label:String,destructive:Boolean=false,leading:@Composable (Color)->Unit,trailing:(@Composable ()->Unit)?=null,onClick:()->Unit){
    val scheme=MaterialTheme.colorScheme
    val ink=if(destructive)scheme.error else scheme.onSurface
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(role=Role.Button,onClick=onClick).heightIn(min=50.dp)
        .padding(horizontal=12.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)){
        Box(Modifier.size(26.dp),contentAlignment=Alignment.Center){leading(if(destructive)scheme.error else scheme.primary)}
        Text(label,style=MaterialTheme.typography.bodyLarge,fontWeight=FontWeight.Medium,color=ink,modifier=Modifier.weight(1f),maxLines=2,overflow=TextOverflow.Ellipsis)
        trailing?.invoke()
    }
}
