package com.goreecloud.launcher

/** Before a long hold, ordinary swipes are left to the drawer and home pager. */
internal class DragTouchGate(private val holdMs:Long,private val slop:Float) {
    enum class Result { WAIT, CANCEL, CAPTURE }
    fun move(elapsed:Long,dx:Float,dy:Float,multiTouch:Boolean):Result {
        if(multiTouch||!dx.isFinite()||!dy.isFinite())return Result.CANCEL
        if(dx*dx+dy*dy<=slop*slop)return Result.WAIT
        return if(elapsed>=holdMs)Result.CAPTURE else Result.CANCEL
    }
}
