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
}
