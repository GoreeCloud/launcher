package com.goreecloud.launcher

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast

/**
 * Opens one favorite from the Favorites widget and closes at once; it has no screen of its own.
 * Only this app can start it. The list is read again here, so an old button cannot open an app that was hidden or removed since.
 */
class WidgetLaunchActivity:Activity(){
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        val key=intent.data?.takeIf{it.scheme=="launcher-widget"}?.schemeSpecificPart
        val prefs=getSharedPreferences(LauncherWidgets.PREFS,Context.MODE_PRIVATE)
        if(key!=null&&key in LauncherWidgets.favorites(this,prefs.all)){
            val component=LauncherWidgets.component(key)!!
            if(AppPinStore(this).locked(component.packageName))startActivity(Intent(this,HomeActivity::class.java).setAction(LauncherWidgets.PIN).putExtra(LauncherWidgets.KEY,key).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            else if(runCatching{startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED))}.isSuccess)LaunchHistory.record(prefs,key,System.currentTimeMillis())
            else Toast.makeText(this,"App is unavailable",Toast.LENGTH_SHORT).show()
        }else{Toast.makeText(this,"App is unavailable",Toast.LENGTH_SHORT).show();LauncherWidgets.refresh(this)}
        finish()
    }
}

/** One launch counts the same wherever it started. Search suggestions keep their own consent. */
internal object LaunchHistory{
    fun record(prefs:android.content.SharedPreferences,key:String,now:Long):Boolean{
        val editor=prefs.edit()
        fun next(name:String)=UsageRank.encode(UsageRank.next(UsageRank.decode(prefs.getString(name,"").orEmpty()),key,now))
        if(prefs.getBoolean(SearchDiscovery.HISTORY_ENABLED,SearchDiscovery.DEFAULT_HISTORY_ENABLED))editor.putString(SearchDiscovery.HISTORY_KEY,next(SearchDiscovery.HISTORY_KEY))
        return editor.putString("local_launch_history",next("local_launch_history")).commit()
    }
}
