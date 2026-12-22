package com.goreecloud.launcher

/** Sparse grid positions, separate from the original portable shortcut membership list. */
internal object WorkspaceSlots {
    fun key(page:Int)="home_slots_$page"
    fun capacity(rows:Int,columns:Int,count:Int):Int {
        val cols=columns.coerceIn(HomeDefaults.columnRange)
        return maxOf(rows.coerceIn(HomeDefaults.rowRange)*cols,((count.coerceIn(0,Workspace.MAX_TILES)+cols-1)/cols)*cols)
    }
    fun indices(raw:String,count:Int):List<Int>? {
        if(raw.isBlank())return if(count==0)emptyList()else null
        val values=raw.split(',').map{it.toIntOrNull()?:return null}
        return values.takeIf{it.size==count&&it.distinct().size==it.size&&it.all{n->n in 0 until (Workspace.MAX_TILES+HomeDefaults.columnRange.last-1)}}
    }
    fun arrange(tiles:List<String>,raw:String,rows:Int,columns:Int):List<String?> {
        val cols=columns.coerceIn(HomeDefaults.columnRange)
        val size=capacity(rows,cols,tiles.size)
        val result=MutableList<String?>(size){null}
        val saved=indices(raw,tiles.size)?.takeIf{it.all{n->n<size}}
        val start=(size-((tiles.size+cols-1)/cols)*cols).coerceAtLeast(0)
        tiles.forEachIndexed{i,t->result[saved?.get(i)?:start+i]=t}
        return result
    }
    fun encode(cells:List<String?>)=cells.mapIndexedNotNull{i,t->if(t!=null)i else null}.joinToString(",")
    fun place(cells:List<String?>,key:String,index:Int):List<String?>? {
        if(index !in cells.indices||key.isBlank())return null
        val next=cells.toMutableList()
        val old=cells.indexOf(key)
        if(old<0&&cells.count{it!=null}>=Workspace.MAX_TILES)return null
        if(old==index)return cells
        val occupant=cells[index]
        if(old>=0){
            next[old]=occupant
        }else if(occupant!=null){
            val free=cells.indices.filter{cells[it]==null}.minByOrNull{kotlin.math.abs(it-index)}?:return null
            next[free]=occupant
        }
        next[index]=key
        return next
    }
    /** Next open position beside existing content, not the far top corner of the page. */
    fun open(cells:List<String?>,columns:Int):Int {
        val cols=columns.coerceIn(HomeDefaults.columnRange)
        val first=cells.indexOfFirst{it!=null}
        if(first<0)return if(cells.isEmpty())-1 else 0
        val start=first/cols*cols
        return (start until cells.size).firstOrNull{cells[it]==null}?:if(start>=cols)start-cols else -1
    }
    fun remove(cells:List<String?>,key:String)=cells.map{if(it==key)null else it}
}
