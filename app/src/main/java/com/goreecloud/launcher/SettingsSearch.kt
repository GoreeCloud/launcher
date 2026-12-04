package com.goreecloud.launcher

/** Local settings lookup; no history, app inventory, or network access. */
internal object SettingsSearch {
    fun matches(query:String,group:String,title:String,detail:String):Boolean {
        val terms=query.trim().split(Regex("\\s+")).filter{it.isNotBlank()}
        val text="$group $title $detail"
        return terms.all{text.contains(it,ignoreCase=true)}
    }
}
