package com.goreecloud.launcher

/** GoreeCloud apps the launcher links to, by package name. A lower rank is preferred. */
internal object EcosystemApps {
    fun aiRank(pkg:String):Int?=when{
        pkg=="com.goreecloud.ai"->0
        pkg=="com.goreecloud.ai.preview.connected"->1
        pkg.startsWith("com.goreecloud.ai.")->2
        else->null
    }
}
