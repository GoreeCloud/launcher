package com.goreecloud.launcher

/** Virtual scroll positions never become persistent workspace indices. */
internal object LoopingHomePages {
    private const val CYCLES=4096
    fun slots(count:Int)=if(count<=1)1 else count*CYCLES
    fun logical(count:Int,virtual:Int)=Math.floorMod(virtual,count.coerceAtLeast(1))
    fun center(count:Int,index:Int)=if(count<=1)0 else count*(CYCLES/2)+logical(count,index)
    fun needsRecenter(count:Int,virtual:Int)=count>1&&(virtual<count*2||virtual>=slots(count)-count*2)
    fun nearest(count:Int,virtual:Int,index:Int):Int {
        if(count<=1)return 0
        val forward=Math.floorMod(logical(count,index)-logical(count,virtual),count)
        val backward=forward-count
        val preferred=if(forward<=-backward)forward else backward
        val alternative=if(preferred==forward)backward else forward
        return (virtual+preferred).takeIf{it in 0 until slots(count)}
            ?: (virtual+alternative).takeIf{it in 0 until slots(count)}
            ?:center(count,index)
    }
}
