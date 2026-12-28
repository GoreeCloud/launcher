package com.goreecloud.launcher

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.os.Bundle
import android.os.SystemClock
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.accessibility.AccessibilityNodeInfo
import kotlin.math.abs

/** Observe the host's touch stream before RemoteViews children consume it.
 * Ordinary taps and drags still reach the provider. A completed hold cancels
 * the child's gesture; stationary release opens controls. Activity owns captured movement.
 */
internal class LauncherWidgetHost(context:Context,hostId:Int):AppWidgetHost(context,hostId){
    override fun onCreateView(context:Context,appWidgetId:Int,appWidget:AppWidgetProviderInfo):AppWidgetHostView =
        LauncherWidgetView(context).also{views[appWidgetId]=java.lang.ref.WeakReference(it)}
    private val views=mutableMapOf<Int,java.lang.ref.WeakReference<LauncherWidgetView>>()
    /** What a widget shows right now, for the moment in which it closes. Nothing when it cannot be drawn. */
    fun picture(id:Int):android.graphics.Bitmap?=views.remove(id)?.get()?.takeIf{it.isAttachedToWindow&&it.width in 1..4096&&it.height in 1..4096}?.let{view->
        runCatching{android.graphics.Bitmap.createBitmap(view.width,view.height,android.graphics.Bitmap.Config.ARGB_8888).also{view.draw(android.graphics.Canvas(it))}}.getOrNull()
    }
}

internal class LauncherWidgetView(context:Context):AppWidgetHostView(context){
    var options:(()->Unit)?=null
    private var rawX=0f
    private var rawY=0f
    private var moved=false
    private var canceled=false
    private val slop=ViewConfiguration.get(context).scaledTouchSlop
    private var downTime=0L
    private var x=0f
    private var y=0f
    private var tracking=false
    private var handled=false
    private val hold=Runnable{
        if(tracking&&isAttachedToWindow&&options!=null){
            tracking=false
            handled=true
            val cancel=MotionEvent.obtain(downTime,SystemClock.uptimeMillis(),MotionEvent.ACTION_CANCEL,x,y,0)
            try{super.dispatchTouchEvent(cancel)}finally{cancel.recycle()}
            performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
            parent?.requestDisallowInterceptTouchEvent(true)
        }
    }
    private fun stopHold(){tracking=false;removeCallbacks(hold)}
    override fun dispatchTouchEvent(event:MotionEvent):Boolean{
        when(event.actionMasked){
            MotionEvent.ACTION_DOWN->{
                stopHold();handled=false;moved=false;canceled=false;downTime=event.downTime;x=event.x;y=event.y
                rawX=event.rawX;rawY=event.rawY
                tracking=options!=null
                if(tracking)postDelayed(hold,ViewConfiguration.getLongPressTimeout().toLong())
                super.dispatchTouchEvent(event)
                return true
            }
            MotionEvent.ACTION_MOVE->{
                if(handled){
                    if(event.pointerCount!=1)canceled=true
                    if(abs(event.rawX-rawX)>slop||abs(event.rawY-rawY)>slop)moved=true
                }else if(event.pointerCount!=1||abs(event.x-x)>slop||abs(event.y-y)>slop)stopHold()
            }
            MotionEvent.ACTION_POINTER_DOWN,MotionEvent.ACTION_POINTER_UP->{stopHold();canceled=true}
            MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL->stopHold()
        }
        if(handled){
            if(event.actionMasked==MotionEvent.ACTION_UP||event.actionMasked==MotionEvent.ACTION_CANCEL){
                val release=event.actionMasked==MotionEvent.ACTION_UP&&!canceled&&isAttachedToWindow
                handled=false
                parent?.requestDisallowInterceptTouchEvent(false)
                if(release){
                    val dx=event.rawX-rawX;val dy=event.rawY-rawY
                    if(!moved&&abs(dx)<=slop&&abs(dy)<=slop)options?.invoke()
                }
            }
            return true
        }
        return super.dispatchTouchEvent(event)
    }
    override fun onDetachedFromWindow(){stopHold();handled=false;canceled=true;parent?.requestDisallowInterceptTouchEvent(false);super.onDetachedFromWindow()}
    override fun onInitializeAccessibilityNodeInfo(info:AccessibilityNodeInfo){
        super.onInitializeAccessibilityNodeInfo(info)
        if(options!=null)info.addAction(AccessibilityNodeInfo.AccessibilityAction(R.id.widget_options,"Widget options"))
    }
    override fun performAccessibilityAction(action:Int,arguments:Bundle?):Boolean{
        if(action==R.id.widget_options&&options!=null){options?.invoke();return true}
        return super.performAccessibilityAction(action,arguments)
    }
}
