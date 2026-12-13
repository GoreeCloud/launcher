package com.goreecloud.launcher

/** Only explicit, successful launches through this launcher; no system-wide usage permission. */
internal object UsageRank {
    const val MAX_RECORDS=500
    val modes=setOf("manual","frequent","recent")
    data class Record(val count:Int,val last:Long)
    fun rank(eligible:List<String>,records:Map<String,Record>,mode:String):List<String> {
        val order=eligible.distinct()
        return when(mode){
            "frequent"->order.sortedWith(compareByDescending<String>{records[it]?.count?:0}.thenByDescending{records[it]?.last?:0L})
            "recent"->order.sortedByDescending{records[it]?.last?:0L}
            else->order
        }
    }
    /** Select from current eligible identities before taking capacity; removed or pinned apps never consume a slot. */
    fun recommendations(eligible:List<String>,excluded:Set<String>,records:Map<String,Record>,mode:String,capacity:Int):List<String> =
        rank(eligible.filterNot{it in excluded},records,mode).take(capacity.coerceAtLeast(0))
    fun next(records:Map<String,Record>,key:String,now:Long):Map<String,Record>{
        val copy=records.toMutableMap()
        val old=copy[key]
        // Recency follows launch order even when the wall clock repeats or moves backward.
        val latest=records.values.maxOfOrNull{it.last}?:0L
        val stamp=maxOf(now.coerceAtLeast(1),latest.coerceAtMost(Long.MAX_VALUE-1)+1)
        copy[key]=Record(((old?.count?:0).coerceIn(0,999999)+1),stamp)
        return copy.entries.sortedByDescending{it.value.last}.take(MAX_RECORDS).associate{it.key to it.value}
    }
    fun encode(records:Map<String,Record>)=records.entries.joinToString("\n"){(key,value)->"$key\t${value.count}\t${value.last}"}
    fun decode(raw:String):Map<String,Record> = raw.lineSequence().take(MAX_RECORDS).mapNotNull{line->
        val p=line.split('\t');val count=p.getOrNull(1)?.toIntOrNull();val last=p.getOrNull(2)?.toLongOrNull()
        if(p.size==3&&p[0].length<=300&&p[0].contains('/')&&count!=null&&count in 1..1000000&&last!=null&&last>=0)p[0] to Record(count,last) else null
    }.toMap()
}
