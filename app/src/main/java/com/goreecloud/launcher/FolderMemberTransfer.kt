package com.goreecloud.launcher

/** A bounded, side-effect-free membership move. Existing order and unrelated copies are preserved. */
internal object FolderMemberTransfer {
    data class Plan(val source:List<String>,val destination:List<String>)

    fun plan(key:String,sourceId:String,targetId:String,source:List<String>,destination:List<String>):Plan? {
        if(key.isBlank()||key.startsWith("profile:")||'/' !in key||
            !sourceId.startsWith("folder:")||!targetId.startsWith("folder:")||sourceId==targetId||
            source.isEmpty()||source.size>40||destination.isEmpty()||destination.size>=40||
            source.distinct().size!=source.size||destination.distinct().size!=destination.size||
            key !in source||key in destination)return null
        return Plan(source-key,destination+key)
    }
}
