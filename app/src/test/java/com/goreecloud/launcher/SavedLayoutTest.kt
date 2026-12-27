package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class SavedLayoutTest {
    private val mail="org.example.mail/org.example.mail.Main";private val notes="org.example.notes/org.example.notes.Main";private val gone="org.example.gone/org.example.gone.Main"
    private val workMail="profile:10:$mail";private val folder="folder:12345678-1234-1234-1234-123456789abc"
    private val setup=mapOf<String,Any>("page_count" to 2,"home" to "$mail\n$folder","home_slots_0" to "20,21","home_page_1" to "","dock" to notes,"name_$folder" to "Family","members_$folder" to "$notes\n$gone",
        "columns" to 5,"swipe_up" to "drawer","wallpaper" to "Golden Hour","widget_0" to 7,"widget_height_0" to 120,"widget_extra_0" to 8,"widget_extra_cell_0" to "0,0,2,2",
        WorkSpace.SERIAL to 10L,"work_space_home" to workMail,"work_space_home_slots_0" to "3","work_space_dock" to workMail,"work_space_wallpaper" to "Clay Steps")
    private val private=mapOf<String,Any>("hidden" to notes,"favorites" to mail,"local_launch_history" to "x","search_launch_history" to "y","search_web_enabled" to true,"glance_weather_latitude" to "41.8",
        "pending_widget" to 3,"home_onboarding_done" to true,"tips_waiting" to "apps","encrypted_config" to "secret",WorkSpace.ASKED to true,"notification_badges_enabled" to true)
    private fun copy(values:Map<String,Any>,why:SavedLayout.Why=SavedLayout.Why.SETUP,time:Long=1L)=SavedLayout.Copy(time,why,81,SavedLayout.values(values))
    private fun after(raw:Map<String,Any>,change:WorkSpace.Change)=raw-change.remove+change.put
    private val nothingGone={_:String->false};private val alive={_:Int->true}

    @Test fun nothingPrivateIsEverWritten(){
        val text=SavedLayout.encode(copy(setup+private)).decodeToString()
        for(key in private.keys){assertFalse(key,SavedLayout.owns(key));assertFalse(key,text.contains(key))}
        assertFalse(text.contains("secret"));assertFalse(text.contains("41.8"))
    }
    @Test fun aCopyReadsBackExactlyAndRejectsAnythingElse(){
        val copy=copy(setup);assertEquals(copy,SavedLayout.decode(SavedLayout.encode(copy)));assertEquals(setup,copy.values)
        val text=SavedLayout.encode(copy).decodeToString()
        for(bad in listOf("","noise",text.replace("version-1","version-9"),text+"\ns\\:hidden=x\n",text+"\nz\\:columns=5\n",text+"\ni\\:rows=many\n"))
            try{SavedLayout.decode(bad.toByteArray());fail(bad.takeLast(30))}catch(_:Exception){}
    }
    @Test fun aResetBringsBackSetupAndLeavesTheRestAlone(){
        val now=private+mapOf("page_count" to 3,"home" to notes,"home_page_1" to mail,"home_page_2" to "","dock" to mail,"columns" to 4,"rows" to 7,"wallpaper" to "First Snow","icon_shape" to "circle",
            WorkSpace.SERIAL to 10L,"work_space_home" to "","work_space_wallpaper" to "Strategy","work_space_home_mode" to "recent")
        val result=after(now,SavedLayout.restore(now,copy(setup),nothingGone,alive))
        assertEquals(setup+private,result)
    }
    @Test fun appsAndWidgetsThatNoLongerExistDoNotComeBack(){
        val now=mapOf<String,Any>(WorkSpace.SERIAL to 10L);val lost={app:String->app==gone||app==mail}
        val change=SavedLayout.restore(now,copy(setup),lost){it!=8};val result=after(now,change)
        assertEquals(folder,result["home"]);assertEquals("21",result["home_slots_0"]);assertEquals(notes,result["members_$folder"])
        assertEquals(7,result["widget_0"]);assertFalse("widget_extra_0" in result);assertEquals(1,SavedLayout.difference(now,copy(setup),change).lostWidgets)
        val empty=after(now,SavedLayout.restore(now,copy(setup),{it!=mail&&it!=workMail},alive));assertEquals("An empty folder does not come back",mail,empty["home"]);assertEquals("20",empty["home_slots_0"])
    }
    @Test fun workChangesOnlyWithTheSameWorkProfile(){
        val other=mapOf<String,Any>("home" to notes,WorkSpace.SERIAL to 11L,"work_space_home" to "profile:11:$notes","work_space_wallpaper" to "Growth")
        val kept=after(other,SavedLayout.restore(other,copy(setup),nothingGone,alive))
        assertEquals("profile:11:$notes",kept["work_space_home"]);assertEquals("Growth",kept["work_space_wallpaper"]);assertEquals(11L,kept[WorkSpace.SERIAL]);assertEquals("$mail\n$folder",kept["home"])
        val without=after(emptyMap(),SavedLayout.restore(emptyMap<String,Any>(),copy(setup),nothingGone,alive))
        assertTrue(without.keys.none{it.startsWith("work_")})
        // A copy from before Work was set up does not remove the Work home.
        val old=copy(setup.filterKeys{!it.startsWith("work_")});val now=setup+("columns" to 4)
        assertEquals(setup,after(now,SavedLayout.restore(now,old,nothingGone,alive)))
    }
    @Test fun nothingOfWorkStaysAfterTheProfileIsGone(){
        val clean=SavedLayout.withoutWork(copy(setup+mapOf("home" to "$mail\n$workMail","home_slots_0" to "20,22")))
        assertEquals(mail,clean.values["home"]);assertEquals("20",clean.values["home_slots_0"]);assertEquals("Golden Hour",clean.values["wallpaper"])
        val text=SavedLayout.encode(clean).decodeToString();assertFalse(text,"profile" in text||"work_" in text)
    }
    @Test fun undoReturnsExactlyToBefore(){
        val now=setup+private+mapOf("home" to notes,"home_slots_0" to "4","columns" to 6,"dock" to "","wallpaper" to "Lagoon")
        val before=copy(now,SavedLayout.Why.RESET);val reset=after(now,SavedLayout.restore(now,copy(setup),nothingGone,alive))
        assertNotEquals(now,reset);assertEquals(now,after(reset,SavedLayout.restore(reset,before,nothingGone,alive)))
    }
    @Test fun thePersonIsToldWhatChanges(){
        val now=(setup-setOf("members_$folder","name_$folder"))+mapOf("home" to "$notes\n$mail","home_slots_0" to "20,30","wallpaper" to "First Snow")
        val target=copy(setup);val told=SavedLayout.difference(now,target,SavedLayout.restore(now,target,nothingGone,alive))
        assertEquals(1,told.apps);assertEquals(listOf("Family"),told.folders);assertEquals(listOf("Golden Hour"),told.wallpapers);assertEquals(0,told.lostWidgets);assertTrue(told.other)
        val same=SavedLayout.difference(setup,target,SavedLayout.restore(setup,target,nothingGone,alive));assertEquals(SavedLayout.Difference(0,emptyList(),emptyList(),0,false),same)
    }
    @Test fun theStartingPointAlwaysStaysAndOldCopiesLeave(){
        val start=copy(setup,SavedLayout.Why.SETUP,1);val copies=listOf(start)+(2L..15L).map{copy(setup,SavedLayout.Why.EARLIER,it)}
        assertEquals((2L..5L).toSet(),SavedLayout.surplus(copies).map{it.time}.toSet());assertEquals(start,SavedLayout.start(copies))
        val chosen=copy(setup,SavedLayout.Why.CHOSEN,20);assertEquals(chosen,SavedLayout.start(copies+chosen));assertNull(SavedLayout.start(copies-start))
    }
}
