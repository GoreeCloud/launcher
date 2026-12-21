package com.goreecloud.launcher

/** A bounded, side-effect-free membership move. Existing order and unrelated copies are preserved. */
internal object FolderMemberTransfer {
    data class Plan(val source:List<String>,val destination:List<String>)
    data class Candidate(val target:FolderDropGate.Target,val members:List<String>)

    fun eligibleTargets(key:String,sourceId:String,source:List<String>,candidates:List<Candidate>):List<FolderDropGate.Target>{
        val counts=candidates.groupingBy{it.target.key}.eachCount()
        return candidates.filter{candidate->
            val target=candidate.target
            target.kind==FolderDropGate.Kind.FOLDER&&target.page>=0&&target.slot>=0&&counts[target.key]==1&&
                plan(key,sourceId,target.key,source,candidate.members)!=null
        }.map{it.target}
    }

    fun plan(key:String,sourceId:String,targetId:String,source:List<String>,destination:List<String>):Plan? {
        if(key.isBlank()||key.startsWith("profile:")||'/' !in key||
            !sourceId.startsWith("folder:")||!targetId.startsWith("folder:")||sourceId==targetId||
            source.isEmpty()||source.size>40||destination.isEmpty()||destination.size>=40||
            source.distinct().size!=source.size||destination.distinct().size!=destination.size||
            key !in source||key in destination)return null
        return Plan(source-key,destination+key)
    }
}
