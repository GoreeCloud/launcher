package com.goreecloud.launcher

import java.net.URLEncoder

/** Brave only until the owner accepts stable GoreeCloud Search. No alternate provider or fallback. */
internal object WebSearchEngine {
    fun url(query:String):String="https://search.brave.com/search?q="+
        URLEncoder.encode(query.take(UniversalSearch.MAX_QUERY),"UTF-8")
}
