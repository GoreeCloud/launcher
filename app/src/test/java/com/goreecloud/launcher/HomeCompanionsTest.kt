package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class HomeCompanionsTest {
    private val gc="com.goreecloud.contacts/com.goreecloud.contacts.Main"
    private val docs="com.google.android.apps.docs.editors.docs/com.google.android.apps.docs.Main"
    private val other="org.example.notes/org.example.notes.Main"
    private val lookalike="com.goreecloudish.notes/com.goreecloudish.notes.Main"
    private val game="org.example.game/org.example.game.Main"
    private val entries=listOf(HomeCompanions.Entry(gc,"Productivity"),HomeCompanions.Entry(docs,"Uncategorized"),
        HomeCompanions.Entry(other,"Productivity"),HomeCompanions.Entry(lookalike,"Games"),
        HomeCompanions.Entry(game,"Games"),HomeCompanions.Entry("profile:12:$gc","Productivity"))
    @Test fun defaultItemsAndIndependentDismissal(){
        assertEquals(listOf(HomeCompanions.GC),HomeCompanions.folders(emptyMap<String,Any>()))
        assertFalse(HomeCompanions.enabled(emptyMap<String,Any>(),HomeCompanions.PRODUCTIVITY))
        assertTrue(HomeCompanions.enabled(emptyMap<String,Any>(),HomeCompanions.GLANCE))
        val state=mapOf(HomeCompanions.GC to false,HomeCompanions.GLANCE to false,HomeCompanions.PRODUCTIVITY to true)
        assertEquals(listOf(HomeCompanions.PRODUCTIVITY),HomeCompanions.folders(state))
        assertFalse(HomeCompanions.enabled(state,HomeCompanions.GLANCE))
        assertFalse(HomeCompanions.enabled(state,"unknown"))
    }
    @Test fun bothHomesStartWithTheFolder(){
        val two=WorkSpace.view(mapOf(WorkSpace.SERIAL to 10L))
        assertEquals(setOf(HomeCompanions.GC,WorkSpace.FOLDER),HomeCompanions.folders(two).toSet());assertTrue(HomeCompanions.enabled(two,HomeCompanions.GLANCE))
        assertEquals(listOf(HomeCompanions.GC),HomeCompanions.folders(two,WorkSpace.PERSONAL_PAGE));assertEquals(listOf(WorkSpace.FOLDER),HomeCompanions.folders(two,WorkSpace.PAGE))
        // Who hid it keeps it hidden.
        assertEquals(listOf(WorkSpace.FOLDER),HomeCompanions.folders(two+(HomeCompanions.GC to false)))
        assertEquals(listOf(HomeCompanions.GC),HomeCompanions.folders(emptyMap<String,Any>()))
    }
    @Test fun aFolderWithoutAppsTakesNoPlaceAndComesBackToIt(){
        val two=WorkSpace.view(mapOf(WorkSpace.SERIAL to 10L,HomeCompanions.cellKey(HomeCompanions.GC) to HomeGrid.Span(3,1,1,1).encode()))
        fun after(prefs:Map<String,Any?>,vararg known:Pair<String,Boolean>)=prefs+(HomeCompanions.EMPTY to HomeCompanions.remember(prefs,known.toMap()))
        val none=after(two,HomeCompanions.GC to true,WorkSpace.FOLDER to true)
        assertTrue(HomeCompanions.folders(none,0).isEmpty());assertTrue(HomeCompanions.folders(none,1).isEmpty())
        assertTrue(HomePages.blocks(none,0).none{it.key in HomeCompanions.folderKeys})
        assertTrue("The switch in settings stays on",HomeCompanions.enabled(none,HomeCompanions.GC))
        val one=after(none,HomeCompanions.GC to false,WorkSpace.FOLDER to true)
        assertEquals(listOf(HomeCompanions.GC),HomeCompanions.folders(one,0));assertTrue(HomeCompanions.folders(one,1).isEmpty())
        assertEquals(HomeGrid.Span(3,1,1,1),HomePages.blocks(one,0).single{it.key==HomeCompanions.GC}.saved)
        // Work is paused: nothing is known about it, so nothing changes there.
        assertTrue(HomeCompanions.folders(after(one,HomeCompanions.GC to false),1).isEmpty())
        assertEquals(listOf(WorkSpace.FOLDER),HomeCompanions.folders(after(two,HomeCompanions.GC to true),1))
        assertEquals("",HomeCompanions.remember(mapOf(HomeCompanions.EMPTY to "home_default_productivity\nnoise"),emptyMap()))
        assertFalse(LayoutBackup.ownedKey(HomeCompanions.EMPTY))
    }
    @Test fun nativePrecedenceAndExactNamespace(){
        assertEquals(listOf(gc),HomeCompanions.members(entries,emptySet(),HomeCompanions.GC))
        assertEquals(listOf(docs,other),HomeCompanions.members(entries,emptySet(),HomeCompanions.PRODUCTIVITY))
        assertFalse(HomeCompanions.native("com.goreecloudish.notes"))
    }
    @Test fun membershipReflectsCatalogAndHiddenApps(){
        assertEquals(emptyList<String>(),HomeCompanions.members(entries,setOf(gc),HomeCompanions.GC))
        assertEquals(listOf(other),HomeCompanions.members(entries.filterNot{it.key==docs},emptySet(),HomeCompanions.PRODUCTIVITY))
        val added=HomeCompanions.Entry("com.goreecloud.new/com.goreecloud.new.Main","Uncategorized")
        assertEquals(listOf(gc,added.key),HomeCompanions.members(entries+added+added,emptySet(),HomeCompanions.GC))
        assertEquals(emptyList<String>(),HomeCompanions.members(entries,emptySet(),HomeCompanions.GLANCE))
    }
    @Test fun removedDefaultsSurvivePortableBackup(){
        val state=mapOf("page_count" to 1,"home" to gc,"dock" to docs,"hidden" to "",
            HomeCompanions.GC to false,HomeCompanions.PRODUCTIVITY to true,HomeCompanions.GLANCE to false)
        val restored=LayoutBackup.decode(LayoutBackup.encode(state))
        for(key in HomeCompanions.portable){assertEquals(state[key],restored[key]);assertTrue(LayoutBackup.ownedKey(key))}
        assertFalse(LayoutBackup.ownedKey(WorkSpace.FOLDER));assertEquals(gc,restored["home"]);assertEquals(docs,restored["dock"])
    }
    @Test fun explicitFolderPagesAreIndependentAndInvalidValuesFallBack(){
        val state=mapOf("page_count" to 3,HomePageSettings.PRIMARY_KEY to 1,HomeCompanions.PRODUCTIVITY to true)
        assertEquals(listOf(HomeCompanions.GC,HomeCompanions.PRODUCTIVITY),HomeCompanions.folders(state,1))
        val moved=state+(HomeCompanions.pageKey(HomeCompanions.GC) to 2)
        assertEquals(listOf(HomeCompanions.PRODUCTIVITY),HomeCompanions.folders(moved,1))
        assertEquals(listOf(HomeCompanions.GC),HomeCompanions.folders(moved,2))
        assertEquals(1,HomeCompanions.page(moved+(HomeCompanions.pageKey(HomeCompanions.GC) to 99),HomeCompanions.GC))
        assertEquals(1,HomeCompanions.page(moved,HomeCompanions.GLANCE))
        assertEquals(2,HomeCompanions.page(moved+(HomeCompanions.pageKey(HomeCompanions.GLANCE) to 2),HomeCompanions.GLANCE))
        assertTrue(HomeCompanions.folders(moved+(HomeCompanions.GC to false),2).isEmpty())
    }
    @Test fun explicitPlacementSurvivesPortableBackupAndRejectsOutOfRange(){
        val key=HomeCompanions.pageKey(HomeCompanions.GC)
        val base=mapOf("page_count" to 2,"home" to gc,"home_page_1" to "","dock" to docs,"hidden" to "")
        assertFalse(LayoutBackup.decode(LayoutBackup.encode(base)).containsKey(key))
        assertEquals(1,LayoutBackup.decode(LayoutBackup.encode(base+(key to 1)))[key])
        assertTrue(LayoutBackup.ownedKey(key))
        for(invalid in listOf(-1,2,8))try{LayoutBackup.encode(base+(key to invalid));fail("Invalid placement")}catch(_:IllegalArgumentException){}
    }
}
