package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class NativeCustomizationTest {
    @Test fun onlyCompletedUpwardSwipeCommits(){
        val swipe=IconSwipeGate(8f,52f,500L)
        assertFalse(swipe.move(0f,-3f,10))
        assertTrue(swipe.move(3f,-20f,70))
        assertFalse(swipe.release())
        assertTrue(swipe.move(5f,-65f,160))
        assertTrue(swipe.release())
    }
    @Test fun rejectHoldHorizontalDownAndMultiTouch(){
        for((dx,dy,t) in listOf(Triple(0f,-100f,510L),Triple(80f,-10f,100L),Triple(0f,80f,100L))){
            val swipe=IconSwipeGate(8f,52f,500L)
            assertFalse(swipe.move(dx,dy,t))
            assertFalse(swipe.release())
        }
        val swipe=IconSwipeGate(8f,52f,500L)
        assertTrue(swipe.move(0f,-70f,120L))
        swipe.cancel()
        assertFalse(swipe.release())
        val multi=IconSwipeGate(8f,52f,500L)
        assertFalse(multi.move(0f,-70f,120L,true))
        assertFalse(multi.release())
    }
    @Test fun explicitSearxngOriginAndEncodedQueries(){
        val q="a & b#c?☃"
        assertEquals("https://search.example/search?q=a+%26+b%23c%3F%E2%98%83",WebSearchEngine.url("https://search.example",q))
        assertEquals("https://other.example:8443/search?q=hello",WebSearchEngine.url("https://other.example:8443/","hello"))
        assertEquals("https://search.example",WebSearchEngine.origin("HTTPS://SEARCH.EXAMPLE:443/"))
        for(raw in listOf(null,"","http://search.example","https://user:secret@search.example","https://search.example/path","https://search.example?x=1","https://search.example#fragment","https://search.example:99999","https://search.example:","https://search.example.evil/path")){
            assertNull(raw,WebSearchEngine.origin(raw))
            if(raw.isNullOrBlank()){
                assertEquals("https://www.startpage.com/sp/search?query=a+%26+b%23c%3F%E2%98%83",WebSearchEngine.url(raw,q))
                assertEquals("Startpage",WebSearchEngine.label(raw))
            }else{
                assertThrows(IllegalArgumentException::class.java){WebSearchEngine.url(raw,q)}
                assertEquals("GoreeCloud Search unavailable",WebSearchEngine.label(raw))
            }
        }
        assertEquals("GoreeCloud Search",WebSearchEngine.label("https://search.example"))
        assertThrows(IllegalArgumentException::class.java){WebSearchEngine.url(null," ")}
        assertFalse(WebSearchEngine.url("https://search.example","https://evil.example").contains("https://evil.example"))
    }
    @Test fun configuredSearchOriginAndConsentAreDeviceLocal(){
        val base=mapOf("page_count" to 1,"home" to "","dock" to "","hidden" to "")
        val encoded=LayoutBackup.encode(base+(WebSearchEngine.ORIGIN_KEY to "https://search.example")+(WebSearchEngine.ENABLED_KEY to true))
        assertEquals(base,LayoutBackup.decode(encoded))
        assertFalse(String(encoded).contains("search.example"))
        assertThrows(IllegalArgumentException::class.java){LayoutBackup.decode(encoded+"search_web_origin=https://search.example\n".toByteArray())}
        assertThrows(IllegalArgumentException::class.java){LayoutBackup.decode(encoded+"search_web_origin_enabled=true\n".toByteArray())}
    }
    @Test fun legacyEnginesAreIgnoredOnRestoreAndExport(){
        val base=mapOf("page_count" to 1,"home" to "","dock" to "","hidden" to "")
        val backup=LayoutBackup.encode(base)
        for(engine in listOf("duckduckgo","brave","google","bing")){
            assertEquals(base,LayoutBackup.decode(backup+"search_web_engine=${engine}\n".toByteArray()))
            val exported=LayoutBackup.encode(base+("search_web_engine" to engine))
            assertFalse(String(exported).contains("search_web_engine"))
            assertEquals(base,LayoutBackup.decode(exported))
        }
        assertThrows(IllegalArgumentException::class.java){LayoutBackup.decode(backup+"search_web_engine=https://bad.test\n".toByteArray())}
    }
    @Test fun portableSwipeTargetIsValidated(){
        val key="app_swipe_up:com.a/.Main"
        val target="com.b/.Main"
        assertTrue(Personalization.valid(key,target))
        assertFalse(Personalization.valid(key,"https://bad.test"))
        assertFalse(Personalization.valid(key,"profile:1:com.b/.Main"))
        val map=mapOf("page_count" to 1,"home" to "com.a/.Main","dock" to "","hidden" to "",key to target)
        assertEquals(map,LayoutBackup.decode(LayoutBackup.encode(map)))
    }
}
