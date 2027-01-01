package com.goreecloud.launcher

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.*
import org.junit.Test

class WorkBriefTest {
    @Test fun glanceSplitsTimeAndReadsPercentages(){
        assertEquals("9:41" to "AM",GlanceExtras.clock("9:41\u202fAM"));assertEquals("21:41" to "",GlanceExtras.clock("21:41"));assertEquals("9:41" to "오전",GlanceExtras.clock("오전 9:41"))
        val facts=listOf(GlanceExtras.Fact("drop","Rain 40%"),GlanceExtras.Fact("sun","Sunset 5:12 PM"),GlanceExtras.Fact("battery","82% charging"),GlanceExtras.Fact("alarm","6:30 AM"))
        assertEquals(listOf(GlanceExtras.Gauge("battery",82),GlanceExtras.Gauge("drop",40)),GlanceExtras.gauges(facts));assertEquals("low",GlanceExtras.gauges(listOf(GlanceExtras.Fact("battery","9%"))).single().kind)
        assertEquals("alarm",GlanceExtras.next(facts)?.kind);assertNull(GlanceExtras.next(facts.filter{it.kind=="battery"}))
    }
    @Test fun theClockKeepsOneSizeAndAlwaysFits(){
        // 11:42 AM lost its M because only short morning times had been looked at.
        assertEquals("00:00",GlanceExtras.widest("9:59"));assertEquals("00:00",GlanceExtras.widest("10:00"));assertEquals("00:00",GlanceExtras.widest("23:41"))
        assertEquals(1f,GlanceExtras.fit(300f,280f));assertEquals(.8f,GlanceExtras.fit(240f,300f),.001f);assertEquals(1f,GlanceExtras.fit(100f,0f));assertEquals(.3f,GlanceExtras.fit(0f,300f))
    }
    @Test fun theRowHasNoEmptyPlacesWhileFewAppsWait(){
        val row=WorkBrief.row(listOf(WorkBrief.Waiting("b",3)),listOf("a","b","c","d","e"))
        assertEquals(listOf("b","a","c","d"),row.map{it.key});assertEquals(listOf(3,0,0,0),row.map{it.count})
    }
    private fun work(name:String,serial:Long=10,activity:String=".Main")=SearchDiscovery.profileKey("org.example.$name/$activity",serial)
    private fun count(name:String,serial:Long=10)=BadgeCounts.key("org.example.$name",serial)

    @Test fun onlyWorkAppsAreCountedOnceWithTheMostWaitingFirst(){
        val keys=listOf(work("mail"),work("mail",activity=".Compose"),work("chat"),work("docs"),"org.example.mail/.Main",work("other",11))
        val counts=mapOf(count("mail") to 2,count("chat") to 7,count("mail",0) to 40,count("other",11) to 3,count("docs") to 0)
        val waiting=WorkBrief.waiting(counts,10,keys)
        assertEquals(listOf(WorkBrief.Waiting(work("chat"),7),WorkBrief.Waiting(work("mail"),2)),waiting)
        assertEquals("9 notifications in 2 apps",WorkBrief.headline(true,waiting))
        assertEquals("1 notification in 1 app",WorkBrief.headline(true,listOf(WorkBrief.Waiting(work("chat"),1))))
    }
    @Test fun nothingIsInventedWithoutAccessOrNotifications(){
        assertEquals("Nothing is waiting",WorkBrief.headline(true,emptyList()))
        assertEquals("Notification counts are off",WorkBrief.headline(false,emptyList()))
        assertTrue(WorkBrief.waiting(emptyMap(),10,listOf(work("mail"))).isEmpty())
    }
    @Test fun recentAppsComeFirstAndTheRestFillsUp(){
        val records=mapOf(work("a") to UsageRank.Record(1,5),work("b") to UsageRank.Record(1,9),work("gone") to UsageRank.Record(9,99))
        val keys=listOf(work("a"),work("b"),work("c"),work("d"),work("e"))
        assertEquals(listOf(work("b"),work("a")),WorkBrief.recent(records,keys))
        assertEquals(listOf(work("b"),work("a"),work("c"),work("d")),WorkBrief.fill(WorkBrief.recent(records,keys),keys))
    }
    @Test fun theWidgetsBelongToWorkAndIsErasedWithIt(){
        val serial=mapOf(WorkSpace.SERIAL to 10L)
        assertFalse(HomeCompanions.enabled(serial,WorkSpace.BRIEF))
        val view=WorkSpace.view(serial+mapOf(WorkSpace.PREFIX+HomeSurface.BRIEF_KEY to "blur",WorkSpace.PREFIX+WorkSpace.BRIEF to false))
        assertEquals("blur",HomeSurface.of(view,WorkSpace.BRIEF));assertFalse(HomeCompanions.enabled(view,WorkSpace.BRIEF))
        assertTrue(HomeCompanions.enabled(WorkSpace.view(serial),WorkSpace.BRIEF));assertEquals(WorkSpace.PAGE,HomeCompanions.page(view,WorkSpace.BRIEF))
        for(key in WorkSpace.widgets+WorkSpace.widgets.map(HomeCompanions::cellKey)+HomeSurface.BRIEF_KEY)assertEquals(WorkSpace.PREFIX+key,WorkSpace.physical(key,0))
        assertFalse(WorkSpace.BRIEF in HomeCompanions.portable);assertFalse(LayoutBackup.ownedKey(HomeSurface.BRIEF_KEY));assertTrue(LayoutBackup.ownedKey(HomeSurface.GLANCE_KEY))
    }
    @Test fun cardTextIsReadableOverAnyWallpaper(){
        fun contrast(a:Color,b:Color):Float{val x=a.luminance();val y=b.luminance();return (maxOf(x,y)+.05f)/(minOf(x,y)+.05f)}
        for(style in HomeSurface.glance.keys+HomeSurface.brief.keys-"transparent")for(behind in listOf(Color.White,Color.Black,Color.Yellow,Color.Blue,Color.Gray))for(cover in HomeSurface.cover(style)){
            val ratio=contrast(HomeSurface.ink(style),cover.compositeOver(behind));assertTrue("$style on $behind: $ratio",ratio>=4.5f)
        }
        assertNotNull(HomeSurface.shadow("transparent"))
        assertEquals("weather",HomeSurface.of(emptyMap<String,Any>(),HomeCompanions.GLANCE));assertEquals("warm",HomeSurface.of(mapOf(HomeSurface.BRIEF_KEY to "weather"),WorkSpace.BRIEF))
        for(widget in WorkSpace.widgets)assertEquals("tinted",HomeSurface.of(mapOf(HomeSurface.BRIEF_KEY to "tinted"),widget))
    }
    @Test fun glanceMentionsOnlyWhatMattersSoon(){
        assertTrue(GlanceExtras.lowBattery(12,false));assertFalse(GlanceExtras.lowBattery(12,true));assertFalse(GlanceExtras.lowBattery(60,false));assertFalse(GlanceExtras.lowBattery(-1,false))
        assertTrue(GlanceExtras.soon(1_000,0));assertFalse(GlanceExtras.soon(null,0));assertFalse(GlanceExtras.soon(5,10));assertFalse(GlanceExtras.soon(90_000_000,0))
    }
}
