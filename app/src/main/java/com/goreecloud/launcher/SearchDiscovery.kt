package com.goreecloud.launcher

/** Search identities are local to a device; portable workspace keys remain unchanged. */
internal object SearchDiscovery {
    val tabs=listOf("Frequent","Recent","New/Updated")
    const val HISTORY_KEY="search_launch_history"
    const val HISTORY_ENABLED="search_history_enabled"
    const val SUGGESTION_ROWS=2
    const val MAX_SUGGESTIONS=12
    fun suggestionLimit(columns:Int)=columns.coerceIn(1,6)*SUGGESTION_ROWS
    const val WORK="Work"
    const val STANDARD="Standard"
    const val OTHER="Other profile"
    const val MANAGED_TYPE="android.os.usertype.profile.MANAGED"
    data class Entry(val key:String,val component:String,val profile:String,val changed:Long)
    fun profileKey(component:String,serial:Long) = "profile:$serial:$component"
    fun component(key:String)=if(key.startsWith("profile:"))key.split(':',limit=3).getOrNull(2).orEmpty() else key
    fun serial(key:String)=if(key.startsWith("profile:"))key.split(':',limit=3).getOrNull(1)?.toLongOrNull()?.takeIf{it>=0} else null
    fun otherProfileLabel(type:String?,modern:Boolean):String? = when {
        type==MANAGED_TYPE -> WORK
        modern&&type=="android.os.usertype.profile.CLONE" -> OTHER
        modern -> null
        else -> OTHER
    }
    fun visible(entries:List<Entry>,hidden:Set<String>):List<Entry>{
        val packages=hidden.map{component(it).substringBefore('/')}.toSet()
        return entries.filter{it.component !in hidden&&it.key !in hidden&&
            (it.key==it.component||it.component.substringBefore('/') !in packages)}.distinctBy{it.key}
    }
    fun suggestions(entries:List<Entry>,history:Map<String,UsageRank.Record>,tab:String):List<String>{
        val keys=entries.map{it.key}.distinct()
        return when(tab){
            "Frequent" -> UsageRank.rank(keys.filter{(history[it]?.count?:0)>0},history,"frequent")
            "Recent" -> UsageRank.rank(keys.filter{(history[it]?.last?:0)>0},history,"recent")
            "New/Updated" -> entries.filter{it.changed>0}.distinctBy{it.key}.sortedByDescending{it.changed}.map{it.key}
            else -> emptyList()
        }.take(MAX_SUGGESTIONS)
    }
}
