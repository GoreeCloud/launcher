package com.goreecloud.launcher

/** Page indices and all page-owned data move together. No widget ID is recreated. */
internal object PageOrder {
    fun move(count:Int,from:Int,to:Int):List<Int> {
        val original=(0 until count).toList()
        return if(from in original.indices && to in original.indices) original.toMutableList().apply{add(to,removeAt(from))} else original
    }
    fun delete(count:Int,index:Int):List<Int> = (0 until count).filter{count<=1||it!=index}
    /** Add only absent neighbors; no existing page is discarded, even when populated. */
    fun withNeighbors(count:Int,index:Int):List<Int>? {
        if(count !in 1..Workspace.MAX_PAGES||index !in 0 until count)return null
        val left=index==0
        val right=index==count-1
        if((!left&&!right)||count+(if(left)1 else 0)+(if(right)1 else 0)>Workspace.MAX_PAGES)return null
        return buildList{
            if(left)add(-1)
            addAll(0 until count)
            if(right)add(-1)
        }
    }
    fun keys(page:Int):List<String> = listOf(Workspace.pageKey(page),WorkspaceSlots.key(page),"widget_bottom_$page",HomePageSettings.nameKey(page))+ (0 until WidgetSlots.CAPACITY).flatMap{
        listOf(WidgetSlots.idKey(page,it),WidgetSlots.heightKey(page,it),WidgetSlots.cellKey(page,it))
    }
    fun remap(prefs:Map<String,*>,order:List<Int>):Map<String,Any> {
        val out=linkedMapOf<String,Any>()
        order.forEachIndexed{dest,src->
            if(src==-1)out[Workspace.pageKey(dest)]=""
            else keys(src).zip(keys(dest)).forEach{(old,new)->prefs[old]?.let{out[new]=it}}
        }
        for(key in listOf(HomePageSettings.DEFAULT_KEY,HomePageSettings.PRIMARY_KEY))if(prefs.containsKey(key)){
            val previous=prefs[key] as? Int ?: 0
            out[key]=order.indexOf(previous).coerceAtLeast(0)
        }
        out.putAll(HomeCompanions.remapPlacements(prefs,order,out[HomePageSettings.PRIMARY_KEY] as? Int?:0))
        out["page_count"]=order.size
        return out
    }
}
