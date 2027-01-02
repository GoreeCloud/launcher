package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class WebSearchEngineRegressionTest {
    @Test fun absentAndBlankOriginsAreExplicitFallback(){
        for(raw in listOf(null,""," ")){
            assertFalse(WebSearchEngine.configured(raw))
            assertTrue(WebSearchEngine.available(raw))
            assertEquals("Startpage",WebSearchEngine.label(raw))
            assertEquals(WebSearchEngine.FALLBACK+"a%26b",WebSearchEngine.url(raw,"a&b"))
        }
    }
    @Test fun invalidSavedOriginNeverFallsBack(){
        for(raw in listOf("http://search.example.invalid","https://user:secret@example.invalid","https://example.invalid/path","not an origin","https://example.invalid/?q=x")){
            assertTrue(WebSearchEngine.configured(raw))
            assertFalse(WebSearchEngine.available(raw))
            assertEquals("GoreeCloud Search unavailable",WebSearchEngine.label(raw))
            assertTrue(WebSearchEngine.status(raw).contains("Invalid saved address"))
            assertTrue(runCatching{WebSearchEngine.url(raw,"a&b")}.isFailure)
        }
    }
    @Test fun validOriginOnlyUsesSelectedDestination(){
        val raw="https://search.example.invalid:8443/"
        assertTrue(WebSearchEngine.configured(raw))
        assertTrue(WebSearchEngine.available(raw))
        assertEquals("GoreeCloud Search",WebSearchEngine.label(raw))
        assertEquals("https://search.example.invalid:8443/search?q=a%26b",WebSearchEngine.url(raw,"a&b"))
    }
}
