package com.goreecloud.launcher

import androidx.compose.ui.graphics.ImageBitmap

/** What the Work home can say from this device alone: how many notifications wait in which app, never what they contain. */
internal object WorkBrief {
    const val SHOWN=4
    data class Waiting(val key:String,val count:Int)
    /** One entry per app, with the most waiting first. */
    fun waiting(counts:Map<String,Int>,serial:Long,keys:List<String>):List<Waiting> =keys
        .filter{WorkSpace.owns(it,serial)}.distinctBy{SearchDiscovery.component(it).substringBefore('/')}
        .mapNotNull{key->counts[BadgeCounts.key(SearchDiscovery.component(key).substringBefore('/'),serial)]?.takeIf{it>0}?.let{Waiting(key,it)}}
        .sortedByDescending{it.count}
    /** Work apps that were opened last. Only launches from this launcher are known. */
    fun recent(records:Map<String,UsageRank.Record>,keys:List<String>):List<String> =
        UsageRank.recommendations(keys.filter{it in records},emptySet(),records,"recent",SHOWN)
    /** Fills the free places with other Work apps, so the widget is useful from the first day. */
    fun fill(recent:List<String>,keys:List<String>)=(recent+keys).distinct().take(SHOWN)
    /** Apps with notifications first, then others, so the row has no empty places. */
    fun row(waiting:List<Waiting>,others:List<String>)=(waiting+others.filter{key->waiting.none{it.key==key}}.map{Waiting(it,0)}).take(SHOWN)
    fun headline(access:Boolean,waiting:List<Waiting>):String{
        if(!access)return "Notification counts are off"
        val total=waiting.sumOf{it.count}
        return if(total==0)"Nothing is waiting" else "$total ${if(total==1)"notification" else "notifications"} in ${waiting.size} ${if(waiting.size==1)"app" else "apps"}"
    }
}
internal data class BriefApp(val key:String,val label:String,val icon:ImageBitmap?,val count:Int)
