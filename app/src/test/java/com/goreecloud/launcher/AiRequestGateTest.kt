package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class AiRequestGateTest {
    @Test fun normalCompletionAndSingleFlight(){
        val g=AiRequestGate()
        val first=g.begin()!!
        assertNull(g.begin())
        assertTrue(g.complete(first))
        assertFalse(g.complete(first))
        val second=g.begin()!!
        assertNotEquals(first,second)
        assertFalse(g.complete(first))
        assertNull(g.begin())
        assertTrue(g.complete(second))
    }
    @Test fun editingAwayAndBackCannotReviveOldAnswer(){
        val g=AiRequestGate()
        val ticket=g.begin()!!
        g.invalidate();g.invalidate()
        assertNull(g.begin())
        assertFalse(g.complete(ticket))
        assertTrue(g.complete(g.begin()!!))
    }
    @Test fun credentialReplacementOrExplicitDiscardSuppressesResult(){
        val g=AiRequestGate()
        val ticket=g.begin()!!
        g.invalidate()
        assertFalse(g.complete(ticket))
        assertFalse(g.complete(ticket))
        assertTrue(g.complete(g.begin()!!))
    }
}
