package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class SearchPresentationTest {
    @Test fun existingLayoutsKeepTheirDefaults(){
        assertEquals("drawer",SearchPresentation.mode(null))
        assertEquals("drawer",SearchPresentation.mode("unknown"))
        assertEquals("off",SearchPresentation.position(null))
        assertEquals("off",SearchPresentation.position("unknown"))
    }
    @Test fun modesAndPositionsAreBounded(){
        assertTrue(SearchPresentation.overlay("windowed"))
        assertTrue(SearchPresentation.overlay("immersive"))
        assertFalse(SearchPresentation.overlay("drawer"))
        assertFalse(SearchPresentation.overlay("other"))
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
