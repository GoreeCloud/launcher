package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class LoopingHomePagesTest {
    @Test fun repeatedSwipesWrapBothDirectionsWithoutChangingIdentity(){
        for(count in 2..8){
            val origin=LoopingHomePages.center(count,0)
            for(delta in -100..100)
                assertEquals(Math.floorMod(delta,count),LoopingHomePages.logical(count,origin+delta))
        }
    }
    @Test fun nearestLogicalTargetsStayWithinOneCycle(){
        for(count in 2..8)for(from in 0 until count)for(to in 0 until count){
            val origin=LoopingHomePages.center(count,from)
            val target=LoopingHomePages.nearest(count,origin,to)
            assertEquals(to,LoopingHomePages.logical(count,target))
            assertTrue(kotlin.math.abs(target-origin)<=count/2)
        }
    }
    @Test fun recenterPreservesLogicalPageAndSinglePageIsFinite(){
        for(count in 2..8)for(index in 0 until count){
            assertTrue(LoopingHomePages.needsRecenter(count,index))
            assertTrue(LoopingHomePages.needsRecenter(count,LoopingHomePages.slots(count)-count+index))
            assertFalse(LoopingHomePages.needsRecenter(count,LoopingHomePages.center(count,index)))
            assertEquals(index,LoopingHomePages.logical(count,LoopingHomePages.center(count,index)))
        }
        assertEquals(1,LoopingHomePages.slots(1));assertEquals(0,LoopingHomePages.nearest(1,0,0))
    }
    @Test fun edgeTargetsRemainInBounds(){
        for(count in 2..8)for(origin in listOf(0,LoopingHomePages.slots(count)-1))for(target in 0 until count){
            val result=LoopingHomePages.nearest(count,origin,target)
            assertTrue(result in 0 until LoopingHomePages.slots(count))
            assertEquals(target,LoopingHomePages.logical(count,result))
        }
    }
}
