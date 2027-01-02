package com.goreecloud.launcher

import java.net.URI
import java.net.URLEncoder
import java.util.Locale

/** The person's own GoreeCloud Search server, or Startpage until one is connected. Opens only when tapped. */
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
    const val FALLBACK = "https://www.startpage.com/sp/search?query="
    fun configured(server: String?) = !server.isNullOrBlank()
    fun available(server: String?) = !configured(server) || origin(server) != null
    fun status(server: String?) = when {
        !configured(server) -> "Not connected · Startpage is used instead"
        !available(server) -> "Invalid saved address · edit or clear server"
        else -> "Connected to " + requireNotNull(origin(server)).removePrefix("https://")
    }
    fun label(server: String?) = if (server.isNullOrBlank()) "Startpage" else if (origin(server) != null) "GoreeCloud Search" else "GoreeCloud Search unavailable"
    fun url(server: String?, query: String): String {
        require(query.isNotBlank())
        val base = if (server.isNullOrBlank()) FALLBACK else requireNotNull(origin(server)) { "Invalid configured search origin" }.let { "$it/search?q=" }
        return base + URLEncoder.encode(query.take(UniversalSearch.MAX_QUERY), "UTF-8")
    }
}
