package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class DockLayoutTest{
    @Test fun expandsAndPages(){
        assertEquals(5,DockLayout.perPage(320,56))
        assertEquals(2,DockLayout.pageCount(7,5,1))
        assertEquals(4,DockLayout.pageCount(7,5,4))
        assertEquals(40,DockLayout.decode((1..50).joinToString("\n")).size)
    }
    @Test fun moveDoesNotLoseIcons(){
        assertEquals(listOf("b","a","c"),DockLayout.place(listOf("a","b","c"),"a",1,3))
        assertEquals(listOf("a","d","b","c"),DockLayout.place(listOf("a","b","c"),"d",1,4))
        assertNull(DockLayout.place(listOf("a"),"b",0,1))
        assertNull(DockLayout.place(listOf("a"),"folder:x",0,40))
    }
    @Test fun pinFormat(){
        for(s in listOf("0123","12345","123456"))assertTrue(AppPinStore.validPin(s))
        for(s in listOf("123","1234567","1a23","１２３４"," 1234"))assertFalse(AppPinStore.validPin(s))
    }
}
