package com.goreecloud.launcher

import java.util.ArrayDeque
import java.util.Locale

/** Bounded metadata-only traversal. Document IDs are opaque, never filesystem paths. */
internal object LocalFileScan {
    const val MAX_ROWS=512
    const val MAX_DIRS=64
    const val MAX_DEPTH=6
    const val MAX_HITS=20
    const val DIRECTORY="vnd.android.document/directory"
    data class Node(val id:String,val name:String,val mime:String)
    data class Page(val nodes:List<Node>,val more:Boolean=false)
    data class Result(val hits:List<Node>,val limited:Boolean)
    private fun safe(value:String,max:Int)=value.isNotBlank()&&value.length<=max&&
        value.none{Character.isISOControl(it)||Character.getType(it)==Character.FORMAT.toInt()}
    fun validQuery(query:String)=query.trim().length in 2..160&&safe(query,160)
    fun validId(id:String)=safe(id,1024)
    fun scan(root:String,query:String,check:()->Unit={},children:(String,Int)->Page):Result{
        if(!validId(root)||!validQuery(query))return Result(emptyList(),false)
        val q=query.trim().lowercase(Locale.ROOT)
        val pending=ArrayDeque<Pair<String,Int>>()
        pending.add(root to 0)
        val seen=mutableSetOf(root)
        val hits=mutableListOf<Node>()
        var rows=0
        var dirs=0
        var limited=false
        while(pending.isNotEmpty()){
            check()
            if(rows>=MAX_ROWS||dirs>=MAX_DIRS){limited=true;break}
            val (parent,depth)=pending.removeFirst()
            val remaining=MAX_ROWS-rows
            val page=children(parent,remaining)
            dirs++
            if(page.more||page.nodes.size>remaining)limited=true
            for(n in page.nodes.take(remaining)){
                check()
                rows++
                if(!validId(n.id)||!seen.add(n.id))continue
                if(n.mime==DIRECTORY){
                    if(depth<MAX_DEPTH&&pending.size<MAX_DIRS)pending.add(n.id to depth+1)
                    else limited=true
                }else if(safe(n.name,160)&&safe(n.mime,128)&&n.name.lowercase(Locale.ROOT).contains(q)){
                    hits.add(n)
                }
            }
        }
        val ordered=hits.sortedWith(compareBy<Node>{
            val name=it.name.lowercase(Locale.ROOT)
            when {name==q->0;name.startsWith(q)->1;else->2}
        }.thenBy{it.name.lowercase(Locale.ROOT)}.thenBy{it.id})
        return Result(ordered.take(MAX_HITS),limited||ordered.size>MAX_HITS)
    }
}
