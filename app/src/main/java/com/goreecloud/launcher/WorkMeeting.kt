package com.goreecloud.launcher

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.os.Build
import android.os.UserHandle
import android.provider.CalendarContract
import android.text.format.DateFormat
import androidx.annotation.RequiresApi
import java.util.Date

/**
 * The next meeting of the Work calendar, through Android's own cross-profile calendar. It is off until the person turns it on.
 * Android shares it only when this launcher is also installed in the Work profile and the organization and a setting allow it.
 * The card names the reason it can prove. Only the main Work calendar is shared, so an empty answer never means "no meetings".
 * A meeting is read for display only. It is not saved, logged, searched or sent.
 */
internal object WorkMeeting {
    const val ENABLED=WorkSpace.BRIEF+"_meeting"
    /** Four days, so that a Friday can still name the meeting on Monday. */
    const val WINDOW=4*86_400_000L
    const val NONE_SHARED="No meeting shared for the next 4 days"
    const val NEEDS_COPY="Meetings need GoreeCloud Launcher in Work"
    const val BLOCKED="Work calendar is blocked"
    const val UNREADABLE="Could not read the Work calendar"
    /** A meeting, or the plain reason there is none to show. */
    data class Answer(val meeting:Meeting?,val reason:String,val today:List<Meeting> =emptyList())
    fun answer(copyInWork:Boolean,result:Result<Meeting?>)=when{
        result.isSuccess->Answer(result.getOrNull(),NONE_SHARED)
        !copyInWork->Answer(null,NEEDS_COPY)
        result.exceptionOrNull() is UnsupportedOperationException->Answer(null,BLOCKED)
        else->Answer(null,UNREADABLE)
    }
    /** Android looks for this launcher inside the Work profile before it shares the calendar. */
    fun copyInWork(context:Context,user:UserHandle)=runCatching{context.getSystemService(LauncherApps::class.java).isPackageEnabled(context.packageName,user)}.getOrDefault(true)
    data class Meeting(val event:Long,val title:String,val begin:Long,val end:Long,val place:String="")
    fun supported()=Build.VERSION.SDK_INT>=29
    fun granted(context:Context)=context.checkSelfPermission(Manifest.permission.READ_CALENDAR)==PackageManager.PERMISSION_GRANTED
    /** The next start wins over a meeting that already runs, unless nothing else follows. All-day entries are not meetings. */
    fun next(meetings:List<Meeting>,now:Long):Meeting?{
        val open=meetings.filter{it.end>now&&it.begin<now+WINDOW&&it.end>it.begin}
        return open.filter{it.begin>=now}.minByOrNull{it.begin}?:open.maxByOrNull{it.begin}
    }
    fun time(context:Context)={at:Long->DateFormat.getTimeFormat(context).format(Date(at))}
    fun load(context:Context,user:UserHandle,now:Long):Answer?{
        if(!supported()||!granted(context))return null
        val day=WorkDay.startOfDay(now);val found=runCatching{query(context,day,now+WINDOW)}
        return answer(copyInWork(context,user),found.map{next(it,now)}).copy(today=found.getOrDefault(emptyList()).filter{WorkDay.startOfDay(it.begin)==day}.sortedBy{it.begin})
    }
    @RequiresApi(29) private fun query(context:Context,from:Long,to:Long):List<Meeting>{
        val uri=CalendarContract.Instances.ENTERPRISE_CONTENT_URI.buildUpon().also{ContentUris.appendId(it,from);ContentUris.appendId(it,to)}.build()
        // Android rejects any column that a Work calendar does not share.
        val columns=arrayOf(CalendarContract.Instances.EVENT_ID,CalendarContract.Instances.BEGIN,CalendarContract.Instances.END,CalendarContract.Instances.TITLE,CalendarContract.Instances.ALL_DAY)
        fun read(place:Boolean)=mutableListOf<Meeting>().also{found->
            context.contentResolver.query(uri,if(place)columns+CalendarContract.Instances.EVENT_LOCATION else columns,null,null,null)?.use{cursor->
                while(cursor.moveToNext()&&found.size<300)if(cursor.getInt(4)==0)found+=Meeting(cursor.getLong(0),cursor.getString(3).orEmpty(),cursor.getLong(1),cursor.getLong(2),if(place)cursor.getString(5).orEmpty() else "")
            }
        }
        // The place is a bonus. Without it the meeting is still shown.
        return try{read(true)}catch(e:IllegalArgumentException){read(false)}
    }
    /** Opens the meeting in the calendar app of the Work profile. */
    fun open(context:Context,meeting:Meeting):Boolean=supported()&&runCatching{show(context,meeting)}.getOrDefault(false)
    @RequiresApi(29) private fun show(context:Context,meeting:Meeting)=
        CalendarContract.startViewCalendarEventInManagedProfile(context,meeting.event,meeting.begin,meeting.end,false,Intent.FLAG_ACTIVITY_NEW_TASK)
}
