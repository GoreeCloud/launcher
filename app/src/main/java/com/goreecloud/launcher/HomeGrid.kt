package com.goreecloud.launcher

/** One Home page as a fixed grid shared by shortcuts, folders, default items and widgets.
 * Every edit moves only the item the person moved. Nothing is dropped: when a page is full,
 * extra rows are added for display and the page scrolls. */
internal object HomeGrid {
    data class Span(val row:Int,val col:Int,val w:Int=1,val h:Int=1){
        fun covers(r:Int,c:Int)=r in row until row+h&&c in col until col+w
        fun encode()="$row,$col,$w,$h"
    }
    enum class Near{TOP,BOTTOM,ABOVE_APPS}
    /** [saved] is a chosen position; otherwise [w], [h] and [near] describe the starting one. */
    data class Block(val key:String,val saved:Span?,val w:Int,val h:Int,val near:Near,val col:Int=0)
    /** [cells] are shortcut positions; block rows count from the top of the page, including [lead] display rows. */
    data class Page(val columns:Int,val cells:List<String?>,val blocks:Map<String,Span>,val lead:Int=0,val tail:Int=0){
        val cellRows:Int get()=cells.size/columns
        val totalRows:Int get()=(lead+cellRows+tail).coerceAtLeast(1)
        fun row(index:Int)=lead+index/columns
        /** Lines at the top that hold only widgets, not shortcuts or folders. The free space below them never cuts through a widget, which would stretch it. */
        val topBlockRows:Int get(){
            val widgets=blocks.filterKeys{it !in HomeCompanions.folderKeys}.values
            var split=(0 until totalRows).takeWhile{r->widgets.any{r>=it.row&&r<it.row+it.h}&&blocks.values.none{it !in widgets&&r>=it.row&&r<it.row+it.h}&&cells.indices.none{cells[it]!=null&&row(it)==r}}.size
            while(true)split=blocks.values.filter{it.row<split&&it.row+it.h>split}.minOfOrNull{it.row}?:return split
        }
        /** Closest shortcut position to a display row. */
        fun index(row:Int,col:Int)=(row-lead).coerceIn(0,(cellRows-1).coerceAtLeast(0))*columns+col.coerceIn(0,columns-1)
        val blocked:Set<Int> get()=cells.indices.filter{i->blocks.values.any{it.covers(row(i),i%columns)}}.toSet()
        /** Positions that can be written back; rows added only for display cannot. */
        val positions:Map<String,Span> get()=blocks.mapValues{(_,s)->s.copy(row=s.row-lead)}.filterValues{it.row>=0&&it.row+it.h<=cellRows}
    }
    fun parse(raw:String?):Span?{
        val v=raw?.takeIf{it.length<=16}?.split(',')?.map{it.toIntOrNull()?:return null}?:return null
        if(v.size!=4||v[0] !in 0..63||v[1] !in 0 until HomeDefaults.columnRange.last||v[2] !in 1..HomeDefaults.columnRange.last||v[3] !in 1..HomeDefaults.rowRange.last)return null
        return Span(v[0],v[1],v[2],v[3])
    }
    /** Rows an earlier fixed-height widget needs in the grid. */
    fun rowsFor(heightDp:Int)=((heightDp.coerceIn(80,240)+95)/96)

