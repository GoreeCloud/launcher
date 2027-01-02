package com.goreecloud.launcher

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import android.os.Process

/**
 * Notices when the launcher failed to start several times in a row, and then opens Rescue Mode instead of Home.
 * It has a file of its own, so that a damaged layout cannot stop it, and it never reads or changes the layout.
 */
internal object StartGuard {
    /** So many failed starts in a row mean that the normal home does not work. */
    const val LIMIT=3
    /** Home that stays up this long has started. */
    const val STEADY_MS=10_000L

    /** How Android says that an earlier start ended. UNKNOWN is also the answer of Android 10 and older. */
    enum class End{FAILED,STOPPED,UNKNOWN}
    /** [open] is the process of a start that was not yet seen to work, or 0. */
    data class State(val failures:Int=0,val open:Int=0,val build:Int=0)

    /** A new start. The one before counts as failed only if it never worked and was not simply closed by Android or the person. */
    fun begin(last:State,pid:Int,build:Int,end:(Int)->End):State{
        // A new build gets a fresh chance.
        if(last.build!=build)return State(0,pid,build)
        val failed=last.open!=0&&when(end(last.open)){End.FAILED->true;End.STOPPED->false;End.UNKNOWN->true}
        return State(if(failed)(last.failures.coerceIn(0,LIMIT)+1).coerceAtMost(LIMIT) else last.failures.coerceIn(0,LIMIT),pid,build)
    }
    /** Home works. */
    fun steady(now:State)=now.copy(failures=0,open=0)
    fun rescue(now:State)=now.failures>=LIMIT
    /** The person tries the normal Home once more. One more failed start leads straight back to Rescue Mode. */
    fun again(now:State,pid:Int)=now.copy(failures=LIMIT-1,open=pid)

    /** The reasons of Android 11 and later. Low memory, an update, a force stop or a removed permission is not a failed start. */
    fun end(reason:Int?):End=when(reason){
        null,ApplicationExitInfo.REASON_UNKNOWN->End.UNKNOWN
        ApplicationExitInfo.REASON_CRASH,ApplicationExitInfo.REASON_CRASH_NATIVE,ApplicationExitInfo.REASON_ANR,ApplicationExitInfo.REASON_INITIALIZATION_FAILURE->End.FAILED
        else->End.STOPPED
    }

    private const val FILE="start_guard"
    private fun file(context:Context)=context.getSharedPreferences(FILE,Context.MODE_PRIVATE)
    private fun read(context:Context)=file(context).let{State(it.getInt("failures",0),it.getInt("open",0),it.getInt("build",0))}
    /** Written at once: a crash a moment later must find it. */
    private fun write(context:Context,state:State)=file(context).edit().putInt("failures",state.failures).putInt("open",state.open).putInt("build",state.build).commit()

    /** One process starts once, however often Android builds its screen anew. */
    private var begun=false
    private var worked=false
    private var rescuing=false
    /** True when the normal home failed [LIMIT] times in a row. A guard that cannot work never stops Home. */
    fun begin(context:Context,build:Int):Boolean{
        // A turned screen stays in Rescue Mode.
        if(begun)return rescuing
        begun=true
        rescuing=runCatching{
            val next=begin(read(context),Process.myPid(),build){pid->end(reason(context,pid))}
            write(context,next);rescue(next)
        }.getOrDefault(false)
        return rescuing
    }
    fun again(context:Context){rescuing=false;runCatching{write(context,again(read(context),Process.myPid()))}}
    fun steady(context:Context){
        // Rescue Mode that works says nothing about Home.
        if(!begun||worked||rescuing)return
        worked=true
        runCatching{write(context,steady(read(context)))}
    }
    /** When the launcher last crashed or hung, if Android tells. */
    fun lastFailure(context:Context):Long?{
        if(Build.VERSION.SDK_INT<30)return null
        return runCatching{context.getSystemService(ActivityManager::class.java).getHistoricalProcessExitReasons(null,0,16).filter{end(it.reason)==End.FAILED}.maxOfOrNull{it.timestamp}}.getOrNull()
    }
    private fun reason(context:Context,pid:Int):Int?{
        if(Build.VERSION.SDK_INT<30)return null
        return runCatching{context.getSystemService(ActivityManager::class.java).getHistoricalProcessExitReasons(null,pid,1).firstOrNull()?.reason}.getOrNull()
    }
}
