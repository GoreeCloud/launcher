package com.goreecloud.launcher
internal enum class BadgeStyle(val stored:String){
    COUNT("count"),DOT("dot"),OFF("off");
    companion object{
        const val KEY="notification_badge_style"
        fun resolve(enabled:Boolean,stored:String?):BadgeStyle=if(!enabled)OFF else when(stored){
            "dot"->DOT;"off"->OFF;else->COUNT
        }
    }
    fun visible(count:Int)=this!=OFF&&count>0
}
