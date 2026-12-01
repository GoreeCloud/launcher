package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class GestureGateTest{
    @Test fun completedVerticalGesture(){val g=GestureGate(8f,70f);assertFalse(g.update(1f,-4f));assertTrue(g.update(2f,-90f));assertEquals(-1,g.release())}
    @Test fun shortSwipeAndHorizontalLock(){val g=GestureGate(8f,70f);g.update(20f,5f);assertFalse(g.update(20f,100f));assertEquals(0,g.release());val h=GestureGate(8f,70f);h.update(0f,60f);assertEquals(0,h.release())}
    @Test fun cancelledOrMultiPointerNeverCommits(){val g=GestureGate(8f,70f);g.update(0f,-100f);g.cancel();assertEquals(0,g.release());val h=GestureGate(8f,70f);h.update(0f,-100f,true);assertEquals(0,h.release())}
    @Test fun consumedGestureAndNonFiniteNeverCommit(){val g=GestureGate(8f,70f);g.update(0f,-100f,consumed=true);assertEquals(0,g.release());val h=GestureGate(8f,70f);h.update(Float.NaN,100f);assertEquals(0,h.release())}
    @Test fun drawerDismissOnlyDownAndFromTop(){val g=GestureGate(8f,90f,1.25f,true);g.update(0f,-120f);assertFalse(g.update(0f,130f));assertEquals(0,g.release());val h=GestureGate(8f,90f,1.25f,true);h.update(0f,130f);assertEquals(1,h.release());val blocked=GestureGate(8f,90f,1.25f,true);blocked.cancel();assertEquals(0,blocked.release())}
}
