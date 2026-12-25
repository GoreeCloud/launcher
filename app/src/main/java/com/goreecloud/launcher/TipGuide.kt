package com.goreecloud.launcher

/** Which tips exist, in which order they come, and which are still waiting. Kept on this phone only and never part of a layout file. */
internal enum class Tip(val id:String){
    APPS("apps"),SEARCH("search"),ICON("icon"),EDIT("edit"),WORK("work"),FOLDER("folder")
}
internal object TipGuide {
    const val WAITING="tips_waiting"
    const val ENABLED="tips_enabled"
    /** The small hint inside Universal Search was seen. */
    const val SEARCH_SEEN="tip_search_seen"
    /** The series after setup. A gesture that the person set to something else has no tip. */
    fun series(up:String,down:String)=buildList{if(up=="drawer")add(Tip.APPS);if(down=="search")add(Tip.SEARCH);add(Tip.ICON);add(Tip.EDIT)}
    fun encode(tips:List<Tip>)=tips.joinToString(","){it.id}
    fun decode(raw:String?)=raw.orEmpty().split(',').mapNotNull{id->Tip.entries.firstOrNull{it.id==id}}.distinct()
    fun without(raw:String?,tip:Tip)=encode(decode(raw)-tip)
    fun with(raw:String?,tip:Tip)=encode((decode(raw)+tip).distinct())
    /** What the current screen can show. [icons] tells whether a real icon can be pointed at. */
    data class Place(val up:String,val down:String,val icons:Boolean,val locked:Boolean,val twoHomes:Boolean,val onWork:Boolean)
    fun possible(tip:Tip,at:Place)=when(tip){
        Tip.APPS->at.up=="drawer"&&!at.onWork
        Tip.SEARCH->at.down=="search"&&!at.onWork
        Tip.ICON->at.icons&&!at.onWork
        Tip.EDIT->!at.locked&&!at.onWork
        Tip.WORK->at.twoHomes&&!at.onWork
        Tip.FOLDER->at.icons&&!at.onWork
    }
    fun next(raw:String?,enabled:Boolean,at:Place)=if(!enabled)null else decode(raw).firstOrNull{possible(it,at)}
    /** Position and length for the dots; null for a tip that stands alone. */
    fun step(tip:Tip,at:Place):Pair<Int,Int>?=series(at.up,at.down).let{all->all.indexOf(tip).takeIf{it>=0}?.let{it to all.size}}
}
