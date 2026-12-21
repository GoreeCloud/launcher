package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class PageOrderTest{
    @Test fun movePreservesWidgetSlots(){val p=mapOf("home" to "a","home_page_1" to "b","widget_0" to 42,"widget_extra_0" to 43,"widget_height_0" to 160,"widget_bottom_0" to true)
        val out=PageOrder.remap(p,PageOrder.move(2,0,1));assertEquals("b",out["home"]);assertEquals("a",out["home_page_1"]);assertEquals(42,out["widget_1"]);assertEquals(43,out["widget_extra_1"]);assertEquals(160,out["widget_height_1"]);assertEquals(true,out["widget_bottom_1"]);assertFalse(out.containsKey("widget_0"))}
    @Test fun deletesMiddle(){assertEquals(listOf(0,2),PageOrder.delete(3,1));assertEquals(listOf(0),PageOrder.delete(1,0))}
    @Test fun bounds(){assertEquals(listOf(0,1),PageOrder.move(2,0,2))}
    @Test fun namesAndDefaultFollowPageThroughReorderAndDeletion(){
        val p=mapOf("home" to "a","home_page_1" to "b",HomePageSettings.nameKey(1) to "Work",HomePageSettings.DEFAULT_KEY to 1)
        val moved=PageOrder.remap(p,PageOrder.move(2,1,0))
        assertEquals("Work",moved[HomePageSettings.nameKey(0)])
        assertEquals(0,moved[HomePageSettings.DEFAULT_KEY])
        assertEquals("b",moved["home"])
        val deleted=PageOrder.remap(p,PageOrder.delete(2,1))
        assertEquals(0,deleted[HomePageSettings.DEFAULT_KEY])
        assertFalse(deleted.containsKey(HomePageSettings.nameKey(1)))
        assertFalse(PageOrder.remap(mapOf("home" to "a"),listOf(0)).containsKey(HomePageSettings.DEFAULT_KEY))
    }
    @Test fun addMissingNeighborsPreservesEveryPageOwnedField(){
        val source=mapOf("home" to "a","home_page_1" to "b","home_slots_0" to "2","widget_0" to 42,
            "widget_extra_1" to 44,HomePageSettings.nameKey(0) to "My main",HomePageSettings.DEFAULT_KEY to 0,HomePageSettings.PRIMARY_KEY to 0)
        val order=PageOrder.withNeighbors(2,0)!!
        assertEquals(listOf(-1,0,1),order)
        val result=PageOrder.remap(source,order)
        assertEquals("",result["home"]);assertEquals("a",result["home_page_1"]);assertEquals("b",result["home_page_2"])
        assertEquals("2",result["home_slots_1"]);assertEquals(42,result["widget_1"]);assertEquals(44,result["widget_extra_2"])
        assertEquals("My main",result[HomePageSettings.nameKey(1)])
        assertEquals(1,result[HomePageSettings.PRIMARY_KEY]);assertEquals(1,result[HomePageSettings.DEFAULT_KEY])
        assertEquals(listOf(-1,0,-1),PageOrder.withNeighbors(1,0))
        assertEquals(listOf(0,1,-1),PageOrder.withNeighbors(2,1))
        assertNull(PageOrder.withNeighbors(3,1));assertNull(PageOrder.withNeighbors(8,0));assertNull(PageOrder.withNeighbors(2,3))
    }
    @Test fun explicitCompanionPlacementFollowsPageAndDeletionReturnsToMain(){
        val gc=HomeCompanions.pageKey(HomeCompanions.GC)
        val productivity=HomeCompanions.pageKey(HomeCompanions.PRODUCTIVITY)
        val p=mapOf("page_count" to 3,HomePageSettings.PRIMARY_KEY to 1,gc to 2)
        val moved=PageOrder.remap(p,PageOrder.move(3,2,0))
        assertEquals(0,moved[gc]);assertFalse(moved.containsKey(productivity))
        assertEquals(1,PageOrder.remap(p,PageOrder.delete(3,2))[gc])
        val added=PageOrder.remap(p,listOf(-1,0,1,2))
        assertEquals(3,added[gc]);assertEquals(2,added[HomePageSettings.PRIMARY_KEY])
    }
    @Test fun primaryAndDefaultAreIndependentAndRemap(){
        val p=mapOf(HomePageSettings.PRIMARY_KEY to 1,HomePageSettings.DEFAULT_KEY to 2)
        val moved=PageOrder.remap(p,PageOrder.move(3,1,0))
        assertEquals(0,moved[HomePageSettings.PRIMARY_KEY]);assertEquals(2,moved[HomePageSettings.DEFAULT_KEY])
        assertEquals("Main home",HomePageSettings.title(1,null,1));assertEquals("Home 1",HomePageSettings.title(0,null,1))
    }
}
