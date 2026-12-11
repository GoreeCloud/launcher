package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class HomeLayoutTest {
    @Test fun drawerColumnsFitWithoutIconCompression(){
        assertEquals(5,HomeLayout.drawerColumns(320,6,56))
        assertEquals(6,HomeLayout.drawerColumns(400,6,56))
        assertEquals(4,HomeLayout.drawerColumns(320,4,48))
        assertEquals(1,HomeLayout.drawerColumns(50,5,56))
    }
    @Test fun drawerSearchAndKeyboardDoNotShrinkIcons(){
        for(size in listOf(40,48,56))for(rows in 4..7)for(labels in listOf(false,true)){
            val minimum=size+(if(labels)40 else 0)+8
            for(viewport in listOf(0,40,120,200,350,700)){
                assertTrue(HomeLayout.drawerRowHeight(viewport,rows,size,labels,1f)>=minimum)
            }
        }
        assertEquals(144,HomeLayout.drawerRowHeight(120,7,56,true,2f))
        assertEquals(96,HomeLayout.drawerRowHeight(120,7,48,true,1f))
        assertEquals(56,HomeLayout.drawerRowHeight(120,7,48,false,1f))
        assertEquals(96,HomeLayout.drawerRowHeight(120,7,48,true,Float.NaN))
        assertEquals(100,HomeLayout.drawerRowHeight(600,6,48,true,1f))
    }
    @Test fun toolbarReservesActionTargetsAndTitle(){
        assertTrue(HomeLayout.drawerStackedToolbar(320,1f))
        assertFalse(HomeLayout.drawerStackedToolbar(360,1f))
        assertTrue(HomeLayout.drawerStackedToolbar(480,2.5f))
        assertFalse(HomeLayout.drawerStackedToolbar(480,2f))
        assertFalse(HomeLayout.drawerStackedToolbar(360,Float.NaN))
    }
    @Test fun workspaceUpgradeGeometryRemainsCompatible(){
        for(labels in listOf(false,true))for(icon in listOf(40,48,56))for(scale in listOf(1f,2f)){
            val p=HomeLayout.plan(600,5,10,icon,labels,scale,emptyList())
            assertEquals(maxOf(icon,48)+(24*scale).toInt()+8,p.rowHeight)
            assertEquals(600-2*p.rowHeight,p.blankHeight)
            assertFalse(p.scroll)
        }
        assertEquals(68,DockLayout.tileHeight(false))
        assertEquals(84,DockLayout.tileHeight(true))
    }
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
