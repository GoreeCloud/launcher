package com.goreecloud.launcher

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** How many cells the end edge and the bottom edge of a widget can move without touching anything else. */
internal data class ResizeRoom(val columns:IntRange,val rows:IntRange,val cellWidth:Float,val cellHeight:Float){
    /** The nearest whole cell to a pull in dp. */
    fun columns(pull:Float)=(pull/cellWidth).roundToInt().coerceIn(columns)
    fun rows(pull:Float)=(pull/cellHeight).roundToInt().coerceIn(rows)
    fun widthPull(pull:Float)=pull.coerceIn(columns.first*cellWidth,columns.last*cellWidth)
    fun heightPull(pull:Float)=pull.coerceIn(rows.first*cellHeight,rows.last*cellHeight)
    companion object {
        fun of(grid:HomeGrid.Page,key:String,cellWidth:Float,cellHeight:Float):ResizeRoom?{
            val now=grid.positions[key]?:return null
            if(cellWidth<=0f||cellHeight<=0f)return null
            fun grows(width:Int,height:Int)=HomeGrid.resize(grid,key,width,height)?.let{it.row==now.row&&it.col==now.col}==true
            val wider=(1..grid.columns).takeWhile{grows(it,0)}.size;val taller=(1..grid.cellRows).takeWhile{grows(0,it)}.size
            return ResizeRoom(1-now.w..wider,1-now.h..taller,cellWidth,cellHeight)
        }
    }
}

/** The frame of a widget with a handle on its end and on its bottom edge. [change] gets whole cells once the finger is lifted. */
@Composable internal fun BoxScope.ResizeFrame(room:ResizeRoom,pull:(Float,Float)->Unit,change:(Int,Int)->Unit){
    val density=LocalDensity.current.density;val view=LocalView.current
    val along=if(LocalLayoutDirection.current==LayoutDirection.Rtl)-1f else 1f
    val current by rememberUpdatedState(room)
    var x by remember{mutableFloatStateOf(0f)};var y by remember{mutableFloatStateOf(0f)}
    fun tick(before:Int,after:Int){if(before!=after)view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)}
    // The widget itself does not react while its size is changed.
    Box(Modifier.matchParentSize().border(2.dp,Color.White.copy(alpha=.85f),RoundedCornerShape(24.dp)).pointerInput(Unit){detectTapGestures{}})
    @Composable fun Handle(name:String,across:Boolean,modifier:Modifier)=Box(modifier.semantics{contentDescription=name},contentAlignment=Alignment.Center){
        Box(Modifier.background(Color.White.copy(alpha=.28f),CircleShape).padding(5.dp).size(if(across)12.dp else 46.dp,if(across)46.dp else 12.dp).background(Color.White,CircleShape))
    }
    Handle("Resize width",true,Modifier.align(Alignment.CenterEnd).offset(x=28.dp).size(56.dp,88.dp).draggable(rememberDraggableState{
        val next=x+it/density*along;tick(current.columns(x),current.columns(next));x=next;pull(current.widthPull(x),0f)
    },Orientation.Horizontal,onDragStopped={val cells=current.columns(x);x=0f;change(cells,0)}))
    Handle("Resize height",false,Modifier.align(Alignment.BottomCenter).offset(y=28.dp).size(88.dp,56.dp).draggable(rememberDraggableState{
        val next=y+it/density;tick(current.rows(y),current.rows(next));y=next;pull(0f,current.heightPull(y))
    },Orientation.Vertical,onDragStopped={val cells=current.rows(y);y=0f;change(0,cells)}))
}
