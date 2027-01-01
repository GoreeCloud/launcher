package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class HomeMotionTest {
    @Test fun everyMovementEndsExactlyAtRest(){
        for(row in 0..7)for(column in 0..6)assertEquals(HomeMotion.REST,HomeMotion.light(HomeMotion.LIGHTS_MS,HomeMotion.lightDelay(row,8,column)))
        assertEquals(HomeMotion.REST,HomeMotion.land(HomeMotion.LAND_MS));assertEquals(HomeMotion.REST,HomeMotion.dip(HomeMotion.TAP_MS));assertEquals(HomeMotion.REST,HomeMotion.dip(0f))
        assertEquals(0f,HomeMotion.bob(HomeMotion.LAND_MS,1f),0f);for(tile in 0..2)assertEquals(HomeMotion.REST,HomeMotion.wake(HomeMotion.LIGHTS_MS,tile))
        assertEquals(1f,HomeMotion.sunrise(HomeMotion.LIGHTS_MS),0f);assertEquals(1f,HomeMotion.fill(HomeMotion.LIGHTS_MS),0f)
        assertEquals(1f,HomeMotion.open(HomeMotion.DOOR_MS),0f);assertEquals(0f,HomeMotion.shut(HomeMotion.SHUT_MS),0f)
    }
    /** Nothing jumps at the end: the last picture before rest is already there. */
    @Test fun theLastMomentIsAlreadyInPlace(){
        for(rows in 1..8)for(row in 0 until rows)for(column in 0..6){
            val last=HomeMotion.light(HomeMotion.LIGHTS_MS-1,HomeMotion.lightDelay(row,rows,column))
            assertEquals(0f,last.y,.01f);assertEquals(1f,last.scale,.01f);assertEquals(1f,last.alpha,.01f);assertEquals(0f,last.glow,.12f)
        }
        val fallen=HomeMotion.land(HomeMotion.LAND_MS-1);assertEquals(0f,fallen.y,.05f);assertEquals(0f,fallen.glow,.01f)
        assertEquals(0f,HomeMotion.bob(HomeMotion.LAND_MS-1,1f),.05f)
    }
    @Test fun lightsStartInTheDockAndClimb(){
        assertTrue(HomeMotion.dockDelay(4)<HomeMotion.lightDelay(5,6,0))
        for(row in 1..5)assertTrue(HomeMotion.lightDelay(row,6,0)<HomeMotion.lightDelay(row-1,6,6))
    }
    @Test fun aTapDipsAndAFallLands(){
        assertTrue(HomeMotion.dip(150f).scale<.9f);assertTrue(HomeMotion.dip(150f).y>4f)
        assertTrue(HomeMotion.land(0f).y< -100f);assertEquals(6f,HomeMotion.land(HomeMotion.TOUCH).y,.01f)
        assertTrue((0..2200).any{HomeMotion.bob(it.toFloat(),1f)< -2f});assertEquals(0f,HomeMotion.bob(700f,3f),0f)
        assertEquals(.72f,HomeMotion.sink(600f).scale,.001f);assertEquals(0f,HomeMotion.sink(600f).alpha,.001f)
    }
    @Test fun theLineWalksOnceAroundAndCloses(){
        val points=(0..400).map{HomeMotion.outline(376f,166f,24f,it/400f)}
        assertEquals(24f,points.first().first,.01f);assertEquals(0f,points.first().second,.01f)
        assertEquals(points.first().first,points.last().first,.05f);assertEquals(points.first().second,points.last().second,.05f)
        assertTrue(points.all{(x,y)->x in -.01f..376.01f&&y in -.01f..166.01f})
        points.zipWithNext{a,b->assertTrue(kotlin.math.hypot(a.first-b.first,a.second-b.second)<3f)}
        val square=(0..40).map{HomeMotion.outline(10f,10f,0f,it/40f)};assertTrue(square.none{it.first.isNaN()||it.second.isNaN()})
    }
    @Test fun onlyOneChangeIsNews(){
        assertEquals(HomeMotion.News(),HomeMotion.news(null,setOf("a")))
        assertEquals(HomeMotion.News(came="b"),HomeMotion.news(setOf("a"),setOf("a","b")))
        assertEquals(HomeMotion.News(went="a"),HomeMotion.news(setOf("a","b"),setOf("b")))
        assertEquals(HomeMotion.News(),HomeMotion.news(setOf("a"),setOf("b")))
        assertEquals(HomeMotion.News(),HomeMotion.news(setOf("a"),setOf("a","b","c")))
        assertEquals(HomeMotion.News(),HomeMotion.news(setOf("a"),setOf("a")))
    }
    @Test fun edgesStopWhereSomethingElseStands(){
        val cells=MutableList<String?>(30){null};cells[8]="app"  // row 1, column 3 of five
        val page=HomeGrid.arrange(5,cells,listOf(HomeGrid.Block("widget:0",HomeGrid.Span(1,0,2,2),2,2,HomeGrid.Near.TOP)))
        val room=ResizeRoom.of(page,"widget:0",70f,90f)!!
        assertEquals(-1..1,room.columns);assertEquals(-1..3,room.rows)
        assertEquals(1,room.columns(500f));assertEquals(0,room.columns(30f));assertEquals(-1,room.columns(-60f))
        assertEquals(70f,room.widthPull(500f),0f);assertEquals(-90f,room.heightPull(-500f),0f)
        assertNull(ResizeRoom.of(page,"widget:3",70f,90f));assertNull(ResizeRoom.of(page,"widget:0",0f,90f))
    }
}
