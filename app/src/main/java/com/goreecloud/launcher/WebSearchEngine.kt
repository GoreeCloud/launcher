package com.goreecloud.launcher

import java.net.URI
import java.net.URLEncoder
import java.util.Locale

/** Explicit operator-selected SearXNG HTTPS origin. No default or fallback. */
internal object WebSearchEngine {
    const val ORIGIN_KEY = "search_web_origin"
    const val ENABLED_KEY = "search_web_origin_enabled"
    fun origin(raw: String?): String? = runCatching {
        val value = raw?.trim().orEmpty()
        require(value.length in 1..253)
        val uri = URI(value)
        require(uri.scheme.equals("https", ignoreCase = true))
        require(uri.userInfo == null && uri.rawQuery == null && uri.rawFragment == null)
        require(uri.rawPath.isNullOrEmpty() || uri.rawPath == "/")
        val host = requireNotNull(uri.host).lowercase(Locale.ROOT)
        require(host.length <= 253 && host.split('.').all { label ->
            label.length in 1..63 && label.matches(Regex("[a-z0-9](?:[a-z0-9-]*[a-z0-9])?"))
        })
        require(uri.port == -1 || uri.port in 1..65535)
        require(uri.rawAuthority.equals(host + if (uri.port == -1) "" else ":" + uri.port, ignoreCase = true))
        "https://" + host + if (uri.port == -1 || uri.port == 443) "" else ":" + uri.port
    }.getOrNull()
    fun url(server: String?, query: String): String {
        val selected = requireNotNull(origin(server)) { "Configure your HTTPS SearXNG server first" }
        require(query.isNotBlank())
        return selected + "/search?q=" + URLEncoder.encode(query.take(UniversalSearch.MAX_QUERY), "UTF-8")
    }
}
