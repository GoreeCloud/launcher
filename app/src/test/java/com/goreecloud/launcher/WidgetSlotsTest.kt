package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class WidgetSlotsTest {
    @Test fun targetRejectsReplacementAndInvalidSlot(){
        assertTrue(WidgetTarget(0,1,44).matches(44))
        assertFalse(WidgetTarget(0,1,44).matches(45))
        assertFalse(WidgetTarget(0,1,44).matches(-1))
        assertFalse(WidgetTarget(0,WidgetSlots.CAPACITY,44).matches(44))
        assertFalse(WidgetTarget(-1,0,44).matches(44))
    }
    @Test fun existingIdsStayValid(){assertEquals("widget_2",WidgetSlots.idKey(2,0));assertEquals("widget_height_2",WidgetSlots.heightKey(2,0))}
    @Test fun independentSecondary(){assertNotEquals(WidgetSlots.idKey(0,0),WidgetSlots.idKey(0,1));assertNotEquals(WidgetSlots.heightKey(0,0),WidgetSlots.heightKey(0,1))}
    @Test fun fillsFreeSlot(){assertEquals(0,WidgetSlots.freeSlot(listOf(-1,8)));assertEquals(1,WidgetSlots.freeSlot(listOf(7,-1)));assertEquals(2,WidgetSlots.freeSlot(listOf(7,8)));assertNull(WidgetSlots.freeSlot(List(WidgetSlots.CAPACITY){it}))}
    @Test fun positionsSwap(){assertFalse(WidgetSlots.bottom(0,false));assertTrue(WidgetSlots.bottom(1,false));assertTrue(WidgetSlots.bottom(0,true));assertFalse(WidgetSlots.bottom(1,true));assertFalse(WidgetSlots.bottom(2,false))}
    @Test fun pageTransferPreservesDestinationAndRejectsStaleOrFull(){
        val target=WidgetTarget(0,0,44)
        fun ids(vararg v:Int)=List(WidgetSlots.CAPACITY){v.getOrElse(it){-1}}
        assertEquals(0,WidgetSlots.transferSlot(target,ids(44,45),ids(-1,46),1))
        assertEquals(2,WidgetSlots.transferSlot(target,ids(44,45),ids(46,47),1))
        assertNull(WidgetSlots.transferSlot(target,ids(45,44),ids(),1))
        assertNull(WidgetSlots.transferSlot(target,ids(44,45),List(WidgetSlots.CAPACITY){50+it},1))
        assertNull(WidgetSlots.transferSlot(target,ids(44,45),ids(44),1))
        assertNull(WidgetSlots.transferSlot(target,ids(44,44),ids(),1))
        assertNull(WidgetSlots.transferSlot(target,ids(44,45),ids(),0))
        assertNull(WidgetSlots.transferSlot(target,ids(44,45),ids(),-1))
        assertNull(WidgetSlots.transferSlot(target,listOf(44),listOf(-1),1))
    }
    @Test fun widgetIdsNeverExported(){assertFalse(LayoutBackup.ownedKey(WidgetSlots.idKey(0,1)));assertFalse(LayoutBackup.ownedKey(WidgetSlots.heightKey(0,1)))}
}
