package com.goreecloud.launcher

/** UI preferences only; queries and results never enter the preference store. */
internal object SearchPresentation {
    val modes=linkedMapOf("drawer" to "Drawer","windowed" to "Windowed","immersive" to "Immersive")
    val positions=linkedMapOf("off" to "Hidden","top" to "Top of home","bottom" to "Above dock")
    fun mode(value:String?)=value?.takeIf{it in modes}?:"drawer"
    fun position(value:String?)=value?.takeIf{it in positions}?:"off"
    fun overlay(mode:String)=mode(mode)!="drawer"
}
