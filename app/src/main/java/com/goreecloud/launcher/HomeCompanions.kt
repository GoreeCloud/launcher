package com.goreecloud.launcher

/** Local, removable home conveniences. These are not user-created folders or hosted widgets. */
internal object HomeCompanions {
    const val GC="home_default_goreecloud"
    const val PRODUCTIVITY="home_default_productivity"
    const val GLANCE="home_default_glance"
    val titles=linkedMapOf(GC to "GoreeCloud",PRODUCTIVITY to "Productivity",GLANCE to "At a glance")
    val folderKeys=listOf(GC,PRODUCTIVITY)
    data class Entry(val key:String,val category:String)
    // Organization by package naming convention, not publisher authentication.
    fun native(pkg:String)=pkg=="com.goreecloud"||pkg.startsWith("com.goreecloud.")
    private val productivity=setOf(
        "com.google.android.apps.docs","com.google.android.apps.docs.editors.docs",
        "com.google.android.apps.docs.editors.sheets","com.google.android.apps.docs.editors.slides",
        "com.google.android.keep","com.google.android.calendar","com.google.android.gm",
        "com.microsoft.office.officehubrow","com.microsoft.office.word","com.microsoft.office.excel",
        "com.microsoft.office.powerpoint","com.microsoft.todos","com.microsoft.onenote",
        "org.mozilla.thunderbird","com.fsck.k9","com.todoist","com.notion.id",
        "md.obsidian","com.evernote","com.dropbox.android","com.nextcloud.client",
        "com.microsoft.skydrive","org.onlyoffice.documents","com.collabora.libreoffice",
        "com.microsoft.outlook","com.android.calendar","com.android.email",
        "org.tasks","com.simplemobiletools.notes.pro","com.philkes.notallyx"
    )
    fun enabled(prefs:Map<String,*>,key:String)=key in titles&&((prefs[key] as? Boolean)?: (key!=PRODUCTIVITY))
    fun folders(prefs:Map<String,*>)=folderKeys.filter{enabled(prefs,it)}
    fun members(entries:List<Entry>,hidden:Set<String>,folder:String):List<String>{
        if(folder !in folderKeys)return emptyList()
        return entries.asSequence().filter{it.key !in hidden&&'/' in it.key&&!it.key.startsWith("profile:")}
            .filter{entry->
                val pkg=entry.key.substringBefore('/')
                if(folder==GC)native(pkg) else !native(pkg)&&(entry.category=="Productivity"||pkg in productivity)
            }.map{it.key}.distinct().toList()
    }
    fun height(glance:Boolean,folders:Boolean,fontScale:Float):Int{
        val scale=(fontScale.takeIf{it.isFinite()}?:1f).coerceIn(.8f,3f)
        return (if(glance)glanceHeight(scale) else 0)+(if(folders)folderHeight(scale) else 0)
    }
    fun glanceHeight(scale:Float)=maxOf(76,kotlin.math.ceil(52*scale).toInt()+24)
    fun folderHeight(scale:Float)=maxOf(88,48+kotlin.math.ceil(32*scale).toInt()+8)
}
