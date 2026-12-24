package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class WorkMeetingTest {
    private val minute=60_000L;private val hour=60*minute;private val now=1_000*hour
    private fun meeting(id:Long,begin:Long,end:Long,title:String="M$id")=WorkMeeting.Meeting(id,title,begin,end)
    @Test fun theNextStartWinsAndARunningMeetingIsTheFallback(){
        val running=meeting(1,now-10*minute,now+20*minute);val soon=meeting(2,now+15*minute,now+45*minute);val later=meeting(3,now+5*hour,now+6*hour)
        assertEquals(soon,WorkMeeting.next(listOf(later,running,soon),now));assertEquals(running,WorkMeeting.next(listOf(running),now))
        assertNull(WorkMeeting.next(listOf(meeting(4,now-hour,now),meeting(5,now+25*hour,now+26*hour),meeting(6,now+hour,now+hour)),now));assertNull(WorkMeeting.next(emptyList(),now))
    }
    @Test fun theLineSaysWhenInPlainWords(){
        val time={at:Long->"T${(at-now)/hour}"}
        assertEquals("In 15 min · Standup",WorkMeeting.line(meeting(1,now+15*minute,now+hour,"Standup"),now,time))
        assertEquals("In 1 min · Standup",WorkMeeting.line(meeting(1,now+1,now+hour,"Standup"),now,time))
        assertEquals("T3 · Standup",WorkMeeting.line(meeting(1,now+3*hour,now+4*hour," Standup "),now,time))
        assertEquals("Now, until T1 · Meeting",WorkMeeting.line(meeting(1,now-minute,now+hour,"  "),now,time))
    }
    @Test fun theChoiceIsWorkDataAndOffByDefault(){
        assertEquals(WorkSpace.PREFIX+WorkMeeting.ENABLED,WorkSpace.physical(WorkMeeting.ENABLED,0));assertFalse(LayoutBackup.ownedKey(WorkMeeting.ENABLED))
        val raw=mapOf(WorkSpace.SERIAL to 10L,WorkSpace.PREFIX+WorkMeeting.ENABLED to true)
        assertEquals(true,WorkSpace.view(raw)[WorkMeeting.ENABLED]);assertTrue(WorkSpace.PREFIX+WorkMeeting.ENABLED in WorkSpace.erase(raw,10).remove)
    }
    @Test fun theCardNamesOnlyAReasonItCanProve(){
        val one=meeting(1,now,now+hour);val refused=Result.failure<WorkMeeting.Meeting?>(UnsupportedOperationException())
        assertEquals(one,WorkMeeting.answer(false,Result.success(one)).meeting)
        assertEquals(WorkMeeting.NONE_SHARED,WorkMeeting.answer(true,Result.success(null)).reason);assertTrue(WorkMeeting.NONE_SHARED.contains("shared"))
        assertEquals(WorkMeeting.NEEDS_COPY,WorkMeeting.answer(false,refused).reason)
        assertEquals(WorkMeeting.BLOCKED,WorkMeeting.answer(true,refused).reason)
        assertEquals(WorkMeeting.UNREADABLE,WorkMeeting.answer(true,Result.failure(IllegalStateException())).reason)
    }
}
