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
    @Test fun enginesEncodeQueriesAndRejectUnknownProviders(){
        val q="a & b#c?☃"
        assertEquals("https://duckduckgo.com/?q=a+%26+b%23c%3F%E2%98%83",WebSearchEngine.url(q,"unknown"))
        assertTrue(WebSearchEngine.url(q,"brave").startsWith("https://search.brave.com/search?q="))
        assertTrue(WebSearchEngine.url(q,"google").startsWith("https://www.google.com/search?q="))
        assertTrue(WebSearchEngine.url(q,"bing").startsWith("https://www.bing.com/search?q="))
        assertFalse(WebSearchEngine.url("https://bad.test/?q=x","duckduckgo").contains("https://bad.test"))
    }
    @Test fun portableSwipeTargetAndEngineAreValidated(){
        val key="app_swipe_up:com.a/.Main"
        val target="com.b/.Main"
        assertTrue(Personalization.valid(key,target))
        assertFalse(Personalization.valid(key,"https://bad.test"))
        assertFalse(Personalization.valid(key,"profile:1:com.b/.Main"))
        val map=mapOf("page_count" to 1,"home" to "com.a/.Main","dock" to "","hidden" to "",key to target,"search_web_engine" to "brave")
        assertEquals(map,LayoutBackup.decode(LayoutBackup.encode(map)))
    }
}
