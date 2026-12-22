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
}
