package com.goreecloud.launcher

/** Presentation-only filtering; never expands permissions or initiates a network request. */
internal object SearchFilter {
    val labels=linkedMapOf("all" to "All results","apps" to "Apps","contacts" to "Contacts","shortcuts" to "Shortcuts","extras" to "Calculator & actions","online" to "Web & AI")
    fun allowed(filter:String,section:String)=when(filter){
        "all"->true
        "online"->section=="web"||section=="answer"
        else->filter==section
    }
    fun options(apps:Boolean,contacts:Boolean,shortcuts:Boolean,extras:Boolean,online:Boolean)=
        labels.filterKeys{when(it){"apps"->apps;"contacts"->contacts;"shortcuts"->shortcuts;"extras"->extras;"online"->online;else->true}}
    fun showProfileBadge(profile:String,duplicate:Boolean,showStandard:Boolean)=
        profile!=SearchDiscovery.STANDARD||duplicate||showStandard
}
