package com.goreecloud.launcher

/** Device-local serial-qualified work shortcuts; never trusted from portable backup. */
internal object ProfileHomePins {
    private val component=Regex("[A-Za-z0-9_.]+/[A-Za-z0-9_.$]+")
    fun valid(key:String):Boolean {
        val serial=SearchDiscovery.serial(key)?:return false
        val id=SearchDiscovery.component(key)
        return id.length in 3..300 && component.matches(id) && key==SearchDiscovery.profileKey(id,serial)
    }
}
