package com.goreecloud.launcher

/** Upward-only, short single-pointer gestures. Once captured, never become a hold drag. */
internal class IconSwipeGate(private val slop:Float,private val threshold:Float,private val holdMillis:Long){
    private val gate=GestureGate(slop,threshold,downOnly=true)
    private var claimed=false
    private var cancelled=false
    fun move(dx:Float,dy:Float,elapsed:Long,multiple:Boolean=false):Boolean{
        if(cancelled)return false
        if(multiple||(!claimed&&elapsed>=holdMillis)){cancel();return false}
        if(gate.update(dx,-dy,multiple))claimed=true
        return claimed
    }
    fun release()=claimed&&!cancelled&&gate.release()==1
    fun cancel(){cancelled=true;gate.cancel()}
}
