package com.goreecloud.launcher

import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.os.UserManager
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.runtime.mutableStateOf
import androidx.core.app.NotificationManagerCompat

internal object BadgeCounts {
    data class Entry(val pkg:String,val serial:Long,val eligible:Boolean,val summary:Boolean,val ongoing:Boolean)
    fun key(pkg:String,serial:Long)="$serial:$pkg"
    fun aggregate(entries:List<Entry>):Map<String,Int> = entries
        .filter{it.eligible&&!it.summary&&!it.ongoing&&it.serial>=0}
        .groupingBy{key(it.pkg,it.serial)}.eachCount()
    fun label(count:Int)=if(count>99)"99+" else count.toString()
}

internal object NotificationBadges {
    const val ENABLED="notification_badges_enabled"
    val counts=mutableStateOf<Map<String,Int>>(emptyMap())
    val connected=mutableStateOf(false)
    // Both the listener callbacks and activity lifecycle use the main thread.
    private var activeListener:BadgeNotificationListener?=null
    fun attach(listener:BadgeNotificationListener){
        clear()
        activeListener=listener
        connected.value=true
    }
    fun detach(listener:BadgeNotificationListener){
        if(activeListener!==listener)return
        activeListener=null
        connected.value=false
        clear()
    }
    fun isCurrent(listener:BadgeNotificationListener)=activeListener===listener
    fun component(context:Context)=ComponentName(context,BadgeNotificationListener::class.java)
    fun granted(context:Context):Boolean=runCatching {
        if(Build.VERSION.SDK_INT>=27)context.getSystemService(NotificationManager::class.java)
            .isNotificationListenerAccessGranted(component(context))
        else context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)
    }.getOrDefault(false)
    fun clear(){counts.value=emptyMap()}
    fun refreshBinding(context:Context,enabled:Boolean){
        if(!enabled||!granted(context)){clear();return}
        val listener=activeListener
        if(listener!=null){
            listener.scheduleRefresh()
        }else runCatching{NotificationListenerService.requestRebind(component(context))}
    }
}

/** Only ephemeral package/profile counts. Never inspect notification extras or content. */
class BadgeNotificationListener:NotificationListenerService(),SharedPreferences.OnSharedPreferenceChangeListener {
    private val settings by lazy{getSharedPreferences("local_home",MODE_PRIVATE)}
    private var connected=false
    private val handler=Handler(Looper.getMainLooper())
    private var refreshQueued=false
    private val refreshTask=Runnable{refreshQueued=false;refresh()}
    override fun onCreate(){super.onCreate();settings.registerOnSharedPreferenceChangeListener(this)}
    override fun onDestroy(){settings.unregisterOnSharedPreferenceChangeListener(this);disconnect();super.onDestroy()}
    override fun onListenerConnected(){super.onListenerConnected();connected=true;NotificationBadges.attach(this);scheduleRefresh()}
    override fun onListenerDisconnected(){disconnect();super.onListenerDisconnected()}
    private fun disconnect(){
        connected=false
        handler.removeCallbacks(refreshTask);refreshQueued=false
        NotificationBadges.detach(this)
    }
    // Coalesce a burst of posted/removed/ranking callbacks, without postponing the
    // refresh indefinitely. Opt-out or access revocation always clears immediately.
    fun scheduleRefresh(){
        if(!NotificationBadges.isCurrent(this))return
        if(!connected||!settings.getBoolean(NotificationBadges.ENABLED,false)||!NotificationBadges.granted(this)){
            handler.removeCallbacks(refreshTask);refreshQueued=false;NotificationBadges.clear();return
        }
        if(!refreshQueued){refreshQueued=true;handler.post(refreshTask)}
    }
    override fun onNotificationPosted(sbn:StatusBarNotification?,rankingMap:RankingMap?){scheduleRefresh()}
    override fun onNotificationRemoved(sbn:StatusBarNotification?,rankingMap:RankingMap?){scheduleRefresh()}
    override fun onNotificationRankingUpdate(rankingMap:RankingMap?){scheduleRefresh()}
    override fun onSharedPreferenceChanged(sharedPreferences:SharedPreferences?,key:String?){
        if(key==NotificationBadges.ENABLED)scheduleRefresh()
    }
    private fun refresh(){
        if(!NotificationBadges.isCurrent(this))return
        if(!connected||!settings.getBoolean(NotificationBadges.ENABLED,false)||!NotificationBadges.granted(this)){
            NotificationBadges.clear();return
        }
        NotificationBadges.counts.value=runCatching{
            val users=getSystemService(UserManager::class.java)
            val ranking=currentRanking
            val entries=activeNotifications.orEmpty().mapNotNull{sbn->
                val user=sbn.user
                // Never coalesce two profiles or expose notifications from inaccessible users.
                if(user !in users.userProfiles||!users.isUserUnlocked(user)||users.isQuietModeEnabled(user))return@mapNotNull null
                val serial=users.getSerialNumberForUser(user)
                val r=Ranking()
                val eligible=ranking!=null&&ranking.getRanking(sbn.key,r)&&r.canShowBadge()
                BadgeCounts.Entry(sbn.packageName,serial,eligible,
                    sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY!=0,sbn.isOngoing)
            }
            BadgeCounts.aggregate(entries)
        }.getOrDefault(emptyMap())
    }
}
