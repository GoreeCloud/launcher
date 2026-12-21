package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class WidgetDragGestureTest {
    @Test fun holdThenMoveCapturesAndOwnsRelease(){
        val g=WidgetDragGesture(500,12f)
        g.move(200,1f,2f,false);assertFalse(g.captured)
        g.move(800,0f,-30f,false);assertTrue(g.captured);assertTrue(g.mayRelease)
    }
    @Test fun ordinaryEarlySwipeNeverCaptures(){
        val g=WidgetDragGesture(500,12f)
        g.move(100,0f,30f,false);g.move(900,0f,150f,false)
        assertFalse(g.captured);assertFalse(g.mayRelease)
    }
    @Test fun canceledCapturedStreamStillConsumesButCannotMove(){
        val g=WidgetDragGesture(500,12f)
        g.move(600,0f,30f,false);g.cancel();g.move(900,0f,200f,false)
        assertTrue(g.captured);assertFalse(g.mayRelease)
    }
    @Test fun multitouchAndInvalidCoordinatesNeverPlace(){
        val g=WidgetDragGesture(500,12f)
        g.move(600,0f,30f,true);g.move(900,0f,200f,false);assertFalse(g.captured)
        val h=WidgetDragGesture(500,12f)
        h.move(600,0f,30f,false);h.move(900,Float.NaN,200f,false);assertFalse(h.mayRelease)
    }
}
