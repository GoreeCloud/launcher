package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class SearchAiTest{
    @Test fun restrictsEndpoint(){
        assertEquals("https://openrouter.ai/api/v1/chat/completions",SearchAi.endpoint(SearchAi.OPENROUTER,"https://other.test"))
        assertEquals("https://ai.example.test/api/v1/chat",SearchAi.endpoint(SearchAi.GOREECLOUD,"https://ai.example.test"))
        for(url in listOf("http://example.test","https://user@example.test","https://example.test/path","https://example.test/?x=1","https://example.test/#x"))assertNull(SearchAi.endpoint(SearchAi.GOREECLOUD,url))
        assertNull(SearchAi.endpoint("other","https://example.test"))
    }
    @Test fun refusesWithoutConsent(){
        assertThrows(IllegalArgumentException::class.java){SearchAi.ask(SearchAi.Config(SearchAi.OPENROUTER,"","model","dummy"),"test",false)}
    }
}
