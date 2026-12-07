package com.goreecloud.launcher

/** Device-local serial-qualified related-profile shortcuts; never trusted from portable backup. */
internal object ProfileHomePins {
    private val component=Regex("[A-Za-z0-9_.]+/[A-Za-z0-9_.$]+")
    // Android 15+ exposes verified profile types. Legacy related profiles stay explicitly unclassified.
    // Do not enable pins for modern clone/private/unknown profiles by broadening the fallback.
    fun eligible(profile:String?,api:Int):Boolean = api>=26 && (profile==SearchDiscovery.WORK || (api<35&&profile==SearchDiscovery.OTHER))
    fun unavailableLabel(api:Int)=if(api<35)"Profile app unavailable" else "Work app unavailable"
    fun valid(key:String):Boolean {
        val serial=SearchDiscovery.serial(key)?:return false
        val id=SearchDiscovery.component(key)
        return id.length in 3..300 && component.matches(id) && key==SearchDiscovery.profileKey(id,serial)
    }
}
