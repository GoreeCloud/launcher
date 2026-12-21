package com.goreecloud.launcher

/** Once Activity captures, it owns the remainder even after cancellation.
 * A canceled stream can never complete a move or leak an UP to a provider.
 */
internal class WidgetDragGesture(holdMs:Long,slop:Float){
    private val gate=DragTouchGate(holdMs,slop)
    var captured=false
        private set
    private var canceled=false
    val mayRelease:Boolean get()=captured&&!canceled
    fun cancel(){canceled=true}
    fun move(elapsed:Long,dx:Float,dy:Float,multiTouch:Boolean){
        if(multiTouch||!dx.isFinite()||!dy.isFinite()){cancel();return}
        if(captured||canceled)return
        when(gate.move(elapsed,dx,dy,false)){
            DragTouchGate.Result.CAPTURE->captured=true
            DragTouchGate.Result.CANCEL->cancel()
            DragTouchGate.Result.WAIT->Unit
        }
    }
}
