package com.goreecloud.launcher

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class SearchAiJsonTest {
    private val config=SearchAi.Config("openrouter/auto","synthetic-key")
    private fun response(content:Any="Answer",finish:String="stop",annotations:JSONArray=JSONArray()):JSONObject=
        JSONObject().put("choices",JSONArray().put(JSONObject().put("finish_reason",finish)
            .put("message",JSONObject().put("content",content).put("annotations",annotations))))
    @Test fun knowledgeAndWebBodiesKeepPrivacyBoundary(){
        val normal=SearchAi.requestBody(config,"Synthetic question",false)
        val p=normal.getJSONObject("provider")
        assertTrue(p.getBoolean("zdr"));assertTrue(p.getBoolean("require_parameters"))
        assertEquals("deny",p.getString("data_collection"));assertFalse(normal.has("tools"))
        assertEquals(2,normal.getJSONArray("messages").length())
        assertFalse(normal.toString().contains("synthetic-key"))
        val web=SearchAi.requestBody(config,"Synthetic question",true)
        assertFalse(web.getJSONObject("provider").has("zdr"))
        assertEquals("openrouter:web_search",web.getJSONArray("tools").getJSONObject(0).getString("type"))
    }
    @Test fun responseMetadataIsTypedAndOptional(){
        val r=response().put("model","example/model").put("provider","Example")
            .put("usage",JSONObject().put("total_tokens",25).put("cost",0.000123))
        val answer=SearchAi.parseAnswer(r)
        assertEquals("example/model",answer.model);assertEquals(25L,answer.tokens)
        assertEquals(0.000123,answer.cost!!,0.0)
        r.put("model",JSONObject.NULL).put("provider",7)
        r.put("usage",JSONObject().put("total_tokens",2.5).put("cost","0"))
        val malformed=SearchAi.parseAnswer(r)
        assertNull(malformed.model);assertNull(malformed.provider)
        assertNull(malformed.tokens);assertNull(malformed.cost)
    }
    @Test fun malformedContentAndProviderErrorsAreRejected(){
        for(value in listOf(JSONObject.NULL,42,JSONArray()," ")){
            assertThrows(Exception::class.java){SearchAi.parseAnswer(response(value))}
        }
        assertThrows(Exception::class.java){SearchAi.parseAnswer(response().put("error",JSONObject().put("message","synthetic")))}
    }
    @Test fun citationsAreBoundedDeduplicatedAndSafe(){
        fun citation(url:String,title:Any)=JSONObject().put("type","url_citation").put("url_citation",JSONObject().put("url",url).put("title",title))
        val citations=JSONArray().put(citation("https://example.org/one","spoof\u202E"))
            .put(citation("https://example.org/one","duplicate")).put(citation("javascript:alert(1)","unsafe"))
            .put(citation("https://example.org/two",JSONObject.NULL))
        val result=SearchAi.parseAnswer(response(annotations=citations))
        assertEquals(2,result.sources.size);assertTrue(result.sources.all{it.title=="example.org"})
    }
    @Test fun truncatedResponsesAreMarked(){
        assertTrue(SearchAi.parseAnswer(response(finish="length")).incomplete)
        assertTrue(SearchAi.parseAnswer(response(finish="content_filter")).incomplete)
        val long=SearchAi.parseAnswer(response("x".repeat(12001)))
        assertEquals(12000,long.text.length);assertTrue(long.incomplete)
        assertFalse(SearchAi.parseAnswer(response()).incomplete)
    }
}
