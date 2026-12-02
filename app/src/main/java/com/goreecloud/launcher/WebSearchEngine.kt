package com.goreecloud.launcher

import java.net.URLEncoder

/** Fixed HTTPS destinations; never transmit a query until the user selects Search web. */
internal object WebSearchEngine {
    const val DEFAULT="duckduckgo"
    val labels=linkedMapOf("duckduckgo" to "DuckDuckGo","brave" to "Brave Search","google" to "Google","bing" to "Bing")
    fun sanitize(value:String?)=value?.takeIf{it in labels}?:DEFAULT
    fun url(query:String,engine:String?):String{
        val base=when(sanitize(engine)){
            "brave"->"https://search.brave.com/search?q="
            "google"->"https://www.google.com/search?q="
            "bing"->"https://www.bing.com/search?q="
            else->"https://duckduckgo.com/?q="
        }
        return base+URLEncoder.encode(query.take(UniversalSearch.MAX_QUERY),"UTF-8")
    }
}
