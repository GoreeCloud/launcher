package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test

class FolderWorkspaceTest {
    private val folder="folder:one"
    private val a="app/A"
    private val b="app/B"
    private val c="app/C"
    @Test fun samePageUsesNearestEmptySlotAndPreservesExistingCells(){
        val cells=listOf(c,null,folder,null)
        val r=FolderWorkspace.extract(cells,cells,true,folder,listOf(a,b),a)!!
        assertEquals(listOf(c,a,folder,null),r.source)
        assertEquals(r.source,r.destination)
        assertEquals(listOf(b),r.members)
        assertEquals(listOf(c,null,folder,null),cells)
    }
    @Test fun lastMemberReusesFolderSlotEvenOnFullPage(){
        val cells=listOf(c,folder,b)
        val r=FolderWorkspace.extract(cells,cells,true,folder,listOf(a),a)!!
        assertEquals(listOf(c,a,b),r.source)
        assertTrue(r.members.isEmpty())
    }
    @Test fun fullPageRejectsWithoutRemovingMember(){
        val cells=listOf(c,folder)
        val members=listOf(a,b)
        assertNull(FolderWorkspace.extract(cells,cells,true,folder,members,a))
        assertEquals(listOf(a,b),members)
    }
    @Test fun crossPageKeepsSourceAndTargetPositions(){
        val r=FolderWorkspace.extract(listOf(null,folder,c),listOf(b,null,c),false,folder,listOf(a),a)!!
        assertEquals(listOf(null,null,c),r.source)
        assertEquals(listOf(b,a,c),r.destination)
        assertTrue(r.members.isEmpty())
    }
    @Test fun existingShortcutDoesNotDuplicate(){
        val cells=listOf(a,folder,c)
        val r=FolderWorkspace.extract(cells,cells,true,folder,listOf(a),a)!!
        assertEquals(listOf(a,null,c),r.source)
        assertTrue(r.members.isEmpty())
    }
    @Test fun invalidOrFullDestinationRejected(){
        val cells=listOf(folder,c)
        assertNull(FolderWorkspace.extract(cells,listOf(b,c),false,folder,listOf(a),a))
        assertNull(FolderWorkspace.extract(cells,cells,true,folder,listOf(a),"profile:7:app/A"))
        assertNull(FolderWorkspace.extract(cells,cells,true,folder,listOf(a,a),a))
        assertNull(FolderWorkspace.extract(cells,cells,true,"folder:missing",listOf(a),a))
    }
    @Test fun directDropUsesExactVacantSlot(){
        val cells=listOf(null,folder,null,c)
        val r=FolderWorkspace.extract(cells,cells,true,folder,listOf(a,b),a,2)!!
        assertEquals(listOf(null,folder,a,c),r.source)
        assertEquals(listOf(b),r.members)
    }
    @Test fun directDropRejectsOccupiedAndDuplicatePositions(){
        val cells=listOf(a,folder,null,c)
        assertNull(FolderWorkspace.extract(cells,cells,true,folder,listOf(a,b),a,2))
        assertNull(FolderWorkspace.extract(cells,cells,true,folder,listOf(b),b,3))
        assertNull(FolderWorkspace.extract(cells,cells,true,folder,listOf(b),b,8))
    }
    @Test fun directDropLastMemberCanReuseFolderCell(){
        val cells=listOf(c,folder,b)
        val r=FolderWorkspace.extract(cells,cells,true,folder,listOf(a),a,1)!!
        assertEquals(listOf(c,a,b),r.source)
        assertTrue(r.members.isEmpty())
    }
}
