package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class RescueTest {
    private fun app(name:String)="org.example.$name/.Main"
    private fun work(name:String)=SearchDiscovery.profileKey(app(name),10)
    private val folder="folder:11111111-1111-1111-1111-111111111111"
    private val all=('a'..'p').map{app(it.toString())}+app("settings")+work("mail")

    @Test fun theDockComesFirstThenHomeAndSettingsIsAlwaysThere(){
        val values=mapOf<String,Any?>("dock" to app("d")+"\n"+app("c"),"home" to listOf(app("b"),folder,app("gone")).joinToString("\n"),"members_$folder" to app("p")+"\n"+app("d"),"home_page_1" to app("o"))
        assertEquals(listOf("d","c","b","p","o","a","e","settings").map(::app),Rescue.firstApps(values,all,app("settings")))
    }
    @Test fun aSmallPhoneShowsWhatItHas(){
        assertEquals(listOf(app("a"),app("settings")),Rescue.firstApps(emptyMap<String,Any?>(),listOf(app("a"),app("settings")),app("settings")))
        assertEquals(listOf(app("a")),Rescue.firstApps(emptyMap<String,Any?>(),listOf(app("a")),app("settings")))
        assertEquals(emptyList<String>(),Rescue.firstApps(emptyMap<String,Any?>(),emptyList(),null))
    }
    @Test fun brokenValuesAndWorkAppsDoNotGetIn(){
        val values=mapOf<String,Any?>("dock" to 7,"home" to true,"home_page_1" to work("mail")+"\nwidget:1\nnot an app","members_$folder" to 3L)
        val shown=Rescue.firstApps(values,all,app("settings"))
        assertEquals(Rescue.FIRST,shown.size);assertTrue(shown.none(WorkSpace::isWork));assertEquals(app("settings"),shown.last())
    }
    @Test fun searchFindsNamesAndPutsBeginningsFirst(){
        val apps=listOf("Gallery","My Calendar","Calendar").map{RescueApp(it,it,null){null}}
        assertEquals(listOf("Calendar","My Calendar"),Rescue.search(apps,"  cal").map{it.label})
        assertEquals(3,Rescue.search(apps," ").size);assertTrue(Rescue.search(apps,"xyz").isEmpty())
    }
    @Test fun widgetsAreNoticed(){
        assertTrue(Rescue.hasWidgets(mapOf<String,Any?>("widget_1" to 41)))
        assertFalse(SavedLayout.owns(Rescue.NO_WIDGETS));assertFalse(LayoutBackup.ownedKey(Rescue.NO_WIDGETS))
    }
}
