package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class HomeLayoutTest {
    @Test fun widgetsNeverShrinkRows(){
        for(size in listOf(40,48,56)){
            val empty=HomeLayout.plan(650,5,10,size,true,1f,emptyList())
            for(heights in listOf(listOf(120),listOf(240),listOf(240,240))){
                val withWidgets=HomeLayout.plan(650,5,10,size,true,1f,heights)
                assertEquals(empty.rowHeight,withWidgets.rowHeight)
                assertEquals(2,withWidgets.appRows)
                assertTrue(withWidgets.rowHeight>=size+24)
            }
        }
    }
    @Test fun densePageScrollsWithoutDiscardingApps(){
        val p=HomeLayout.plan(350,5,35,56,true,1f,listOf(240,240))
        assertTrue(p.scroll);assertEquals(7,p.appRows);assertTrue(p.blankHeight>=48)
    }
    @Test fun sparsePageKeepsBottomAlignment(){
        val p=HomeLayout.plan(600,5,10,48,true,1f,listOf(120))
        assertFalse(p.scroll);assertEquals(600,p.appRows*p.rowHeight+p.blankHeight+120)
    }
    @Test fun emptyPageAndLargeText(){
        assertEquals(600,HomeLayout.plan(600,5,0,48,true,1f,emptyList()).blankHeight)
        assertTrue(HomeLayout.plan(600,5,10,56,true,2f,listOf(120)).rowHeight>=104)
        assertTrue(HomeLayout.plan(600,5,10,48,true,Float.NaN,emptyList()).rowHeight>=72)
    }
}
