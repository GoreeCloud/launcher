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
    @Test fun accessibleTargetsExcludeInvalidAndAmbiguousDestinationsAcrossPages(){
        fun candidate(id:String,page:Int,slot:Int,members:List<String>,kind:FolderDropGate.Kind=FolderDropGate.Kind.FOLDER)=
            FolderMemberTransfer.Candidate(FolderDropGate.Target(page,slot,id,kind),members)
        val valid=candidate(t,2,8,listOf(b))
        val second=candidate("folder:nearby",0,3,listOf(c))
        val choices=listOf(candidate(s,0,1,listOf(a)),valid,candidate("folder:duplicate",1,1,listOf(a)),
            candidate("folder:ambiguous",0,2,listOf(b)),candidate("folder:ambiguous",2,2,listOf(c)),
            candidate("folder:full",0,5,List(40){"org.example.$it/.Main"}),candidate("folder:empty",0,6,emptyList()),
            candidate("folder:not-a-folder",0,7,listOf(b),FolderDropGate.Kind.APP),second)
        assertEquals(listOf(valid.target,second.target),FolderMemberTransfer.eligibleTargets(a,s,listOf(a),choices))
        assertTrue(FolderMemberTransfer.eligibleTargets(a,s,listOf(b),choices).isEmpty())
    }
    @Test fun aMoveCanFillButNotOverfillDestination(){
        val before=List(39){"org.example.$it/.Main"}
        assertEquals(40,FolderMemberTransfer.plan(a,s,t,listOf(a),before)?.destination?.size)
    }
}
