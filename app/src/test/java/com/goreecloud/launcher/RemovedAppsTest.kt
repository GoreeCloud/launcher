package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test

class RemovedAppsTest {
    private val a="org.example.a/org.example.a.Main"
    private val a2="org.example.a/org.example.a.Other"
    private val b="org.example.ab/org.example.ab.Main"
    private val c="org.example.c/org.example.c.Main"
    private val work=SearchDiscovery.profileKey(a,12)
    @Test fun confirmedPersonalRemovalPreservesOtherProfilesAndSparsePositions(){
        val history=UsageRank.encode(mapOf(a to UsageRank.Record(8,100),work to UsageRank.Record(7,90),b to UsageRank.Record(1,20)))
        val prefs=mapOf("home" to listOf(a,b,a2,work).joinToString("\n"),"home_slots_0" to "19,7,25,12",
            "home_page_1" to "$a\n$c","home_slots_1" to "2,8","dock" to "$b\n$a",
            "favorites" to "$a2\n$b","members_folder:one" to "$a\n$b",
            "local_launch_history" to history,SearchDiscovery.HISTORY_KEY to history,"home_mode" to "frequent",
            "hidden" to a,"app_label:$a" to "Saved preference")
        val x=RemovedApps.changes(prefs,"org.example.a",null)
        assertEquals("$b\n$work",x["home"]);assertEquals("7,12",x["home_slots_0"])
        assertEquals(c,x["home_page_1"]);assertEquals("8",x["home_slots_1"])
        assertEquals(b,x["dock"]);assertEquals(b,x["favorites"]);assertEquals(b,x["members_folder:one"])
        assertEquals(setOf(work,b),UsageRank.decode(x.getValue("local_launch_history")).keys)
        assertEquals(setOf(work,b),UsageRank.decode(x.getValue(SearchDiscovery.HISTORY_KEY)).keys)
        assertFalse(x.containsKey("home_mode"));assertFalse(x.containsKey("hidden"));assertFalse(x.containsKey("app_label:$a"))
        assertTrue(RemovedApps.changes(prefs+x,"org.example.a",null).isEmpty())
    }
    @Test fun relatedRemovalOnlyRemovesExactSerial(){
        val other=SearchDiscovery.profileKey(a,13)
        val p=mapOf("home" to "$a\n$work\n$other","home_slots_0" to "1,2,3")
        val x=RemovedApps.changes(p,"org.example.a",12)
        assertEquals("$a\n$other",x["home"]);assertEquals("1,3",x["home_slots_0"])
        assertFalse(RemovedApps.matches("profile:bad:$a","org.example.a",null))
    }
    @Test fun catalogMissDoesNotDeleteSavedPinOrExposeUnavailablePersonalTile(){
        val cells=listOf(null,a,b,work,"folder:one")
        assertEquals(cells,RemovedApps.visibleCells(cells,false,setOf(b)))
        assertEquals(listOf(null,null,b,work,"folder:one"),RemovedApps.visibleCells(cells,true,setOf(b)))
    }
    @Test fun rankedSelectionPromotesNextAvailableApp(){
        val records=mapOf(a to UsageRank.Record(9,90),b to UsageRank.Record(5,50),c to UsageRank.Record(1,10))
        for(mode in listOf("frequent","recent")){
            assertEquals(listOf(a,b),UsageRank.rank(listOf(a,b,c),records,mode).take(2))
            assertEquals(listOf(b,c),UsageRank.rank(listOf(b,c),records,mode).take(2))
        }
        val entries=listOf(SearchDiscovery.Entry(b,b,SearchDiscovery.STANDARD,50),SearchDiscovery.Entry(c,c,SearchDiscovery.STANDARD,10))
        for(tab in SearchDiscovery.tabs)assertEquals(listOf(b,c),SearchDiscovery.suggestions(entries,records,tab))
    }
    @Test fun replacementAndArchiveAreNotUninstalls(){
        assertTrue(RemovedApps.confirmed(false,false))
        assertFalse(RemovedApps.confirmed(true,false))
        assertFalse(RemovedApps.confirmed(false,true))
        assertFalse(RemovedApps.confirmed(true,true))
    }
    @Test fun implicitManualPositionsAreRetained(){
        val x=RemovedApps.changes(mapOf("home" to "$a\n$b","rows" to 6,"columns" to 5),"org.example.a",null)
        assertEquals(b,x["home"]);assertEquals("26",x["home_slots_0"])
    }
}
