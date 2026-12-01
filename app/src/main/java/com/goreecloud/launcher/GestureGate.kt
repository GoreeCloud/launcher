package com.goreecloud.launcher

import kotlin.math.abs

/** One pointer, one axis, one completed release. Cancellations never commit. */
internal class GestureGate(private val slop:Float,private val threshold:Float,
                           private val ratio:Float=1.2f,private val downOnly:Boolean=false){
    private var direction=0
    private var cancelled=false
    private var dy=0f
    fun update(dx:Float,y:Float,multiplePointers:Boolean=false,consumed:Boolean=false):Boolean{
        if(multiplePointers||consumed||!dx.isFinite()||!y.isFinite())cancel()
        if(cancelled)return false
        dy=y
        if(direction==0&&maxOf(abs(dx),abs(y))>slop)
            direction=if(abs(y)>abs(dx)*ratio&&(!downOnly||y>0))1 else -1
        return direction==1
    }
    fun cancel(){cancelled=true}
    fun release():Int=if(cancelled||direction!=1||abs(dy)<=threshold||(downOnly&&dy<0))0 else if(dy>0)1 else -1
}
