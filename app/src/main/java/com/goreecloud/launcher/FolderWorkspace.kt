package com.goreecloud.launcher

/** Plans extraction without displacing shortcuts, mutating preferences or dropping membership. */
internal object FolderWorkspace {
    data class Extraction(
        val source:List<String?>,
        val destination:List<String?>,
        val members:List<String>
    )
    fun extract(
        source:List<String?>, destination:List<String?>, samePage:Boolean,
        folder:String, members:List<String>, member:String, preferredSlot:Int?=null
    ):Extraction? {
        if(!folder.startsWith("folder:")||source.count{it==folder}!=1||
            member.isBlank()||member.startsWith("folder:")||member.startsWith("profile:")||
            '/' !in member||member !in members||members.distinct().size!=members.size||
            (samePage&&source!=destination)||(!samePage&&folder in destination))return null
        val folderSlot=source.indexOf(folder)
        val remaining=members-member
        val from=if(remaining.isEmpty())WorkspaceSlots.remove(source,folder) else source
        val target=if(samePage)from else destination
        // A direct drop is exact: reject occupied cells, invalid indices and duplicate positions.
        if(preferredSlot!=null){
            if(preferredSlot !in target.indices)return null
            val occupant=target[preferredSlot]
            if(occupant!=null&&occupant!=member)return null
            if(member in target&&occupant!=member)return null
        }
        val to=if(member in target)target else {
            val slot=preferredSlot?:if(samePage&&remaining.isEmpty())folderSlot else
                target.indices.filter{target[it]==null}.minByOrNull{
                    if(samePage)kotlin.math.abs(it-folderSlot) else it
                }?:return null
            WorkspaceSlots.place(target,member,slot)?:return null
        }
        return Extraction(if(samePage)to else from,to,remaining)
    }
}
