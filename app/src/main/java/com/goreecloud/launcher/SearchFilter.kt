package com.goreecloud.launcher

/** Presentation-only filtering; never expands permissions or initiates a network request. */
internal object SearchFilter {
    const val PERSONAL="personal"
    const val WORK="work"
    val labels=linkedMapOf("all" to "All","apps" to "Apps",PERSONAL to "Personal",WORK to "Work","shortcuts" to "Shortcuts","contacts" to "Contacts","extras" to "Settings","online" to "Web")
    /** Personal and Work narrow apps and their shortcuts; everything else belongs to neither. */
    fun allowed(filter:String,section:String)=when(filter){
        "all"->true
        PERSONAL,WORK->section=="apps"||section=="shortcuts"
        "online"->section=="web"||section=="answer"
        else->filter==section
    }
    fun profile(filter:String,work:Boolean)=when(filter){PERSONAL->!work;WORK->work;else->true}
    fun options(apps:Boolean,contacts:Boolean,shortcuts:Boolean,extras:Boolean,online:Boolean,profiles:Boolean=false)=
        labels.filterKeys{when(it){"apps"->apps;"contacts"->contacts;"shortcuts"->shortcuts;"extras"->extras;"online"->online;PERSONAL,WORK->profiles;else->true}}
    fun showProfileBadge(profile:String,duplicate:Boolean,showStandard:Boolean)=
        profile!=SearchDiscovery.STANDARD||showStandard
}
