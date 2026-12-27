package com.goreecloud.launcher

import java.util.Calendar

/** What the Workday widget says: the next meeting with a countdown, or that nothing is due. Only words and numbers, so it can be tested without a screen. */
internal object WorkDay {
    /** [share] is the filled part of the ring from 0 to 1. */
    data class Ring(val share:Float,val value:String,val unit:String)
    /** [short] is the detail for a small widget. */
    data class Say(val label:String,val title:String,val detail:String,val ring:Ring?=null,val free:Boolean=false,val short:String=detail)
    /** Words that depend on the phone's language and clock. */
    interface Words{fun clock(at:Long):String;fun weekday(at:Long):String;fun days(from:Long,to:Long):Int}

    private const val MINUTE=60_000L
    private fun minutes(from:Long,to:Long)=((to-from+MINUTE-1)/MINUTE).coerceAtLeast(0)
    private fun left(minutes:Long,unit:String)=if(minutes<=90)"$minutes" to "min$unit" else "${(minutes+30)/60}" to "h$unit"
    /** "10:00 – 11:00 AM": the half of the day is said once when both ends share it. */
    fun between(a:String,b:String):String{
        val x=GlanceExtras.clock(a);val y=GlanceExtras.clock(b)
        return if(x.second.isNotBlank()&&x.second==y.second&&a.startsWith(x.first))"${x.first} – $b" else "$a – $b"
    }
    /** [answer] is null while meetings are off or Android has not answered; then the day itself is the title. */
    fun say(date:String,answer:WorkMeeting.Answer?,now:Long,words:Words):Say{
        val meeting=answer?.meeting?:return Say("Workday",date,answer?.reason.orEmpty())
        val title=meeting.title.trim().ifBlank{"Meeting"};val place=meeting.place.trim().let{if(it.isEmpty())"" else " · $it"}
        val days=words.days(now,meeting.begin)
        return when{
            meeting.begin<=now->{
                val (value,unit)=left(minutes(now,meeting.end)," left")
                Say(date,title,"Now, until ${words.clock(meeting.end)}$place",Ring(((now-meeting.begin).toFloat()/(meeting.end-meeting.begin)).coerceIn(0f,1f),value,unit),short="Until ${words.clock(meeting.end)}")
            }
            days==0->{
                val wait=minutes(now,meeting.begin);val (value,unit)=left(wait,"")
                Say(date,title,between(words.clock(meeting.begin),words.clock(meeting.end))+place,Ring((1f-wait/60f).coerceIn(0f,1f),value,unit),short=words.clock(meeting.begin))
            }
            else->Say(date,if(days==1)"Free until tomorrow" else "Free until ${words.weekday(meeting.begin)}","Next: ${words.weekday(meeting.begin)}, ${words.clock(meeting.begin)}, $title",free=true,short="${words.weekday(meeting.begin)}, ${words.clock(meeting.begin)}")
        }
    }

    enum class Kind{PAST,NEXT,LATER}
    data class Piece(val from:Float,val to:Float,val kind:Kind)
    /** The workday as one line. [now] and the pieces are parts of its length; [hours] are the hours written below it. */
    data class Line(val hours:List<Int>,val pieces:List<Piece>,val now:Float?)
    const val FIRST=8
    const val LAST=18
    /** [hour] turns a moment of today into hours since midnight. The line grows when a meeting is earlier or later than usual hours. */
    fun line(today:List<WorkMeeting.Meeting>,next:WorkMeeting.Meeting?,now:Long,hour:(Long)->Float):Line{
        val spans=today.mapNotNull{m->val a=hour(m.begin).coerceIn(0f,24f);val b=hour(m.end).coerceIn(0f,24f);if(b>a)Triple(a,b,m) else null}
        val first=minOf(FIRST,spans.minOfOrNull{it.first.toInt()}?:FIRST);val last=maxOf(LAST,spans.maxOfOrNull{kotlin.math.ceil(it.second).toInt()}?:LAST)
        val step=if(last-first<=10)2 else if(last-first<=15)3 else 4
        val end=first+((last-first+step-1)/step)*step;val length=(end-first).toFloat()
        val at=hour(now)
        return Line((first..end step step).toList(),spans.sortedBy{it.first}.map{(a,b,m)->Piece((a-first)/length,(b-first)/length,if(m.end<=now)Kind.PAST else if(m==next)Kind.NEXT else Kind.LATER)},((at-first)/length).takeIf{it in 0f..1f})
    }
    fun hourLabel(hour:Int,twentyFour:Boolean)=if(twentyFour)"${hour%24}" else "${(hour+11)%12+1}"
    fun startOfDay(now:Long)=Calendar.getInstance().apply{timeInMillis=now;set(Calendar.HOUR_OF_DAY,0);set(Calendar.MINUTE,0);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)}.timeInMillis
}
