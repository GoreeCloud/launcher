package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class WorkspaceEditLockTest {
    @Test fun requiresManualInitializedWorkspaceWithoutPendingOperations(){
        assertNull(WorkspaceEditLock.blockReason("manual",true,false,false))
        assertNotNull(WorkspaceEditLock.blockReason("recent",true,false,false))
        assertNotNull(WorkspaceEditLock.blockReason("frequent",true,false,false))
        assertNotNull(WorkspaceEditLock.blockReason("manual",false,false,false))
        assertNotNull(WorkspaceEditLock.blockReason("manual",true,true,false))
        assertNotNull(WorkspaceEditLock.blockReason("manual",true,false,true))
    }
    @Test fun localOnlyAndScoped(){
        assertTrue(WorkspaceEditLock.protectedList("dock"))
        assertTrue(WorkspaceEditLock.protectedList("home"))
        assertTrue(WorkspaceEditLock.protectedList("home_page_2"))
        assertTrue(WorkspaceEditLock.protectedList("members_folder:abc"))
        assertFalse(WorkspaceEditLock.protectedList("favorites"))
        assertFalse(WorkspaceEditLock.protectedList("hidden"))
        assertFalse(LayoutBackup.ownedKey(WorkspaceEditLock.KEY))
        assertFalse(LayoutBackup.decode(LayoutBackup.encode(mapOf(WorkspaceEditLock.KEY to true))).containsKey(WorkspaceEditLock.KEY))
    }
}
