package com.goreecloud.launcher

/** Page indices and all page-owned data move together. No widget ID is recreated. */
internal object PageOrder {
    fun move(count:Int,from:Int,to:Int):List<Int> {
        val original=(0 until count).toList()
        return if(from in original.indices && to in original.indices) original.toMutableList().apply{add(to,removeAt(from))} else original
    }
    fun delete(count:Int,index:Int):List<Int> = (0 until count).filter{count<=1||it!=index}
    fun keys(page:Int):List<String> = listOf(Workspace.pageKey(page),WorkspaceSlots.key(page),"widget_bottom_$page",HomePageSettings.nameKey(page))+ (0 until WidgetSlots.CAPACITY).flatMap{
        listOf(WidgetSlots.idKey(page,it),WidgetSlots.heightKey(page,it))
    }
    fun remap(prefs:Map<String,*>,order:List<Int>):Map<String,Any> {
        val out=linkedMapOf<String,Any>()
        order.forEachIndexed{dest,src->keys(src).zip(keys(dest)).forEach{(old,new)->prefs[old]?.let{out[new]=it}}}
        if(prefs.containsKey(HomePageSettings.DEFAULT_KEY)){
            val previous=prefs[HomePageSettings.DEFAULT_KEY] as? Int ?: 0
            out[HomePageSettings.DEFAULT_KEY]=order.indexOf(previous).coerceAtLeast(0)
        }
        out["page_count"]=order.size
        return out
    }
}
