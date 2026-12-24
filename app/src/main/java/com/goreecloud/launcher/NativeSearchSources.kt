package com.goreecloud.launcher

import android.Manifest
import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Process
import android.provider.ContactsContract
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext

/** On-device results only. No persistent contact index, network, or background permission requests. */
internal object NativeSearchSources {
    data class Contact(val name:String,val uri:Uri)
    data class Shortcut(val pkg:String,val id:String,val label:String,val icon:android.graphics.drawable.Drawable?=null,val work:Boolean=false)
    fun contactsGranted(context:Context)=context.checkSelfPermission(Manifest.permission.READ_CONTACTS)==PackageManager.PERMISSION_GRANTED
    fun shortcutsGranted(context:Context)=runCatching{context.getSystemService(LauncherApps::class.java).hasShortcutHostPermission()}.getOrDefault(false)
    suspend fun contacts(context:Context,query:String):List<Contact>{
        if(query.trim().length<2||!contactsGranted(context))return emptyList()
        return try{
            val uri=Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_FILTER_URI,Uri.encode(query.trim().take(UniversalSearch.MAX_QUERY)))
            val result=mutableListOf<Contact>()
            val projection=arrayOf(ContactsContract.Contacts._ID,ContactsContract.Contacts.LOOKUP_KEY,ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
            context.contentResolver.query(uri,projection,null,null,null)?.use{cursor->
                while(result.size<20&&cursor.moveToNext()){
                    coroutineContext.ensureActive()
                    val name=cursor.getString(2)?.take(160).orEmpty()
                    val lookup=cursor.getString(1)
                    if(name.isNotBlank()&&!lookup.isNullOrBlank()){
                        val target=ContactsContract.Contacts.getLookupUri(cursor.getLong(0),lookup)
                        if(target!=null)result+=Contact(name,target)
                    }
                }
            }
            result
        }catch(e:kotlinx.coroutines.CancellationException){throw e}catch(_:Exception){emptyList()}
    }
    suspend fun shortcuts(context:Context,query:String,allowed:Set<String>,allowEmpty:Boolean=false,appLabels:Map<String,String> = emptyMap(),icons:Boolean=false,user:android.os.UserHandle=Process.myUserHandle()):List<Shortcut>{
        val q=UniversalSearch.normalize(query)
        if((q.length<2&&!(allowEmpty&&q.isEmpty()))||allowed.isEmpty()||!shortcutsGranted(context))return emptyList()
        return try{
            val launcher=context.getSystemService(LauncherApps::class.java)
            val filter=LauncherApps.ShortcutQuery().setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
            val result=mutableListOf<Shortcut>()
            for(s in launcher.getShortcuts(filter,user).orEmpty()){
                coroutineContext.ensureActive()
                if(s.isEnabled&&s.`package` in allowed){
                    val label=s.shortLabel?.toString()?.take(160).orEmpty()
                    if(label.isNotBlank()&&(q.isEmpty()||listOf(label,s.longLabel?.toString().orEmpty(),appLabels[s.`package`].orEmpty()).any{UniversalSearch.normalize(it).contains(q)}))result+=Shortcut(s.`package`,s.id,label,
                        if(icons)runCatching{launcher.getShortcutIconDrawable(s,context.resources.displayMetrics.densityDpi)}.getOrNull() else null,user!=Process.myUserHandle())
                }
                if(result.size>=20)break
            }
            result
        }catch(e:kotlinx.coroutines.CancellationException){throw e}catch(_:Exception){emptyList()}
    }
    fun webUri(server:String?,query:String):Uri=Uri.parse(WebSearchEngine.url(server,query))
}
