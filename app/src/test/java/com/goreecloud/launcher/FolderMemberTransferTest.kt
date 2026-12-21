package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class FolderMemberTransferTest {
    private val a="org.example.a/.Main"
    private val b="org.example.b/.Main"
    private val c="org.example.c/.Main"
    private val s="folder:source"
    private val t="folder:target"

    @Test fun movePreservesOrderAndOriginalLists(){
        val source=listOf(a,b); val destination=listOf(c)
        assertEquals(FolderMemberTransfer.Plan(listOf(b),listOf(c,a)),FolderMemberTransfer.plan(a,s,t,source,destination))
        assertEquals(listOf(a,b),source);assertEquals(listOf(c),destination)
    }
    @Test fun lastMemberProducesExplicitEmptySource(){
        assertEquals(FolderMemberTransfer.Plan(emptyList(),listOf(b,a)),FolderMemberTransfer.plan(a,s,t,listOf(a),listOf(b)))
    }
    @Test fun duplicateFullSelfStaleAndProfileAreRejected(){
        assertNull(FolderMemberTransfer.plan(a,s,t,listOf(a),listOf(a,b)))
        assertNull(FolderMemberTransfer.plan(a,s,t,listOf(a),List(40){"org.example.$it/.Main"}))
        assertNull(FolderMemberTransfer.plan(a,s,s,listOf(a),listOf(b)))
        assertNull(FolderMemberTransfer.plan(a,s,t,listOf(b),listOf(c)))
        assertNull(FolderMemberTransfer.plan(a,s,t,listOf(a),emptyList()))
        assertNull(FolderMemberTransfer.plan(a,s,"live:gc",listOf(a),listOf(b)))
        assertNull(FolderMemberTransfer.plan("profile:1:$a",s,t,listOf("profile:1:$a"),listOf(b)))
    }
    @Test fun aMoveCanFillButNotOverfillDestination(){
        val before=List(39){"org.example.$it/.Main"}
        assertEquals(40,FolderMemberTransfer.plan(a,s,t,listOf(a),before)?.destination?.size)
    }
}
