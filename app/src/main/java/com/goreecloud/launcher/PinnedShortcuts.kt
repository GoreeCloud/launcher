package com.goreecloud.launcher

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import androidx.core.content.edit
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toBitmap
import java.io.File
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest

/**
 * Icons that other apps asked to add to Home, after the person agreed.
 *
 * The saved key looks like an app's key, `package/pin$…`, with the profile in front for Work. So app locks, the border between
 * Personal and Work, folders, the dock and the removal of an app treat it like everything else of that app.
 * It means something on this phone only and never leaves it in a layout file.
 */
internal object PinnedShortcuts {
    const val STORE="pinned_shortcuts"
    private const val FOLDER="pins"
    private const val MARK="/pin$"
    private val shape=Regex("[A-Za-z0-9_.]+/pin\\$[0-9a-f]{24}")
    private val lock=Any()
    data class Record(val key:String,val id:String,val label:String){val pkg get()=SearchDiscovery.component(key).substringBefore('/')}
    /** [off] says why it cannot be opened now; null when it can. */
    data class Shown(val record:Record,val icon:Bitmap?,val off:String?)

    fun isPin(key:String)=MARK in key&&shape.matches(SearchDiscovery.component(key))&&(!key.startsWith("profile:")||ProfileHomePins.valid(key))
    /** The same shortcut always gets the same key, so asking twice cannot add it twice. */
    fun key(pkg:String,id:String,serial:Long?):String{
        val hash=MessageDigest.getInstance("SHA-256").digest("$pkg\n$id".toByteArray()).take(12).joinToString(""){"%02x".format(it)}
        return (pkg+MARK+hash).let{if(serial==null)it else SearchDiscovery.profileKey(it,serial)}
    }
    fun encode(records:List<Record>)=records.joinToString("\n"){r->listOf(r.key,r.id,r.label).joinToString("\t"){URLEncoder.encode(it,"UTF-8")}}
    fun decode(raw:String?):List<Record> =raw.orEmpty().lineSequence().mapNotNull{line->
        val parts=runCatching{line.split('\t').map{URLDecoder.decode(it,"UTF-8")}}.getOrNull()?.takeIf{it.size==3}?:return@mapNotNull null
        Record(parts[0],parts[1],parts[2]).takeIf{isPin(it.key)&&it.key==key(it.pkg,it.id,SearchDiscovery.serial(it.key))}
    }.distinctBy{it.key}.toList()
    fun records(all:Map<String,*>)=decode(all[STORE] as? String)
    /** Every shortcut that still stands somewhere: on a page, in a folder or in a dock. */
    fun used(all:Map<String,*>):Set<String> =all.asSequence().filter{it.key!=STORE}.mapNotNull{it.value as? String}.filter{MARK in it}
        .flatMap{it.lineSequence()}.filter(::isPin).toSet()

