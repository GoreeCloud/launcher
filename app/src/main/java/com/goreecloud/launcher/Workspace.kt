package com.goreecloud.launcher

/** Ordered workspace model; page zero retains the 0.1 preference key. */
internal object Workspace {
    const val MAX_PAGES = 8
    const val MAX_TILES = 40
    fun pageKey(page: Int): String = if (page == 0) "home" else "home_page_$page"
    fun decode(value: String): List<String> = value.lineSequence().filter { it.isNotBlank() }.distinct().take(MAX_TILES).toList()
    fun toggle(items: List<String>, key: String, capacity: Int): List<String> =
        if (key in items) items - key else if (items.size < capacity) items + key else items
    fun move(items: List<String>, from: Int, to: Int): List<String> {
        if (from !in items.indices || to !in items.indices || from == to) return items
        return items.toMutableList().apply { add(to, removeAt(from)) }
    }
    fun transfer(source: List<String>, target: List<String>, key: String): Pair<List<String>, List<String>> {
        if (key !in source || (key !in target && target.size >= MAX_TILES)) return source to target
        return (source - key) to (if (key in target) target else target + key)
    }
}
