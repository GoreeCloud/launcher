package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class LauncherLayoutModeTest {
    @Test fun defaultAndUnknownValuesRemainStandard(){
        assertEquals(LauncherLayoutMode.STANDARD,LauncherLayoutMode.from(emptyMap<String,Any>()))
        assertEquals(LauncherLayoutMode.STANDARD,LauncherLayoutMode.sanitize("invalid"))
        assertEquals(LauncherLayoutMode.STANDARD,LauncherLayoutMode.from(mapOf(LauncherLayoutMode.KEY to 3)))
    }
    @Test fun setupAndBackupRoundTrip(){
        for(mode in LauncherLayoutMode.labels.keys){
            val o=SetupOptions(layoutMode=mode)
            assertEquals(o,SetupOptions.from(o.values()))
            assertEquals(mode,LayoutBackup.decode(LayoutBackup.encode(o.values()))[LauncherLayoutMode.KEY])
        }
        val p=mapOf("page_count" to 2,"home" to "org.example.a/.Main","home_page_1" to "org.example.b/.Main",
            "dock" to "org.example.c/.Main","hidden" to "",LauncherLayoutMode.KEY to LauncherLayoutMode.APPS)
        assertEquals(p,LayoutBackup.decode(LayoutBackup.encode(p)))
        assertFalse(SetupOptions(layoutMode=LauncherLayoutMode.SEARCH).values().keys.any{it=="home"||it=="dock"||it.startsWith("widget_")})
    }
    @Test fun noDrawerOutsideStandard(){
        assertEquals("drawer",LauncherLayoutMode.action(LauncherLayoutMode.STANDARD,"drawer"))
        for(mode in listOf(LauncherLayoutMode.SEARCH,LauncherLayoutMode.APPS)){
            assertEquals("none",LauncherLayoutMode.action(mode,"drawer"))
            assertEquals("settings",LauncherLayoutMode.action(mode,"settings"))
        }
    }
    @Test fun editorContrastUsesDarkWorkspaceOnlyWhereNecessary(){
        for(mode in listOf(LauncherLayoutMode.SEARCH,LauncherLayoutMode.APPS)){
            assertTrue(LauncherLayoutMode.darkEditor(mode,true,false,false))
            assertTrue(LauncherLayoutMode.darkEditor(mode,false,true,false))
            assertFalse(LauncherLayoutMode.darkEditor(mode,false,false,false))
            assertFalse(LauncherLayoutMode.darkEditor(mode,true,false,true))
            assertFalse(LauncherLayoutMode.darkEditor(mode,false,true,true))
        }
        assertFalse(LauncherLayoutMode.darkEditor(LauncherLayoutMode.STANDARD,true,false,false))
        assertFalse(LauncherLayoutMode.darkEditor("invalid",false,true,false))
    }
    @Test fun retainedPageClampsAfterCatalogChanges(){
        assertEquals(2,LauncherLayoutMode.clampPage(2,5))
        assertEquals(1,LauncherLayoutMode.clampPage(4,2))
        assertEquals(0,LauncherLayoutMode.clampPage(3,0))
        assertEquals(0,LauncherLayoutMode.clampPage(-1,3))
    }
    @Test fun allAppsPaginatedWithoutTruncation(){
        val items=(1..501).toList()
        for(capacity in listOf(1,16,30,49)){
            val pages=LauncherLayoutMode.pageCount(items.size,capacity)
            assertEquals(items,(0 until pages).flatMap{LauncherLayoutMode.page(items,it,capacity)})
        }
        assertEquals(1,LauncherLayoutMode.pageCount(0,30))
        assertTrue(LauncherLayoutMode.page(emptyList<String>(),0,30).isEmpty())
        assertEquals(listOf(31),LauncherLayoutMode.page((1..31).toList(),99,30))
        assertEquals(30,LauncherLayoutMode.pageCapacity(5,6))
    }
}
