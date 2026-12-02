package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class SearchAiTest{
    @Test fun restrictsEndpoint(){
        assertEquals("https://openrouter.ai/api/v1/chat/completions",SearchAi.ENDPOINT)
        assertTrue(SearchAi.valid(SearchAi.Config("openrouter/auto","dummy")))
        assertFalse(SearchAi.valid(SearchAi.Config("","dummy")))
        assertFalse(SearchAi.valid(SearchAi.Config("model","")))
    }
    @Test fun sourceLinksAreHttpsOnly(){
        assertTrue(SearchAi.safeSource("https://example.org/source?q=test"))
        for(url in listOf("http://example.org","javascript:alert(1)","intent://example.org","https://user@example.org","https:///path","file:///data/local"))assertFalse(SearchAi.safeSource(url))
    }
    @Test fun configDoesNotPrintSecret(){
        assertFalse(SearchAi.Config("model","dummy-secret").toString().contains("dummy-secret"))
    }
    @Test fun refusesWithoutConsent(){
        assertThrows(IllegalArgumentException::class.java){SearchAi.ask(SearchAi.Config("model","dummy"),"test",false)}
    }
}