    private class Room(val rows:Int,val columns:Int){
        val used=Array(rows){BooleanArray(columns)}
        fun take(s:Span){for(r in s.row until s.row+s.h)for(c in s.col until s.col+s.w)if(r in 0 until rows&&c in 0 until columns)used[r][c]=true}
        fun fits(s:Span)=s.row>=0&&s.col>=0&&s.row+s.h<=rows&&s.col+s.w<=columns&&
            (s.row until s.row+s.h).all{r->(s.col until s.col+s.w).none{c->used[r][c]}}
        fun nearest(want:Span):Span?{
            var best:Span?=null;var score=Int.MAX_VALUE
            for(r in 0..rows-want.h)for(c in 0..columns-want.w){
                val s=want.copy(row=r,col=c)
                val d=(r-want.row)*(r-want.row)+(c-want.col)*(c-want.col)
                if(d<score&&fits(s)){best=s;score=d}
            }
            return best
        }
    }
    private fun room(page:Page,ignore:String?=null)=Room(page.cellRows,page.columns).apply{
        page.cells.forEachIndexed{i,k->if(k!=null&&k!=ignore)take(Span(i/columns,i%columns))}
        page.blocks.forEach{(k,s)->if(k!=ignore)take(s.copy(row=s.row-page.lead))}
    }
    fun arrange(columns:Int,cells:List<String?>,blocks:List<Block>):Page{
        val rows=cells.size/columns
        val room=Room(rows,columns)
        cells.forEachIndexed{i,k->if(k!=null)room.take(Span(i/columns,i%columns))}
        val firstApp=cells.indexOfFirst{it!=null}.let{if(it<0)rows else it/columns}
        val placed=linkedMapOf<String,Span>()
        val above=mutableListOf<Pair<Block,Span>>();val below=mutableListOf<Pair<Block,Span>>()
        for(b in blocks.sortedBy{it.saved==null}){
            val w=(b.saved?.w?:b.w).coerceIn(1,columns);val h=(b.saved?.h?:b.h).coerceIn(1,rows.coerceAtLeast(1))
            val want=b.saved?.copy(w=w,h=h)?:Span(when(b.near){Near.TOP->0;Near.BOTTOM->rows-h;Near.ABOVE_APPS->(firstApp-h).coerceAtLeast(0)},b.col.coerceIn(0,columns-w),w,h)
            val spot=room.nearest(want)
            if(spot!=null){room.take(spot);placed[b.key]=spot}
            else (if(b.near==Near.BOTTOM)below else above)+=b to want
        }
        val lead=above.sumOf{it.second.h}
        val out=placed.mapValuesTo(linkedMapOf()){(_,s)->s.copy(row=s.row+lead)}
        var next=0
        for((b,s) in above){out[b.key]=s.copy(row=next,col=s.col.coerceIn(0,columns-s.w));next+=s.h}
        next=lead+rows
        for((b,s) in below){out[b.key]=s.copy(row=next,col=s.col.coerceIn(0,columns-s.w));next+=s.h}
        return Page(columns,cells,out,lead,below.sumOf{it.second.h})
    }
    /** Where a shortcut released over [index] lands. Swapping is only for items already on this page. */
    fun landApp(page:Page,key:String,index:Int,swap:Boolean,unseen:Set<String> = emptySet()):Int?{
        if(index !in page.cells.indices)return null
        val blocked=page.blocked
        val occupant=page.cells[index]
        if(index !in blocked&&(occupant==null||occupant==key||occupant in unseen||(swap&&key in page.cells)))return index
        return room(page,key).nearest(Span(index/page.columns,index%page.columns))?.let{it.row*page.columns+it.col}
    }
    fun placeApp(page:Page,key:String,index:Int,swap:Boolean,unseen:Set<String> = emptySet()):List<String?>?{
        if(key.isBlank())return null
        val at=landApp(page,key,index,swap,unseen)?:return null
        val old=page.cells.indexOf(key)
        if(old<0&&page.cells.count{it!=null}>=Workspace.MAX_TILES)return null
        val next=page.cells.toMutableList()
        val occupant=next[at]
        if(old>=0)next[old]=null
        next[at]=key
        if(occupant!=null&&occupant!=key){
            // A swap returns to the vacated position; an item that is not drawn moves aside.
            val spot=if(old>=0)old else room(page.copy(cells=next)).nearest(Span(at/page.columns,at%page.columns))?.let{it.row*page.columns+it.col}?:return null
            next[spot]=occupant
        }
        return next
    }
    /** Closest free position for a block; the result uses saved coordinates. */
    fun landBlock(page:Page,key:String?,w:Int,h:Int,row:Int,col:Int):Span?{
        val width=w.coerceIn(1,page.columns)
        if(h>page.cellRows)return null
        return room(page,key).nearest(Span((row-page.lead).coerceIn(0,page.cellRows-h),col.coerceIn(0,page.columns-width),width,h))
    }
    /** Exact one-step move or resize for controls that do not use dragging. */
    fun shift(page:Page,key:String,rows:Int,columns:Int):Span?{
        val s=page.positions[key]?:return null
        return s.copy(row=s.row+rows,col=s.col+columns).takeIf{room(page,key).fits(it)}
    }
    fun resize(page:Page,key:String,width:Int,height:Int):Span?{
        val s=page.positions[key]?:return null
        val w=s.w+width;val h=s.h+height
        if(w !in 1..page.columns||h !in 1..page.cellRows||h>HomeDefaults.rowRange.last)return null
        val room=room(page,key)
        // Grow toward the end first, then toward the start, without moving anything else.
        return listOf(s.copy(w=w,h=h),s.copy(row=s.row-height.coerceAtLeast(0),col=s.col-width.coerceAtLeast(0),w=w,h=h)).firstOrNull(room::fits)
    }
    /** Automatic shortcuts flow around chosen block positions, keeping their usual bottom rows. */
    fun flow(tiles:List<String>,cells:List<String?>,columns:Int,saved:List<Span>):List<String?>{
        fun blocked(i:Int)=saved.any{it.covers(i/columns,i%columns)}
        if(cells.indices.none{cells[it]!=null&&blocked(it)})return cells
        val free=cells.indices.filterNot(::blocked)
        if(free.size<tiles.size)return cells
        val next=MutableList<String?>(cells.size){null}
        free.takeLast(tiles.size).forEachIndexed{i,cell->next[cell]=tiles[i]}
        return next
    }
    /** Keep rows and columns when the grid size changes; only items that no longer fit move. */
    fun regrid(cells:List<String?>,columns:Int,rows:Int,newColumns:Int):List<String?>{
        val size=WorkspaceSlots.capacity(rows,newColumns,cells.count{it!=null})
        val next=MutableList<String?>(size){null}
        val waiting=mutableListOf<Pair<String,Span>>()
        cells.forEachIndexed{i,k->if(k!=null){
            val r=i/columns;val c=i%columns
            if(c<newColumns&&r*newColumns+c<size)next[r*newColumns+c]=k else waiting+=k to Span(r,c)
        }}
        for((k,s) in waiting)room(Page(newColumns,next,emptyMap())).nearest(s)?.let{next[it.row*newColumns+it.col]=k}
        return next
    }
}
