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
    const val WINDOW=86_400_000L
    const val NONE_SHARED="No meeting shared for the next 24 hours"
    const val NEEDS_COPY="Meetings need GoreeCloud Launcher in Work"
    const val BLOCKED="Work calendar is blocked"
    const val UNREADABLE="Could not read the Work calendar"
    /** A meeting, or the plain reason there is none to show. */
    data class Answer(val meeting:Meeting?,val reason:String)
    fun answer(copyInWork:Boolean,result:Result<Meeting?>)=when{
        result.isSuccess->Answer(result.getOrNull(),NONE_SHARED)
        !copyInWork->Answer(null,NEEDS_COPY)
        result.exceptionOrNull() is UnsupportedOperationException->Answer(null,BLOCKED)
        else->Answer(null,UNREADABLE)
    }
    /** Android looks for this launcher inside the Work profile before it shares the calendar. */
    fun copyInWork(context:Context,user:UserHandle)=runCatching{context.getSystemService(LauncherApps::class.java).isPackageEnabled(context.packageName,user)}.getOrDefault(true)
    data class Meeting(val event:Long,val title:String,val begin:Long,val end:Long)
    fun supported()=Build.VERSION.SDK_INT>=29
    fun granted(context:Context)=context.checkSelfPermission(Manifest.permission.READ_CALENDAR)==PackageManager.PERMISSION_GRANTED
    /** The next start wins over a meeting that already runs, unless nothing else follows. All-day entries are not meetings. */
    fun next(meetings:List<Meeting>,now:Long):Meeting?{
        val open=meetings.filter{it.end>now&&it.begin<now+WINDOW&&it.end>it.begin}
        return open.filter{it.begin>=now}.minByOrNull{it.begin}?:open.maxByOrNull{it.begin}
    }
    fun line(meeting:Meeting,now:Long,time:(Long)->String):String{
        val minutes=(meeting.begin-now+59_999)/60_000
        val start=when{meeting.begin<=now->"Now, until ${time(meeting.end)}";minutes<=60->"In $minutes min";else->time(meeting.begin)}
        return "$start · ${meeting.title.trim().ifBlank{"Meeting"}}"
    }
    fun time(context:Context)={at:Long->DateFormat.getTimeFormat(context).format(Date(at))}
    fun load(context:Context,user:UserHandle,now:Long):Answer?=if(!supported()||!granted(context))null else answer(copyInWork(context,user),runCatching{query(context,now)})
    @RequiresApi(29) private fun query(context:Context,now:Long):Meeting?{
        val uri=CalendarContract.Instances.ENTERPRISE_CONTENT_URI.buildUpon().also{ContentUris.appendId(it,now);ContentUris.appendId(it,now+WINDOW)}.build()
        // Android rejects any column that a Work calendar does not share.
        val columns=arrayOf(CalendarContract.Instances.EVENT_ID,CalendarContract.Instances.BEGIN,CalendarContract.Instances.END,CalendarContract.Instances.TITLE,CalendarContract.Instances.ALL_DAY)
        val found=mutableListOf<Meeting>()
        context.contentResolver.query(uri,columns,null,null,null)?.use{cursor->
            while(cursor.moveToNext()&&found.size<100)if(cursor.getInt(4)==0)found+=Meeting(cursor.getLong(0),cursor.getString(3).orEmpty(),cursor.getLong(1),cursor.getLong(2))
        }
        return next(found,now)
    }
    /** Opens the meeting in the calendar app of the Work profile. */
    fun open(context:Context,meeting:Meeting):Boolean=supported()&&runCatching{show(context,meeting)}.getOrDefault(false)
    @RequiresApi(29) private fun show(context:Context,meeting:Meeting)=
        CalendarContract.startViewCalendarEventInManagedProfile(context,meeting.event,meeting.begin,meeting.end,false,Intent.FLAG_ACTIVITY_NEW_TASK)
}