    private fun file(context:Context,key:String)=File(File(context.filesDir,FOLDER),(SearchDiscovery.serial(key)?:0L).toString()+"-"+key.substringAfterLast('$')+"-"+SearchDiscovery.component(key).substringBefore('/')+".png")
    private fun user(context:Context,key:String):UserHandle?=SearchDiscovery.serial(key).let{serial->if(serial==null)Process.myUserHandle() else context.getSystemService(UserManager::class.java).getUserForSerialNumber(serial)}
    /** Null when Android does not answer: another home app is in use, or the profile is paused or locked. */
    private fun pinned(apps:LauncherApps,pkg:String,user:UserHandle):List<ShortcutInfo>?=runCatching{
        if(!apps.hasShortcutHostPermission())null
        else apps.getShortcuts(LauncherApps.ShortcutQuery().setPackage(pkg).setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED),user)?.toList()
    }.getOrNull()
    fun label(info:ShortcutInfo)=(info.shortLabel?.toString()?.trim()?.takeIf{it.isNotEmpty()}?:info.longLabel?.toString()?.trim()).orEmpty().ifEmpty{"Shortcut"}.replace(Regex("\\s+")," ").take(80)
    fun picture(context:Context,info:ShortcutInfo):Bitmap?=runCatching{
        context.getSystemService(LauncherApps::class.java).getShortcutIconDrawable(info,context.resources.displayMetrics.densityDpi)?.toBitmap(192,192)
    }.getOrNull()

    enum class Result{ADDED,EXPIRED,FULL,FAILED}
    /** Accepts the request and puts the icon in place. Android confirms the shortcut before anything is saved. */
    fun add(context:Context,request:LauncherApps.PinItemRequest,info:ShortcutInfo,key:String,page:Int,prefs:SharedPreferences):Result=synchronized(lock){
        val change=HomePages.add(prefs.all,page,key)?:return Result.FULL
        val apps=context.getSystemService(LauncherApps::class.java)
        val icon=picture(context,info)
        if(!runCatching{request.isValid&&request.accept()}.getOrDefault(false))return Result.EXPIRED
        // Any app can start the question with a request of its own making. Only what Android itself has pinned counts.
        val real=pinned(apps,info.`package`,info.userHandle)?.firstOrNull{it.id==info.id}?:return Result.EXPIRED
        val record=Record(key,real.id,label(real))
        (icon?:picture(context,real))?.let{save(context,key,it)}
        val editor=prefs.edit().putString(STORE,encode(records(prefs.all).filter{it.key!=key}+record))
        change.forEach{(name,value)->editor.putString(name,value)}
        if(editor.commit())return Result.ADDED
        // Nothing was saved, so Android should not keep it either.
        pinned(apps,info.`package`,info.userHandle)?.let{now->runCatching{apps.pinShortcuts(info.`package`,now.map{it.id}.filter{it!=info.id},info.userHandle)}}
        Result.FAILED
    }
    private fun save(context:Context,key:String,icon:Bitmap)=runCatching{
        val target=file(context,key);target.parentFile?.mkdirs();val part=File(target.path+".part")
        part.outputStream().use{icon.compress(Bitmap.CompressFormat.PNG,100,it)};part.renameTo(target)
    }
    /** Reads all shortcuts, refreshes changed names and pictures, and gives back to Android what no longer stands anywhere. */
    fun load(context:Context,prefs:SharedPreferences):List<Shown> =synchronized(lock){
        val all=prefs.all;val saved=records(all);if(saved.isEmpty())return emptyList()
        val used=used(all);val keep=saved.filter{it.key in used}
        val apps=context.getSystemService(LauncherApps::class.java)
        val answers=saved.groupBy{it.pkg to SearchDiscovery.serial(it.key)}.mapValues{(_,group)->user(context,group.first().key)?.let{pinned(apps,group.first().pkg,it)}}
        for((owner,group) in saved.groupBy{it.pkg to SearchDiscovery.serial(it.key)}){
            val gone=group.filter{it.key !in used}.map{it.id}.toSet();if(gone.isEmpty())continue
            val now=answers[owner]?:continue
            user(context,group.first().key)?.let{who->runCatching{apps.pinShortcuts(owner.first,now.map{it.id}.filter{it !in gone},who)}}
        }
        val shown=keep.map{record->
            val answer=answers[record.pkg to SearchDiscovery.serial(record.key)];val info=answer?.firstOrNull{it.id==record.id}
            val fresh=info?.takeIf{it.isEnabled}?.let{picture(context,it)}?.also{save(context,record.key,it)}
            val icon=fresh?:runCatching{BitmapFactory.decodeFile(file(context,record.key).path)}.getOrNull()
            val off=when{
                answer==null->null
                info==null->"The app no longer offers this shortcut. You can remove it."
                !info.isEnabled->info.disabledMessage?.toString()?.trim()?.take(200)?.ifEmpty{null}?:"The app turned this shortcut off."
                else->null
            }
            Shown(if(info!=null&&info.isEnabled)record.copy(label=label(info)) else record,if(off!=null)icon?.let(::gray) else icon,off)
        }
        val next=encode(shown.map{it.record})
        if(next!=all[STORE])prefs.edit{if(next.isEmpty())remove(STORE) else putString(STORE,next)}
        val files=shown.map{file(context,it.record.key).name}.toSet()
        File(context.filesDir,FOLDER).listFiles()?.filter{it.name !in files}?.forEach{it.delete()}
        shown
    }
    private fun gray(icon:Bitmap):Bitmap=createBitmap(icon.width,icon.height).also{Canvas(it).drawBitmap(icon,0f,0f,Paint().apply{alpha=150;colorFilter=ColorMatrixColorFilter(ColorMatrix().apply{setSaturation(0f)})})}
    fun start(context:Context,record:Record):Boolean=runCatching{
        context.getSystemService(LauncherApps::class.java).startShortcut(record.pkg,record.id,null,null,checkNotNull(user(context,record.key)))
    }.isSuccess
}
