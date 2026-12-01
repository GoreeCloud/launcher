package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class EdgeDropTest {
    @Test fun nearEdgesTransfers(){assertEquals(0,Workspace.edgePage(1,3,8f,320f,12f));assertEquals(2,Workspace.edgePage(1,3,312f,320f,12f))}
    @Test fun insideDoesNotTransfer(){assertNull(Workspace.edgePage(1,3,300f,320f,12f));assertNull(Workspace.edgePage(1,3,160f,320f,12f))}
    @Test fun boundedByExistingPages(){assertNull(Workspace.edgePage(0,3,-50f,320f,12f));assertNull(Workspace.edgePage(2,3,400f,320f,12f))}
}
