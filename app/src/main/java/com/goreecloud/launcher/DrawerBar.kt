package com.goreecloud.launcher

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Colors of the search bar and its panels, over a dark or a light app drawer. */
internal data class BarTone(val sheet:List<Color>,val panel:List<Color>,val edge:List<Color>,val ink:Color,val soft:Color,val round:Color,val pressed:Color,val accent:Color,val chosen:Color,val onChosen:Color){
    companion object{
        val DARK=BarTone(listOf(Color(0xA84A424E),Color(0xC224202A)),listOf(Color(0xF0453D49),Color(0xF5262229)),listOf(Color(0x61FFFFFF),Color(0x24FFFFFF)),Color.White,Color(0xD9FFFFFF),Color(0x1FFFFFFF),Color(0x40FFFFFF),Color(0xFFFFC27A),Color.White,Color(0xFF1D1A22))
        val LIGHT=BarTone(listOf(Color(0xE6FFFFFF),Color(0xD9F3F5F9)),listOf(Color(0xFAFFFFFF),Color(0xF7F1F3F8)),listOf(Color(0xFFFFFFFF),Color(0x33475266)),Color(0xFF171B2C),Color(0xFF4A5166),Color(0x14283250),Color(0x2E283250),Color(0xFFB4431F),Color(0xFF171B2C),Color.White)
        fun of(dark:Boolean)=if(dark)DARK else LIGHT
    }
}
@Composable internal fun barTone()=BarTone.of(MaterialTheme.colorScheme.surface.luminance()<.5f)
private val evening=listOf(Color(0xFFFFB35C),Color(0xFFFF7F9E),Color(0xFF8F82FF))

