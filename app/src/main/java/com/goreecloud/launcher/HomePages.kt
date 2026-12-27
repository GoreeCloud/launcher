package com.goreecloud.launcher

/** What stands on a Home page, read from saved settings alone, so that other screens can use the same rules as Home. */
internal object HomePages {
    fun columns(all:Map<String,*>)=(all["columns"] as? Int?:HomeDefaults.COLUMNS).coerceIn(HomeDefaults.columnRange)
    fun rows(all:Map<String,*>)=(all["rows"] as? Int?:HomeDefaults.ROWS).coerceIn(HomeDefaults.rowRange)
    fun widgetBlock(slot:Int)="widget:$slot"
    fun blockSlot(key:String)=key.takeIf{it.startsWith("widget:")}?.split(':')?.getOrNull(1)?.toIntOrNull()?.takeIf{it in 0 until WidgetSlots.CAPACITY}
    fun blockKey(page:Int,key:String)=blockSlot(key)?.let{WidgetSlots.cellKey(page,it)}?:HomeCompanions.cellKey(key)
    fun twoHomes(all:Map<String,*>)=all[WorkSpace.ACTIVE]==true
    fun isWork(all:Map<String,*>,page:Int)=twoHomes(all)&&page==WorkSpace.PAGE
    /** A page whose apps are chosen by use. Its saved list still holds what the person pinned. */
    fun ranked(all:Map<String,*>,page:Int):Boolean{
        val work=isWork(all,page)
        val mode=(all[if(work)WorkSpace.MODE else "home_mode"] as? String).takeIf{it in UsageRank.modes}?:if(work)"frequent" else "manual"
        return (work||page==HomeDefaults.primaryPage(all))&&mode!="manual"
    }
    /** Everything on a page besides shortcuts, in the order it claims a starting position. */
    fun blocks(all:Map<String,*>,page:Int):List<HomeGrid.Block>{
        val columns=columns(all)
        fun saved(key:String)=HomeGrid.parse(all[blockKey(page,key)] as? String)
        return buildList{
            if(HomeCompanions.enabled(all,HomeCompanions.GLANCE)&&HomeCompanions.page(all,HomeCompanions.GLANCE)==page)
                add(HomeGrid.Block(HomeCompanions.GLANCE,saved(HomeCompanions.GLANCE),columns,2,HomeGrid.Near.TOP))
            if(page==WorkSpace.PAGE)WorkSpace.widgets.filter{HomeCompanions.enabled(all,it)}.forEach{key->
                val (w,h,col)=when(key){WorkSpace.BRIEF->Triple(columns,2,0);WorkSpace.WAITING->Triple((columns-2).coerceAtLeast(2),1,0);else->Triple(2,1,columns-2)}
                add(HomeGrid.Block(key,saved(key),w,h,HomeGrid.Near.TOP,col))
            }
            for(slot in 0 until WidgetSlots.CAPACITY)if((all[WidgetSlots.idKey(page,slot)] as? Int?:-1)>=0){
                val bottom=WidgetSlots.bottom(slot,all["widget_bottom_$page"] as? Boolean?:false)
                add(HomeGrid.Block(widgetBlock(slot),saved(widgetBlock(slot)),columns,HomeGrid.rowsFor(all[WidgetSlots.heightKey(page,slot)] as? Int?:120),
                    if(bottom)HomeGrid.Near.BOTTOM else HomeGrid.Near.TOP))
            }
            HomeCompanions.folders(all,page).forEach{add(HomeGrid.Block(it,saved(it),1,1,HomeGrid.Near.ABOVE_APPS))}
        }
    }
    fun grid(all:Map<String,*>,page:Int):HomeGrid.Page{
        val tiles=Workspace.decode(all[Workspace.pageKey(page)] as? String?:"")
        return HomeGrid.arrange(columns(all),WorkspaceSlots.arrange(tiles,all[WorkspaceSlots.key(page)] as? String?:"",rows(all),columns(all)),blocks(all,page))
    }
    /**
     * Work homes from before the three widgets had one card. The new ones join only where they fit without moving anything;
     * the result names those that stay off. Someone who hid the card does not get them either.
     */
    fun withoutRoom(all:Map<String,*>):List<String>{
        val added=listOf(WorkSpace.WAITING,WorkSpace.SWITCH)
        if(!twoHomes(all))return emptyList()
        if(!HomeCompanions.enabled(all,WorkSpace.BRIEF))return added
        var now=all+added.associateWith{false};val before=grid(now,WorkSpace.PAGE)
        return added.filter{key->
            val next=now+(key to true);val page=grid(next,WorkSpace.PAGE)
            val fits=page.lead==before.lead&&page.tail==before.tail&&before.positions.all{(k,span)->page.positions[k]==span}
            if(fits)now=next
            !fits
        }
    }
    /** What to save so that [key] stands on the first free place of a page and nothing else moves. Null when the page is full. */
    fun add(all:Map<String,*>,page:Int,key:String):Map<String,String>?{
        val tiles=Workspace.decode(all[Workspace.pageKey(page)] as? String?:"")
        if(key in tiles)return emptyMap()
        if(tiles.size>=Workspace.MAX_TILES)return null
        val columns=columns(all)
        val cells=WorkspaceSlots.arrange(tiles,all[WorkspaceSlots.key(page)] as? String?:"",rows(all),columns)
        val grid=HomeGrid.arrange(columns,cells,blocks(all,page))
        val next=tiles+key
        val places=WorkspaceSlots.retain(cells,next,columns,grid.blocked)?:return null
        return buildMap{
            put(Workspace.pageKey(page),next.joinToString("\n"));put(WorkspaceSlots.key(page),places.joinToString(","))
            if(!ranked(all,page))grid.positions.forEach{(block,span)->put(blockKey(page,block),span.encode())}
        }
    }
    /** What to save so that [key] leaves a page and everything else keeps its place. */
    fun remove(all:Map<String,*>,page:Int,key:String):Map<String,String>{
        val tiles=Workspace.decode(all[Workspace.pageKey(page)] as? String?:"")
        if(key !in tiles)return emptyMap()
        val cells=WorkspaceSlots.arrange(tiles,all[WorkspaceSlots.key(page)] as? String?:"",rows(all),columns(all))
        val next=tiles-key
        return mapOf(Workspace.pageKey(page) to next.joinToString("\n"),WorkspaceSlots.key(page) to next.joinToString(","){cells.indexOf(it).toString()})
    }
}
