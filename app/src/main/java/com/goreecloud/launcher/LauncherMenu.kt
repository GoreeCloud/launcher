package com.goreecloud.launcher

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

internal typealias MenuGlyph=@Composable (String,Color,Dp)->Unit
internal data class MenuItem(val label:String,val kind:String=LauncherPresentation.menuGlyph(label),val enabled:Boolean=true,val run:()->Unit)

/** One action: an icon over a short word. Screen readers get the full action. */
@Composable
internal fun MenuTile(item:MenuItem,modifier:Modifier,glyph:MenuGlyph){
    val scheme=MaterialTheme.colorScheme
    val destructive=item.label==AppRemoval.LABEL||item.label.startsWith("Remove ")&&!item.label.contains("favorites")
    val fade=if(item.enabled)1f else .38f
    Column(modifier.heightIn(min=52.dp).clip(RoundedCornerShape(14.dp)).clickable(enabled=item.enabled,role=Role.Button,onClick=item.run).padding(horizontal=1.dp,vertical=6.dp),
        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)){
        glyph(item.kind,(if(destructive)scheme.error else scheme.primary).copy(alpha=fade),21.dp)
        Text(LauncherPresentation.shortLabel(item.label),Modifier.clearAndSetSemantics{text=AnnotatedString(item.label)},
            color=(if(destructive)scheme.error else scheme.onSurface).copy(alpha=fade),style=MaterialTheme.typography.labelSmall,
            maxLines=2,overflow=TextOverflow.Ellipsis,textAlign=TextAlign.Center)
    }
}

/** Actions fill the panel width instead of leaving most of each row empty. */
@Composable
internal fun MenuTiles(items:List<MenuItem>,columns:Int,glyph:MenuGlyph){
    Column(Modifier.fillMaxWidth()){
        items.chunked(columns).forEach{line->
            Row(Modifier.fillMaxWidth()){
                line.forEach{MenuTile(it,Modifier.weight(1f),glyph)}
                repeat(columns-line.size){Spacer(Modifier.weight(1f))}
            }
        }
    }
}

/** A two-column cell for app shortcuts, contacts and similar named results. */
@Composable
internal fun CompactRow(label:String,detail:String?,modifier:Modifier,icon:ImageBitmap?,kind:String,glyph:MenuGlyph,onClick:()->Unit){
    val scheme=MaterialTheme.colorScheme
    Row(modifier.heightIn(min=48.dp).clip(RoundedCornerShape(14.dp)).clickable(role=Role.Button,onClick=onClick).padding(horizontal=8.dp,vertical=4.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
        if(icon!=null)Image(icon,null,Modifier.size(22.dp)) else glyph(kind,scheme.primary,20.dp)
        Column(Modifier.weight(1f)){
            Text(label,style=MaterialTheme.typography.labelLarge,color=scheme.onSurface,maxLines=if(detail==null)2 else 1,overflow=TextOverflow.Ellipsis)
            if(!detail.isNullOrBlank())Text(detail,style=MaterialTheme.typography.labelSmall,color=scheme.onSurfaceVariant,maxLines=1,overflow=TextOverflow.Ellipsis)
        }
    }
}
/** Two columns, or one when large text would be cut off. */
@Composable
internal fun <T> CompactRows(items:List<T>,row:@Composable (T,Modifier)->Unit){
    val columns=if(items.size<2||LocalDensity.current.fontScale>1.3f)1 else 2
    Column(Modifier.fillMaxWidth()){
        items.chunked(columns).forEach{line->
            Row(Modifier.fillMaxWidth()){
                line.forEach{row(it,Modifier.weight(1f))}
                repeat(columns-line.size){Spacer(Modifier.weight(1f))}
            }
        }
    }
}

/** Compact frosted panel with its title and close control on one line. */
@Composable
internal fun GlassPanel(title:String,detail:String?,closeLabel:String,close:()->Unit,glyph:MenuGlyph,width:Dp=264.dp,content:@Composable ColumnScope.()->Unit){
    Dialog(onDismissRequest=close,properties=DialogProperties(usePlatformDefaultWidth=false)){
        GlassTheme{
            GlassWindow()
            val scheme=MaterialTheme.colorScheme;val shape=RoundedCornerShape(24.dp)
            Surface(Modifier.padding(16.dp).width(width).glass(shape).semantics{paneTitle=title},shape=shape,color=Color.Transparent,contentColor=scheme.onSurface){
                Column(Modifier.padding(start=8.dp,end=8.dp,top=4.dp,bottom=8.dp)){
                    Row(Modifier.fillMaxWidth().padding(start=8.dp),verticalAlignment=Alignment.CenterVertically){
                        Column(Modifier.weight(1f)){
                            Text(title,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold,maxLines=2,overflow=TextOverflow.Ellipsis)
                            if(detail!=null)Text(detail,style=MaterialTheme.typography.labelSmall,color=scheme.onSurfaceVariant,maxLines=2,overflow=TextOverflow.Ellipsis)
                        }
                        IconButton(onClick=close,modifier=Modifier.size(48.dp)){Box(Modifier.semantics{contentDescription=closeLabel;text=AnnotatedString(closeLabel)}){glyph("close",scheme.onSurfaceVariant,20.dp)}}
                    }
                    content()
                }
            }
        }
    }
}

/** A list of choices or actions. The current choice has a check; actions have icons. */
@Composable
internal fun GlassListPanel(title:String,close:()->Unit,options:List<Pair<String,()->Unit>>,glyph:MenuGlyph){
    val choices=options.any{it.first.endsWith("(selected)")}
    GlassPanel(title,null,"Close",close,glyph){
        val scheme=MaterialTheme.colorScheme
        if(options.isEmpty())Text("No items available",Modifier.padding(horizontal=8.dp,vertical=12.dp),style=MaterialTheme.typography.bodyMedium)
        else LazyColumn(Modifier.fillMaxWidth().heightIn(max=440.dp)){
            items(options.size){i->
                val (name,action)=options[i]
                val chosen=name.endsWith("(selected)")
                val kind=LauncherPresentation.menuGlyph(name).takeIf{it!="info"&&!choices}
                val ink=if(name.startsWith("Remove"))scheme.error else scheme.onSurface
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if(chosen)scheme.primaryContainer else Color.Transparent)
                    .clickable(role=Role.Button,onClick=action).heightIn(min=48.dp).padding(horizontal=8.dp,vertical=4.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    if(kind!=null)glyph(kind,if(name.startsWith("Remove"))scheme.error else scheme.primary,20.dp)
                    Text(name.removeSuffix(" (selected)"),Modifier.weight(1f).clearAndSetSemantics{text=AnnotatedString(name)},style=MaterialTheme.typography.bodyMedium,color=ink)
                    if(chosen)glyph("check",scheme.onPrimaryContainer,20.dp)
                }
            }
        }
    }
}
