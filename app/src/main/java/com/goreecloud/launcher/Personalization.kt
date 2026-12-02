package com.goreecloud.launcher

/** Bounded local-only app metadata. Keys are full activity components, never executable intents. */
internal object Personalization {
    const val MAX_OVERRIDES = 1200
    val prefixes = listOf("app_label:", "app_icon:", "app_category:", "app_swipe_up:")
    private val component = Regex("[A-Za-z0-9_.]+/[A-Za-z0-9_.$]+")
    fun owns(key: String) = prefixes.any { key.startsWith(it) }
    fun valid(key: String, value: String): Boolean {
        val prefix = prefixes.firstOrNull { key.startsWith(it) } ?: return false
        val id = key.removePrefix(prefix)
        if (id.length !in 3..300 || !component.matches(id)) return false
        return when (prefix) {
            "app_label:" -> validText(value, 60)
            "app_category:" -> validText(value, 30)
            "app_icon:" -> value == "system" || packParts(value) != null
            "app_swipe_up:" -> value.length in 3..300 && component.matches(value)
            else -> false
        }
    }
    fun validText(value: String, max: Int) =
        value.isNotBlank() && value.length <= max && value == value.trim() && value.none { it.isISOControl() }
    fun packParts(value: String): Pair<String,String>? {
        val parts = value.split(':')
        return if(parts.size == 3 && parts[0] == "pack" && IconMapping.validPackage(parts[1]) && IconMapping.validDrawable(parts[2])) parts[1] to parts[2] else null
    }
    fun categoryMatches(selected: String?, category: String) = selected == null || selected == category
    fun matches(query: String, label: String, original: String, key: String) =
        listOf(label,original,key).any { it.contains(query.trim(),ignoreCase=true) }
}
