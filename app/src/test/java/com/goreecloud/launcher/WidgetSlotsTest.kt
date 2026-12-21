package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class WidgetSlotsTest {
    @Test fun targetRejectsReplacementAndInvalidSlot(){
        assertTrue(WidgetTarget(0,1,44).matches(44))
        assertFalse(WidgetTarget(0,1,44).matches(45))
        assertFalse(WidgetTarget(0,1,44).matches(-1))
        assertFalse(WidgetTarget(0,2,44).matches(44))
        assertFalse(WidgetTarget(-1,0,44).matches(44))
    }
    @Test fun existingIdsStayValid(){assertEquals("widget_2",WidgetSlots.idKey(2,0));assertEquals("widget_height_2",WidgetSlots.heightKey(2,0))}
    @Test fun independentSecondary(){assertNotEquals(WidgetSlots.idKey(0,0),WidgetSlots.idKey(0,1));assertNotEquals(WidgetSlots.heightKey(0,0),WidgetSlots.heightKey(0,1))}
    @Test fun fillsFreeSlot(){assertEquals(0,WidgetSlots.freeSlot(listOf(-1,8)));assertEquals(1,WidgetSlots.freeSlot(listOf(7,-1)));assertNull(WidgetSlots.freeSlot(listOf(7,8)))}
    @Test fun positionsSwap(){assertFalse(WidgetSlots.bottom(0,false));assertTrue(WidgetSlots.bottom(1,false));assertTrue(WidgetSlots.bottom(0,true));assertFalse(WidgetSlots.bottom(1,true))}
    @Test fun deliberateVerticalDragOnly(){
        assertEquals(true,WidgetSlots.dragDestination(false,0f,100f,48f))
        assertEquals(false,WidgetSlots.dragDestination(true,0f,-100f,48f))
        assertNull(WidgetSlots.dragDestination(false,100f,50f,48f))
        assertNull(WidgetSlots.dragDestination(false,0f,-100f,48f))
        assertNull(WidgetSlots.dragDestination(true,0f,20f,48f))
        assertNull(WidgetSlots.dragDestination(false,Float.NaN,100f,48f))
    }
    @Test fun pageTransferPreservesDestinationAndRejectsStaleOrFull(){
        val target=WidgetTarget(0,0,44)
        assertEquals(0,WidgetSlots.transferSlot(target,listOf(44,45),listOf(-1,46),1,false))
        assertEquals(1,WidgetSlots.transferSlot(target,listOf(44,45),listOf(-1,-1),1,true))
        assertNull(WidgetSlots.transferSlot(target,listOf(45,44),listOf(-1,-1),1,false))
        assertNull(WidgetSlots.transferSlot(target,listOf(44,45),listOf(46,47),1,false))
        assertNull(WidgetSlots.transferSlot(target,listOf(44,45),listOf(44,-1),1,false))
        assertNull(WidgetSlots.transferSlot(target,listOf(44,44),listOf(-1,-1),1,false))
        assertNull(WidgetSlots.transferSlot(target,listOf(44,45),listOf(-1,-1),0,false))
        assertNull(WidgetSlots.transferSlot(target,listOf(44,45),listOf(-1,-1),-1,false))
    }
    @Test fun widgetIdsNeverExported(){assertFalse(LayoutBackup.ownedKey(WidgetSlots.idKey(0,1)));assertFalse(LayoutBackup.ownedKey(WidgetSlots.heightKey(0,1)))}
}
