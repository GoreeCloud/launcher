package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test

class TipGuideTest {
    private val home=TipGuide.Place("drawer","search",icons=true,locked=false,twoHomes=false,onWork=false)
    @Test fun seriesFollowsTheChosenGestures(){
        assertEquals(listOf(Tip.APPS,Tip.SEARCH,Tip.ICON,Tip.EDIT),TipGuide.series("drawer","search"))
        assertEquals(listOf(Tip.ICON,Tip.EDIT),TipGuide.series("none","drawer"))
    }
    @Test fun storedListSurvivesAndIgnoresTheUnknown(){
        val all=TipGuide.encode(Tip.entries);assertEquals(Tip.entries.toList(),TipGuide.decode(all))
        assertEquals(listOf(Tip.APPS),TipGuide.decode("apps,later,,apps"));assertEquals(emptyList<Tip>(),TipGuide.decode(null))
        assertEquals("search,icon",TipGuide.without("apps,search,icon",Tip.APPS));assertEquals("icon,work",TipGuide.with("icon,work",Tip.WORK));assertEquals("work",TipGuide.with(null,Tip.WORK))
    }
    @Test fun oneAfterAnotherAndOnlyWhatTheScreenCanShow(){
        var left=TipGuide.encode(TipGuide.series("drawer","search"));val seen=mutableListOf<Tip>()
        while(true){val next=TipGuide.next(left,true,home)?:break;seen+=next;left=TipGuide.without(left,next)}
        assertEquals(listOf(Tip.APPS,Tip.SEARCH,Tip.ICON,Tip.EDIT),seen);assertEquals("",left)
        assertNull(TipGuide.next("apps,search",false,home))
        assertEquals(Tip.EDIT,TipGuide.next("icon,edit",true,home.copy(icons=false)));assertNull(TipGuide.next("edit",true,home.copy(locked=true)))
        assertNull(TipGuide.next("work",true,home));assertEquals(Tip.WORK,TipGuide.next("work",true,home.copy(twoHomes=true)))
        assertNull(TipGuide.next("apps,icon,edit,work",true,home.copy(twoHomes=true,onWork=true)))
        assertEquals(Tip.SEARCH,TipGuide.next("apps,search",true,home.copy(up="none")))
    }
    @Test fun dotsCountOnlyTheSeries(){
        assertEquals(2 to 4,TipGuide.step(Tip.ICON,home));assertEquals(0 to 2,TipGuide.step(Tip.ICON,home.copy(up="edit",down="none")))
        assertNull(TipGuide.step(Tip.WORK,home));assertNull(TipGuide.step(Tip.FOLDER,home))
    }
}
