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
    @Test fun refusesWithoutConsent(){
        assertThrows(IllegalArgumentException::class.java){SearchAi.ask(SearchAi.Config("model","dummy"),"test",false)}
    }
}
