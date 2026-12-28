package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class WorkDayTest {
    private val hour=3_600_000L;private val minute=60_000L
    /** Day 100 at midnight; the test clock has no time zone. */
    private val day=100*24*hour
    private val words=object:WorkDay.Words{
        override fun clock(at:Long):String{val h=(at/hour%24).toInt();return "${(h+11)%12+1}:${"%02d".format(at/minute%60)} ${if(h<12)"AM" else "PM"}"}
        override fun weekday(at:Long)=listOf("Friday","Saturday","Sunday","Monday")[((at-day)/(24*hour)).toInt()]
        override fun days(from:Long,to:Long)=(to/(24*hour)-from/(24*hour)).toInt()
    }
    private fun meeting(from:Double,to:Double,title:String="Design review",place:String="",id:Long=1)=WorkMeeting.Meeting(id,title,day+(from*hour).toLong(),day+(to*hour).toLong(),place)
    private fun at(h:Double)=day+(h*hour).toLong()
    private fun say(m:WorkMeeting.Meeting?,now:Double,reason:String="")=WorkDay.say("Friday, January 8",WorkMeeting.Answer(m,reason),at(now),words)

    @Test fun theNextMeetingCountsDown(){
        val soon=say(meeting(10.0,11.0,place=" Room 4 "),9.65)
        assertEquals("Design review",soon.title);assertEquals("10:00 – 11:00 AM · Room 4",soon.detail);assertEquals("10:00 AM",soon.short);assertEquals("21" to "min",soon.ring!!.value to soon.ring!!.unit)
        assertEquals(1f-21/60f,soon.ring!!.share,.001f)
        assertEquals("11:30 AM – 12:30 PM",say(meeting(11.5,12.5),9.0).detail)
        val far=say(meeting(15.0,16.0),9.0).ring!!;assertEquals("6" to "h",far.value to far.unit);assertEquals(0f,far.share,0f)
    }
    @Test fun aRunningMeetingSaysWhatIsLeft(){
        val now=say(meeting(10.0,11.0,"  "),10.75)
        assertEquals("Meeting",now.title);assertEquals("Now, until 11:00 AM",now.detail);assertEquals("15" to "min left",now.ring!!.value to now.ring!!.unit);assertEquals(.75f,now.ring!!.share,.001f)
    }
    @Test fun aLaterDayIsNamedWithoutACountdown(){
        val tomorrow=say(meeting(33.0,34.0,"Team start"),17.0);assertTrue(tomorrow.free);assertNull(tomorrow.ring)
        assertEquals("Free until tomorrow",tomorrow.title);assertEquals("Next: Saturday, 9:00 AM, Team start",tomorrow.detail);assertEquals("Saturday, 9:00 AM",tomorrow.short)
        assertEquals("Free until Monday",say(meeting(81.0,82.0),17.0).title)
    }
    @Test fun withoutAMeetingOnlyTheDateAndAProvenReasonAreShown(){
        val none=say(null,9.0,WorkMeeting.NONE_SHARED);assertEquals("Friday, January 8",none.title);assertEquals(WorkMeeting.NONE_SHARED,none.detail);assertFalse(none.free)
        assertEquals("",WorkDay.say("Friday, January 8",null,at(9.0),words).detail)
    }
    @Test fun theLineShowsTheDayAndGrowsWhenItMust(){
        val hour={t:Long->(t-day).toFloat()/this.hour}
        val past=meeting(8.0,9.0,id=1);val next=meeting(10.0,11.0,id=2);val later=meeting(13.0,14.5,id=3)
        val line=WorkDay.line(listOf(later,past,next),next,at(9.5),hour)
        assertEquals(listOf(8,10,12,14,16,18),line.hours);assertEquals(listOf(WorkDay.Kind.PAST,WorkDay.Kind.NEXT,WorkDay.Kind.LATER),line.pieces.map{it.kind})
        assertEquals(.15f,line.now!!,.001f);assertEquals(.2f,line.pieces[1].from,.001f);assertEquals(.3f,line.pieces[1].to,.001f)
        assertNull(WorkDay.line(emptyList(),null,at(20.0),hour).now)
        val early=WorkDay.line(listOf(meeting(6.5,7.0),meeting(20.0,21.5)),null,at(9.0),hour);assertEquals(6,early.hours.first());assertTrue(early.hours.last()>=22)
        assertTrue(early.pieces.all{it.from>=0f&&it.to<=1f&&it.to>it.from})
    }
    @Test fun hoursFollowTheClockOfThePhone(){assertEquals(listOf("8","12","6"),listOf(8,12,18).map{WorkDay.hourLabel(it,false)});assertEquals("18",WorkDay.hourLabel(18,true))}

    private val home=WorkSpace.view(mapOf(WorkSpace.SERIAL to 10L,"columns" to 5,"rows" to 6))
    @Test fun aNewWorkHomeHasThreeWidgetsWithoutGaps(){
        val at=HomePages.grid(home,WorkSpace.PAGE).positions
        assertEquals(HomeGrid.Span(0,0,5,2),at[WorkSpace.BRIEF]);assertEquals(HomeGrid.Span(2,0,3,1),at[WorkSpace.WAITING]);assertEquals(HomeGrid.Span(2,3,2,1),at[WorkSpace.SWITCH])
        val four=HomePages.grid(home+("columns" to 4),WorkSpace.PAGE).positions
        assertEquals(HomeGrid.Span(2,0,2,1),four[WorkSpace.WAITING]);assertEquals(HomeGrid.Span(2,2,2,1),four[WorkSpace.SWITCH])
    }
    @Test fun anExistingWorkHomeKeepsItsPlaces(){
        val card=home+(HomeCompanions.cellKey(WorkSpace.BRIEF) to HomeGrid.Span(0,0,5,2).encode())
        assertEquals(emptyList<String>(),HomePages.withoutRoom(card))
        assertEquals(listOf(WorkSpace.WAITING,WorkSpace.SWITCH),HomePages.withoutRoom(card+(WorkSpace.BRIEF to false)))
        // Every place is taken, so nothing may be pushed down.
        val apps=(1..20).map{"work.$it/.Main"}
        val full=card+mapOf(Workspace.pageKey(WorkSpace.PAGE) to apps.joinToString("\n"),WorkspaceSlots.key(WorkSpace.PAGE) to (10..29).joinToString(","),WorkSpace.FOLDER to false)
        assertEquals(listOf(WorkSpace.WAITING,WorkSpace.SWITCH),HomePages.withoutRoom(full))
        // One free line of two places takes the switch only.
        val nearly=full+mapOf(Workspace.pageKey(WorkSpace.PAGE) to apps.take(18).joinToString("\n"),WorkspaceSlots.key(WorkSpace.PAGE) to (12..29).joinToString(","))
        assertEquals(listOf(WorkSpace.WAITING),HomePages.withoutRoom(nearly))
        assertEquals(emptyList<String>(),HomePages.withoutRoom(home-WorkSpace.ACTIVE))
    }
}
