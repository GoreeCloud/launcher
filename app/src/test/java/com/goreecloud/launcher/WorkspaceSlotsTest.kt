package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test

class WorkspaceSlotsTest {
    @Test fun existingLayoutStaysBottomAligned(){
        val cells=WorkspaceSlots.arrange(listOf("a","b"),"",6,5)
        assertEquals(30,cells.size);assertEquals("a",cells[25]);assertEquals("b",cells[26])
    }
    @Test fun sparsePositionAndOccupiedSwap(){
        val initial=WorkspaceSlots.arrange(listOf("a","b"),"",6,5)
        val moved=WorkspaceSlots.place(initial,"a",2)!!
        assertEquals("a",moved[2]);assertNull(moved[25]);assertEquals("b",moved[26])
        val swap=WorkspaceSlots.place(moved,"a",26)!!
        assertEquals("b",swap[2]);assertEquals("a",swap[26])
        assertEquals(swap,WorkspaceSlots.arrange(swap.filterNotNull(),WorkspaceSlots.encode(swap),6,5))
    }
    @Test fun crossSurfaceInsertPreservesOccupant(){
        val cells=listOf("a",null,"b",null)
        assertEquals(listOf("x","a","b",null),WorkspaceSlots.place(cells,"x",0))
        assertNull(WorkspaceSlots.place(listOf("a","b"),"x",0))
        assertEquals(listOf(null,null,"b",null),WorkspaceSlots.remove(cells,"a"))
    }
    @Test fun folderPlacementPreservesIdentityAndOtherItems(){
        val folder="folder:fixture"
        val initial=listOf(folder,"a",null,"b")
        val moved=WorkspaceSlots.place(initial,folder,2)!!
        assertEquals(listOf(null,"a",folder,"b"),moved)
        assertEquals(listOf(null,folder,"a","b"),WorkspaceSlots.place(moved,folder,1))
        assertEquals(listOf(folder,"a",null),WorkspaceSlots.place(listOf(null,"a",null),folder,0))
        assertNull(WorkspaceSlots.place(listOf("a","b"),folder,0))
        assertEquals(initial,listOf(folder,"a",null,"b"))
    }
    @Test fun unspecifiedDropJoinsExistingContent(){
        val cells=WorkspaceSlots.arrange(listOf("a","b"),"",6,5)
        assertEquals(27,WorkspaceSlots.open(cells,5))
        val fullRow=WorkspaceSlots.arrange((1..5).map{"$it"},"",6,5)
        assertEquals(20,WorkspaceSlots.open(fullRow,5))
        assertEquals(0,WorkspaceSlots.open(List(30){null},5))
        assertEquals(-1,WorkspaceSlots.open(List(30){"$it"},5))
        assertEquals(-1,WorkspaceSlots.open(emptyList(),5))
    }
    @Test fun malformedPositionsNeverDiscardShortcuts(){
        val tiles=listOf("a","b")
        for(raw in listOf("1,1","80,1","1","garbage"))assertEquals(tiles,WorkspaceSlots.arrange(tiles,raw,4,4).filterNotNull())
    }
    @Test fun gestureOnlyCapturesAfterHold(){
        val gate=DragTouchGate(500,8f)
        assertEquals(DragTouchGate.Result.CANCEL,gate.move(100,20f,0f,false))
        assertEquals(DragTouchGate.Result.WAIT,gate.move(700,2f,2f,false))
        assertEquals(DragTouchGate.Result.CAPTURE,gate.move(700,20f,0f,false))
        assertEquals(DragTouchGate.Result.CANCEL,gate.move(700,20f,0f,true))
    }
    @Test fun positionsBackUpAndFollowPageOrder(){
        val input=mapOf("page_count" to 2,"home" to "com.a/.Main","home_page_1" to "com.b/.Main","dock" to "","hidden" to "","home_slots_0" to "2","home_slots_1" to "8")
        val saved=LayoutBackup.decode(LayoutBackup.encode(input))
        assertEquals("2",saved["home_slots_0"])
        assertEquals("8",PageOrder.remap(saved,listOf(1,0))["home_slots_0"])
    }
}
