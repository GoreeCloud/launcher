package com.goreecloud.launcher

/** Local presentation preference only. All external actions remain explicit. */
internal object SearchOrder {
    const val DEFAULT="balanced"
    val labels=linkedMapOf("balanced" to "Balanced","apps_first" to "Apps first","people_first" to "Contacts first","web_first" to "Web and AI first")
    fun sanitize(value:String?)=value?.takeIf{it in labels}?:DEFAULT
    fun sections(value:String?)=when(sanitize(value)){
        "apps_first"->listOf("apps","extras","contacts","shortcuts","web","answer")
        "people_first"->listOf("contacts","shortcuts","apps","extras","web","answer")
        "web_first"->listOf("web","answer","extras","apps","contacts","shortcuts")
        else->listOf("extras","apps","contacts","shortcuts","web","answer")
    }
}
