package com.goreecloud.launcher

import android.app.ApplicationExitInfo
import org.junit.Assert.*
import org.junit.Test

class StartGuardTest {
    private fun start(state:StartGuard.State,pid:Int,end:StartGuard.End,build:Int=84)=StartGuard.begin(state,pid,build){assertEquals(state.open,it);end}
    private val first=StartGuard.begin(StartGuard.State(),100,84){fail("There was no start before");StartGuard.End.FAILED}

    @Test fun threeFailedStartsInARowAreNoticed(){
        assertFalse(StartGuard.rescue(first))
        val one=start(first,101,StartGuard.End.FAILED);assertFalse(StartGuard.rescue(one))
        val two=start(one,102,StartGuard.End.FAILED);assertFalse(StartGuard.rescue(two))
        val three=start(two,103,StartGuard.End.FAILED);assertTrue(StartGuard.rescue(three))
        assertEquals("The count stops at the limit",StartGuard.LIMIT,start(three,104,StartGuard.End.FAILED).failures)
    }
    @Test fun aStartThatWorkedClearsTheCount(){
        val two=start(start(first,101,StartGuard.End.FAILED),102,StartGuard.End.FAILED);val good=StartGuard.steady(two)
        assertEquals(StartGuard.State(0,0,84),good)
        // A crash after that is not a failed start.
        val next=StartGuard.begin(good,103,84){fail("A start that worked is not asked about");StartGuard.End.FAILED}
        assertEquals(0,next.failures)
    }
    @Test fun lowMemoryOrAForceStopIsNotAFailure(){
        var state=start(first,101,StartGuard.End.FAILED)
        for(pid in 102..110)state=start(state,pid,StartGuard.End.STOPPED)
        assertEquals("It neither counts nor clears",1,state.failures)
    }
    @Test fun withoutAReasonAnUnfinishedStartCounts(){
        var state=first;for(pid in 101..103)state=start(state,pid,StartGuard.End.UNKNOWN)
        assertTrue(StartGuard.rescue(state))
    }
    @Test fun aNewBuildGetsAFreshChance(){
        var state=first;for(pid in 101..103)state=start(state,pid,StartGuard.End.FAILED)
        assertEquals(StartGuard.State(0,104,85),StartGuard.begin(state,104,85){fail("The old build does not matter");StartGuard.End.FAILED})
    }
    @Test fun damagedCountsStayInBounds(){
        assertEquals(1,start(StartGuard.State(-5,9,84),10,StartGuard.End.FAILED).failures)
        assertEquals(StartGuard.LIMIT,start(StartGuard.State(Int.MAX_VALUE,9,84),10,StartGuard.End.FAILED).failures)
    }
    @Test fun onlyCrashesAndHangsAreFailures(){
        for(reason in listOf(ApplicationExitInfo.REASON_CRASH,ApplicationExitInfo.REASON_CRASH_NATIVE,ApplicationExitInfo.REASON_ANR,ApplicationExitInfo.REASON_INITIALIZATION_FAILURE))
            assertEquals(StartGuard.End.FAILED,StartGuard.end(reason))
        for(reason in listOf(ApplicationExitInfo.REASON_LOW_MEMORY,ApplicationExitInfo.REASON_USER_REQUESTED,ApplicationExitInfo.REASON_USER_STOPPED,ApplicationExitInfo.REASON_EXIT_SELF,
            ApplicationExitInfo.REASON_SIGNALED,ApplicationExitInfo.REASON_PERMISSION_CHANGE,ApplicationExitInfo.REASON_DEPENDENCY_DIED,ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE,ApplicationExitInfo.REASON_OTHER))
            assertEquals(StartGuard.End.STOPPED,StartGuard.end(reason))
        for(reason in listOf(null,ApplicationExitInfo.REASON_UNKNOWN))assertEquals(StartGuard.End.UNKNOWN,StartGuard.end(reason))
    }
    @Test fun oneMoreFailedTryLeadsBackToRescueMode(){
        var state=first;for(pid in 101..103)state=start(state,pid,StartGuard.End.FAILED)
        val tried=StartGuard.again(state,103);assertFalse(StartGuard.rescue(tried))
        assertTrue(StartGuard.rescue(start(tried,104,StartGuard.End.FAILED)))
        assertFalse("Closing it for memory is no failure",StartGuard.rescue(start(tried,104,StartGuard.End.STOPPED)))
        assertEquals(0,StartGuard.steady(tried).failures)
    }
}
