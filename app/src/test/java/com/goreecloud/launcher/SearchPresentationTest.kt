package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class SearchPresentationTest {
    @Test fun existingLayoutsKeepTheirDefaults(){
        assertEquals("pulldown",SearchPresentation.mode(null))
        assertEquals("pulldown",SearchPresentation.mode("unknown"))
        assertEquals("off",SearchPresentation.position(null))
        assertEquals("off",SearchPresentation.position("unknown"))
    }
    @Test fun defaultAndMigration(){
        assertEquals("search",SetupOptions().down)
        assertEquals("search",SetupOptions.from(emptyMap<String,Any>()).down)
        assertEquals("search",SearchPresentation.migratedSwipeDown("none",false))
        assertEquals("search",SearchPresentation.migratedSwipeDown(null,false))
        assertNull(SearchPresentation.migratedSwipeDown("edit",false))
        assertNull(SearchPresentation.migratedSwipeDown("none",true))
        assertEquals("none",SetupOptions.from(mapOf("swipe_down" to "none")).down)
    }
    @Test fun pullProgressIsBounded(){
        assertEquals(0f,SearchPresentation.pullProgress(-5f,70f),0f)
        assertEquals(.5f,SearchPresentation.pullProgress(35f,70f),0f)
        assertEquals(1f,SearchPresentation.pullProgress(150f,70f),0f)
        assertEquals(0f,SearchPresentation.pullProgress(Float.NaN,70f),0f)
    }
    @Test fun modesAndPositionsAreBounded(){
        assertEquals("windowed",SearchPresentation.mode("windowed"))
        assertEquals("immersive",SearchPresentation.mode("immersive"))
        assertEquals("pulldown",SearchPresentation.mode("drawer"))
        assertEquals("pulldown",SearchPresentation.mode("other"))
        assertFalse("drawer" in SearchPresentation.modes)
        assertEquals("top",SearchPresentation.position("top"))
        assertEquals("bottom",SearchPresentation.position("bottom"))
    }
    @Test fun backupOnlyContainsPresentationPreferences(){
        val values=mapOf("page_count" to 1,"home" to "","dock" to "","hidden" to "",
            "search_mode" to "immersive","home_search_position" to "bottom","search_query" to "private")
        val result=LayoutBackup.decode(LayoutBackup.encode(values))
        assertEquals("immersive",result["search_mode"])
        assertEquals("bottom",result["home_search_position"])
        assertFalse(result.containsKey("search_query"))
        assertThrows(IllegalArgumentException::class.java){LayoutBackup.encode(values+("search_mode" to "arbitrary"))}
    }
}
