package com.goreecloud.launcher

import java.net.URLEncoder

/** Sole owner-designated web provider until qualified GoreeCloud Search. No fallback. */
internal object WebSearchEngine {
    const val ENDPOINT="https://searxng.goreecloud.com/search?q="
    fun url(query:String):String=ENDPOINT+
        URLEncoder.encode(query.take(UniversalSearch.MAX_QUERY),"UTF-8")
}
