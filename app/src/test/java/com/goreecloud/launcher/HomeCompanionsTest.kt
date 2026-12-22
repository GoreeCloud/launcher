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
        for(key in HomeCompanions.titles.keys){assertEquals(state[key],restored[key]);assertTrue(LayoutBackup.ownedKey(key))}
        assertEquals(gc,restored["home"]);assertEquals(docs,restored["dock"])
    }
    @Test fun explicitFolderPagesAreIndependentAndInvalidValuesFallBack(){
        val state=mapOf("page_count" to 3,HomePageSettings.PRIMARY_KEY to 1,HomeCompanions.PRODUCTIVITY to true)
        assertEquals(listOf(HomeCompanions.GC,HomeCompanions.PRODUCTIVITY),HomeCompanions.folders(state,1))
        val moved=state+(HomeCompanions.pageKey(HomeCompanions.GC) to 2)
        assertEquals(listOf(HomeCompanions.PRODUCTIVITY),HomeCompanions.folders(moved,1))
        assertEquals(listOf(HomeCompanions.GC),HomeCompanions.folders(moved,2))
        assertEquals(1,HomeCompanions.page(moved+(HomeCompanions.pageKey(HomeCompanions.GC) to 99),HomeCompanions.GC))
        assertEquals(1,HomeCompanions.page(moved+(HomeCompanions.pageKey(HomeCompanions.GLANCE) to 2),HomeCompanions.GLANCE))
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
    @Test fun shortcutInTopRowDoesNotPushTheLastRowOffThePage(){
        // Reported: one app in the first row left no leading rows to reserve, so the page overflowed.
        val occupied=listOf(true,false,false,false,true,true)
        val extra=HomeCompanions.height(true,true,1f)
        fun plan(folded:Int)=HomeLayout.plan(620,5,(6-folded)*5,48,true,1f,emptyList(),extra)
        assertTrue(plan(0).scroll)
        val folded=HomeLayout.foldedRows(occupied,0){plan(it).scroll}
        assertFalse(plan(folded.size).scroll)
        assertTrue(folded.isNotEmpty()&&folded.none{occupied[it]})
        assertEquals(setOf(0,1),HomeLayout.foldedRows(listOf(false,false,false,true),2){false})
        assertTrue(HomeLayout.foldedRows(List(6){true},0){true}.isEmpty())
        assertTrue(HomeLayout.foldedRows(occupied,0){false}.isEmpty())
    }
    @Test fun companionLayoutPreservesOccupiedGeometryWhenSpaceAllows(){
        val base=HomeLayout.plan(700,5,30,48,true,1f,emptyList())
        val extra=HomeCompanions.height(true,true,1f)
        val rows=HomeLayout.companionRows(4,extra,base.rowHeight,false)
        val plan=HomeLayout.plan(700,5,30-rows*5,48,true,1f,emptyList(),extra)
        assertTrue(rows in 1..4)
        assertEquals(base.rowHeight,plan.rowHeight)
        assertEquals(base.blankHeight+4*base.rowHeight,plan.blankHeight+extra+(4-rows)*plan.rowHeight)
        assertEquals(0,HomeLayout.companionRows(4,extra,base.rowHeight,true))
        assertEquals(0,HomeLayout.companionRows(0,extra,base.rowHeight,false))
        assertTrue(HomeLayout.plan(350,5,30,48,true,2f,emptyList(),HomeCompanions.height(true,true,2f)).scroll)
        assertEquals(0,HomeCompanions.height(false,false,1f))
    }
}
