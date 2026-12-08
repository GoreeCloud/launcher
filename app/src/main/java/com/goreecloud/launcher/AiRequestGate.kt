package com.goreecloud.launcher

/** Main-thread, session-local response admission. Invalidation never initiates another paid request. */
internal class AiRequestGate {
    private var generation=0L
    private var active:Long?=null
    fun begin():Long? {
        if(active!=null)return null
        check(generation<Long.MAX_VALUE)
        generation++
        active=generation
        return generation
    }
    fun invalidate(){
        check(generation<Long.MAX_VALUE)
        generation++
    }
    /** Always release the matching in-flight slot; deliver only if its generation is current. */
    fun complete(ticket:Long):Boolean {
        if(active!=ticket)return false
        active=null
        return generation==ticket
    }
}
