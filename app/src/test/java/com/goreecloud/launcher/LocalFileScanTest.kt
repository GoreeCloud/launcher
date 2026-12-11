package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class LocalFileScanTest {
    private fun file(id:String,name:String)=LocalFileScan.Node(id,name,"text/plain")
    private fun dir(id:String)=LocalFileScan.Node(id,id,LocalFileScan.DIRECTORY)
    @Test fun nestedAndOrdered(){
        val result=LocalFileScan.scan("root","plan"){id,_->
            LocalFileScan.Page(if(id=="root")listOf(file("a","House plan.txt"),dir("nested"),file("b","Plan")) else listOf(file("c","Planning.txt")))
        }
        assertEquals(listOf("b","c","a"),result.hits.map{it.id})
        assertFalse(result.limited)
    }
    @Test fun cycleAndDuplicateOpaqueIdentity(){
        var calls=0
        val result=LocalFileScan.scan("root","plan"){_,_->
            calls++;LocalFileScan.Page(listOf(dir("root"),dir("nested"),file("primary:Docs/plan","Plan.txt"),file("primary:Docs/plan","Plan duplicate")))
        }
        assertEquals(2,calls);assertEquals(1,result.hits.size)
    }
    @Test fun rowLimitAndTopHits(){
        val r=LocalFileScan.scan("root","plan"){_,remaining->
            assertEquals(512,remaining);LocalFileScan.Page(List(513){file("id"+it,"Plan "+it)})
        }
        assertTrue(r.limited);assertEquals(20,r.hits.size)
    }
    @Test fun depthBound(){
        var calls=0
        val r=LocalFileScan.scan("root","plan"){_,_->calls++;LocalFileScan.Page(listOf(dir("dir"+calls)))}
        assertEquals(7,calls);assertTrue(r.limited)
    }
    @Test fun malformedAndShortQueries(){
        for(q in listOf("x","a\nb","a".repeat(161)))assertTrue(LocalFileScan.scan("root",q){_,_->error("not queried")}.hits.isEmpty())
        val r=LocalFileScan.scan("root","plan"){_,_->LocalFileScan.Page(listOf(file("","Plan"),file("ok","Plan\u202E"),file("good","Plan.txt")))}
        assertEquals(listOf("good"),r.hits.map{it.id})
    }
    @Test fun cancellationPropagates(){
        var checks=0
        try{LocalFileScan.scan("root","plan",{if(++checks>1)throw InterruptedException()}){_,_->LocalFileScan.Page(listOf(file("a","Plan")))};fail("expected cancellation")}
        catch(_:InterruptedException){}
    }
    @Test fun providerIndicatesPartialPage(){
        assertTrue(LocalFileScan.scan("root","plan"){_,_->LocalFileScan.Page(emptyList(),true)}.limited)
    }
}
