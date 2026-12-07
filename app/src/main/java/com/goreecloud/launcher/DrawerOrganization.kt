package com.goreecloud.launcher

internal object DrawerOrganization {
    const val FAVORITES_LIMIT=200
    const val MAX_QUERY=160
    fun matches(query:String,label:String,original:String,key:String):Boolean {
        val q=query.take(MAX_QUERY).trim()
        val pkg=key.substringBefore('/')
        // Preserve existing literal lookup, then allow accent-insensitive multi-term matches.
        // No fuzzy matches or non-app actions are introduced in the drawer.
        if(q.isEmpty()||label.contains(q,ignoreCase=true)||original.contains(q,ignoreCase=true)||pkg.contains(q,ignoreCase=true))return true
        val terms=UniversalSearch.normalize(q).split(' ').filter{it.isNotBlank()}
        if(terms.isEmpty())return false
        val fields=listOf(label,original,pkg).map(UniversalSearch::normalize)
        return terms.all{term->fields.any{it.contains(term)}}
    }
    fun favorites(raw:String):List<String> = raw.lineSequence().filter{it.length in 1..300&&it.contains('/')}.distinct().take(FAVORITES_LIMIT).toList()
    fun toggle(items:List<String>,key:String)=Workspace.toggle(items,key,FAVORITES_LIMIT)
    val sortLabels=linkedMapOf("ascending" to "A–Z","descending" to "Z–A","frequent" to "Most used","recent" to "Most recent")
    fun usesHistory(mode:String?)=mode=="frequent"||mode=="recent"
    fun effectiveSort(mode:String?,historyEnabled:Boolean)=mode?.takeIf{it in sortLabels&&(!usesHistory(it)||historyEnabled)}?:"ascending"
    fun orderBy(keys:List<String>,favorites:Set<String>,favoritesOnly:Boolean,mode:String,records:Map<String,UsageRank.Record>):List<String>{
        val visible=order(keys,favorites,favoritesOnly,mode=="descending")
        return if(usesHistory(mode))UsageRank.rank(visible,records,mode) else visible
    }
    fun order(keys:List<String>,favorites:Set<String>,favoritesOnly:Boolean,descending:Boolean):List<String> {
        val visible=keys.distinct().filter{!favoritesOnly||it in favorites}
        return if(descending)visible.asReversed() else visible
    }
}
