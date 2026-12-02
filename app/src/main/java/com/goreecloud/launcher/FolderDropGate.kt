package com.goreecloud.launcher
/** Deliberate centered hover; no workspace mutation here. */
internal class FolderDropGate(private val dwellMs:Long=550L){
    init{require(dwellMs>0)}
    enum class Kind{APP,FOLDER}
    data class Target(val page:Int,val slot:Int,val key:String,val kind:Kind)
    data class Proposal(val source:String,val target:Target)
    private var source:String?=null
    private var target:Target?=null
    private var since=0L
    private var last=0L
    fun begin(key:String){cancel();if(key.isNotBlank()&&!key.startsWith("profile:")&&'/' in key)source=key}
    fun observe(hit:Target?,centered:Boolean,nowMs:Long):Boolean{
        val moving=source?:return false
        val valid=hit?.takeIf{centered&&nowMs>=0&&it.page>=0&&it.slot>=0&&it.key.isNotBlank()&&it.key!=moving&&!it.key.startsWith("profile:")&&(it.kind!=Kind.APP||'/' in it.key)}
        if(valid==null||nowMs<last){target=null;since=0;last=nowMs.coerceAtLeast(0);return false}
        if(target!=valid){target=valid;since=nowMs}
        last=nowMs;return nowMs-since>=dwellMs
    }
    fun release(hit:Target?,centered:Boolean,nowMs:Long):Proposal?{
        val proposal=if(observe(hit,centered,nowMs))source?.let{s->target?.let{Proposal(s,it)}}else null
        cancel();return proposal
    }
    fun cancel(){source=null;target=null;since=0;last=0}
}