/** The search bar at the top of all apps. It is always there; sort and filter are inside it. */
@Composable internal fun DrawerBar(query:String,change:(String)->Unit,focus:FocusRequester,sortOpen:Boolean,filterOpen:Boolean,filtered:Boolean,glyph:@Composable (String,Color,Dp)->Unit,
    sort:()->Unit,filter:()->Unit,go:()->Unit,typing:(Boolean)->Unit,modifier:Modifier=Modifier){
    val tone=barTone();val shape=CircleShape
    var focused by remember{mutableStateOf(false)}
    val lit by animateFloatAsState(if(focused)1f else 0f,tween(220),label="Search bar edge")
    Row(modifier.fillMaxWidth().shadow(10.dp,shape,clip=false,ambientColor=Color.Black.copy(alpha=.35f),spotColor=Color.Black.copy(alpha=.35f)).clip(shape).background(Brush.verticalGradient(tone.sheet))
        .border(1.dp,Brush.verticalGradient(tone.edge),shape).then(if(lit>0f)Modifier.background(Brush.horizontalGradient(evening.map{it.copy(alpha=.16f*lit)})).border(1.5.dp,Brush.horizontalGradient(evening.map{it.copy(alpha=lit)}),shape) else Modifier)
        .heightIn(min=60.dp).padding(start=20.dp,end=6.dp),verticalAlignment=Alignment.CenterVertically){
        glyph("search",if(focused)tone.accent else tone.ink,22.dp);Spacer(Modifier.width(13.dp))
        BasicTextField(query,change,Modifier.weight(1f).focusRequester(focus).onFocusChanged{if(focused!=it.isFocused){focused=it.isFocused;typing(it.isFocused)}}.semantics{contentDescription="Drawer search query"},
            singleLine=true,textStyle=MaterialTheme.typography.bodyLarge.copy(color=tone.ink,fontSize=17.sp,fontWeight=FontWeight.Medium),cursorBrush=SolidColor(tone.accent),
            keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),keyboardActions=KeyboardActions(onSearch={go()}),
            decorationBox={field->Box(Modifier.heightIn(min=48.dp),contentAlignment=Alignment.CenterStart){
                if(query.isEmpty())Text("Search apps",color=tone.soft,style=MaterialTheme.typography.bodyLarge.copy(fontSize=17.sp),maxLines=1,overflow=TextOverflow.Ellipsis)
                field()
            }})
        @Composable fun Round(label:String,kind:String,on:Boolean,dot:Boolean=false,action:()->Unit)=Box(Modifier.size(48.dp).clip(CircleShape).clickable(role=Role.Button,onClick=action).semantics{contentDescription=label;if(dot)stateDescription="A filter is on"},contentAlignment=Alignment.Center){
            Box(Modifier.size(43.dp).background(if(on)tone.pressed else tone.round,CircleShape),contentAlignment=Alignment.Center){glyph(kind,tone.ink,21.dp)}
            if(dot)Box(Modifier.align(Alignment.TopEnd).padding(top=7.dp,end=7.dp).size(10.dp).background(tone.accent,CircleShape).border(1.5.dp,tone.sheet.last().copy(alpha=1f),CircleShape))
        }
        if(query.isNotEmpty())Round("Clear search","close",false){change("")}
        Round("Sort","updown",sortOpen,action=sort);Round("Filter","filter",filterOpen,filtered,filter)
    }
}
@Composable private fun Panel(name:String,modifier:Modifier,shape:Shape,content:@Composable ColumnScope.()->Unit){
    val tone=barTone()
    Column(modifier.shadow(18.dp,shape,clip=false).clip(shape).background(Brush.verticalGradient(tone.panel)).border(1.dp,Brush.verticalGradient(tone.edge),shape).clickable(indication=null,interactionSource=remember{androidx.compose.foundation.interaction.MutableInteractionSource()}){}
        .semantics{paneTitle=name},content=content)
}
@Composable internal fun DrawerSortPanel(selected:String,choose:(String)->Unit,glyph:@Composable (String,Color,Dp)->Unit,modifier:Modifier=Modifier){
    val tone=barTone()
    Panel("Sort",modifier.width(226.dp),RoundedCornerShape(26.dp)){
        Column(Modifier.padding(vertical=8.dp).selectableGroup()){
            DrawerOrganization.sortLabels.forEach{(id,label)->val on=id==selected
                Row(Modifier.fillMaxWidth().heightIn(min=48.dp).selectable(on,role=Role.RadioButton){choose(id)}.padding(horizontal=20.dp),verticalAlignment=Alignment.CenterVertically){
                    Text(label,Modifier.weight(1f),color=tone.ink,style=MaterialTheme.typography.bodyLarge,fontWeight=if(on)FontWeight.SemiBold else FontWeight.Normal);if(on)glyph("check",tone.accent,21.dp)
                }
            }
        }
    }
}
internal data class DrawerChoice(val label:String,val chosen:Boolean,val kind:String?=null,val choose:()->Unit)
/** Everything that narrows the list. A group without a choice is left out. */
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun DrawerFilterPanel(groups:List<Pair<String,List<DrawerChoice>>>,settings:()->Unit,glyph:@Composable (String,Color,Dp)->Unit,modifier:Modifier=Modifier){
    val tone=barTone()
    Panel("Filter",modifier.fillMaxWidth(),RoundedCornerShape(30.dp)){
        Column(Modifier.verticalScroll(rememberScrollState()).padding(start=20.dp,end=20.dp,top=18.dp,bottom=8.dp)){
            groups.filter{it.second.size>1}.forEach{(title,choices)->
                Text(title,color=tone.soft,style=MaterialTheme.typography.labelLarge)
                FlowRow(Modifier.padding(top=4.dp,bottom=10.dp).selectableGroup(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    choices.forEach{c->
                        Box(Modifier.heightIn(min=48.dp).clip(CircleShape).selectable(c.chosen,role=Role.RadioButton,onClick=c.choose),contentAlignment=Alignment.Center){
                            Row(Modifier.heightIn(min=40.dp).background(if(c.chosen)tone.chosen else tone.round,CircleShape).padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
                                val ink=if(c.chosen)tone.onChosen else tone.ink
                                if(c.kind!=null)glyph(c.kind,ink,17.dp);Text(c.label,color=ink,style=MaterialTheme.typography.labelLarge,maxLines=1)
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color=tone.ink.copy(alpha=.14f))
            Row(Modifier.fillMaxWidth().heightIn(min=52.dp).clickable(role=Role.Button,onClick=settings),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                glyph("settings",tone.ink,20.dp);Text("Launcher Settings",Modifier.weight(1f),color=tone.ink,style=MaterialTheme.typography.bodyLarge);glyph("forward",tone.soft,18.dp)
            }
        }
    }
}
