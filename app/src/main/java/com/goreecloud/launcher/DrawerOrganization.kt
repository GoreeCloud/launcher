package com.goreecloud.launcher

internal object DrawerOrganization {
    const val FAVORITES_LIMIT=200
    const val MAX_QUERY=160
    fun matches(query:String,label:String,original:String,key:String):Boolean {
        val q=query.take(MAX_QUERY).trim()
        return q.isEmpty()||label.contains(q,ignoreCase=true)||original.contains(q,ignoreCase=true)||key.substringBefore('/').contains(q,ignoreCase=true)
    }
    fun favorites(raw:String):List<String> = raw.lineSequence().filter{it.length in 1..300&&it.contains('/')}.distinct().take(FAVORITES_LIMIT).toList()
    fun toggle(items:List<String>,key:String)=Workspace.toggle(items,key,FAVORITES_LIMIT)
    fun order(keys:List<String>,favorites:Set<String>,favoritesOnly:Boolean,descending:Boolean):List<String> {
        val visible=keys.distinct().filter{!favoritesOnly||it in favorites}
        return if(descending)visible.asReversed() else visible
    }
}
