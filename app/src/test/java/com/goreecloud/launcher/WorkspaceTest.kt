package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class WorkspaceTest {
    @Test fun legacyPageKey() { assertEquals("home", Workspace.pageKey(0)); assertEquals("home_page_2", Workspace.pageKey(2)) }
    @Test fun decodePreservesOrder() { assertEquals(listOf("b","a","c"), Workspace.decode("b\na\nb\n\nc")) }
    @Test fun toggleCapacityAndRemoval() {
        assertEquals(listOf("a"), Workspace.toggle(listOf("a"), "b", 1))
        assertEquals(emptyList<String>(), Workspace.toggle(listOf("a"), "a", 1))
    }
    @Test fun movesBothDirections() {
        assertEquals(listOf("b","c","a"), Workspace.move(listOf("a","b","c"),0,2))
        assertEquals(listOf("c","a","b"), Workspace.move(listOf("a","b","c"),2,0))
    }
    @Test fun invalidMoveIsUnchanged() { assertEquals(listOf("a"), Workspace.move(listOf("a"),0,9)) }
    @Test fun transferIsLossless() {
        val source=listOf("a","b"); val full=(1..Workspace.MAX_TILES).map { "app$it" }
        assertEquals(source to full, Workspace.transfer(source,full,"a"))
        assertEquals(listOf("b") to listOf("a"), Workspace.transfer(source, listOf("a"),"a"))
        assertEquals(listOf("b") to listOf("c","a"), Workspace.transfer(source,listOf("c"),"a"))
    }
}
