package com.goreecloud.launcher

/** Reconcile confirmed package removals, not catalog misses or profile suspension.
 * Keep portable recovery copies, security preferences and unrelated sparse positions intact. */
internal object RemovedApps {
    fun confirmed(replacing:Boolean,archiving:Boolean)=!replacing&&!archiving
    fun matches(key:String,packageName:String,serial:Long?):Boolean {
        if(packageName.isBlank()||SearchDiscovery.serial(key)!=serial)return false
        if(key.startsWith("profile:")&&!ProfileHomePins.valid(key))return false
        val component=SearchDiscovery.component(key)
        return '/' in component && component.substringBefore('/')==packageName
    }
    fun changes(snapshot:Map<String,*>,packageName:String,serial:Long?):Map<String,String>{
        val out=mutableMapOf<String,String>()
        fun removed(key:String)=matches(key,packageName,serial)
        for(page in 0 until Workspace.MAX_PAGES){
            val key=Workspace.pageKey(page)
            val old=Workspace.decode(snapshot[key] as? String ?: continue)
            val survivors=old.filterNot(::removed)
            if(old==survivors)continue
            out[key]=survivors.joinToString("\n")
            val slotKey=WorkspaceSlots.key(page)
            // Preserve the effective sparse positions, even if the stored index order
            // differs from visual order or an older grid needed implicit positions.
            val cells=WorkspaceSlots.arrange(old,snapshot[slotKey] as? String ?: "",snapshot["rows"] as? Int ?: HomeDefaults.ROWS,snapshot["columns"] as? Int ?: HomeDefaults.COLUMNS)
            val prior=old.map{cells.indexOf(it)}
            out[slotKey]=old.indices.filter{!removed(old[it])}.joinToString(","){prior[it].toString()}
        }
        for((key,value) in snapshot){
            if(value !is String)continue
            if(key=="dock"||key=="favorites"||key.startsWith("members_folder:")){
                val old=value.lineSequence().toList()
                val next=old.filterNot(::removed)
                if(old!=next)out[key]=next.joinToString("\n")
            }else if(key=="local_launch_history"||key==SearchDiscovery.HISTORY_KEY){
                val old=UsageRank.decode(value)
                val next=old.filterKeys{!removed(it)}
                if(old!=next)out[key]=UsageRank.encode(next)
            }
        }
        return out
    }
    /** An uncertain catalog miss must not erase a portable pin. Hide only its dead visual tile. */
    fun visibleCells(cells:List<String?>,catalogReady:Boolean,available:Set<String>):List<String?> =
        if(!catalogReady)cells else cells.map{key->key?.takeIf{it.startsWith("folder:")||ProfileHomePins.valid(it)||it in available}}
}
