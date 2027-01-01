package com.goreecloud.launcher

/** Local, removable home conveniences. These are not user-created folders or hosted widgets. */
internal object HomeCompanions {
    const val GC="home_default_goreecloud"
    const val PRODUCTIVITY="home_default_productivity"
    const val GLANCE="home_default_glance"
    val titles=linkedMapOf(GC to "GoreeCloud",PRODUCTIVITY to "Productivity",GLANCE to "GoreeCloud Glance",WorkSpace.FOLDER to "GoreeCloud",WorkSpace.BRIEF to "Workday",WorkSpace.WAITING to "Waiting",WorkSpace.SWITCH to "Work switch")
    /** Items a portable Personal layout may contain. */
    val portable=titles.keys-WorkSpace.items
    val folderKeys=listOf(GC,PRODUCTIVITY,WorkSpace.FOLDER)
    /** One GoreeCloud folder for each home. It takes no place while that profile has no GoreeCloud app. */
    val ownFolders=listOf(GC,WorkSpace.FOLDER)
    /** Which of [ownFolders] had nothing to show when the apps were last read, so that Home starts without them. */
    const val EMPTY="home_empty_folders"
    fun empty(prefs:Map<String,*>)=(prefs[EMPTY] as? String).orEmpty().lines().filter{it in ownFolders}.toSet()
    /** [known] says for each folder that could be read whether it is empty. A paused Work profile is not read and keeps its last state. */
    fun remember(prefs:Map<String,*>,known:Map<String,Boolean>)=ownFolders.filter{known[it]?:(it in empty(prefs))}.joinToString("\n")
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
    fun enabled(prefs:Map<String,*>,key:String)=key in titles&&(key !in WorkSpace.items||prefs[WorkSpace.ACTIVE]==true)&&((prefs[key] as? Boolean)?:(key!=PRODUCTIVITY))
    fun folders(prefs:Map<String,*>)=folderKeys.filter{enabled(prefs,it)}
    fun pageKey(folder:String)="${folder}_page"
    fun cellKey(item:String)="${item}_cell"
    val placementKeys=portable.map(::pageKey).toSet()
    val cellKeys=portable.map(::cellKey).toSet()
    /** Absent or invalid placement follows the main Home page. */
    fun page(prefs:Map<String,*>,folder:String):Int {
        if(folder in WorkSpace.items)return WorkSpace.PAGE
        val primary=HomeDefaults.primaryPage(prefs)
        return if(folder in titles)(prefs[pageKey(folder)] as? Int)?.takeIf{it in 0 until HomeDefaults.pageCount(prefs)}?:primary else primary
    }
    /** The folders that stand on a page now. */
    fun folders(prefs:Map<String,*>,pageIndex:Int)=empty(prefs).let{empty->folders(prefs).filter{it !in empty&&page(prefs,it)==pageIndex}}
    /** Explicit placements follow their page; a deleted page returns the folder to main Home. */
    fun remapPlacements(prefs:Map<String,*>,order:List<Int>,newPrimary:Int):Map<String,Int> =
        portable.mapNotNull{folder->
            val key=pageKey(folder)
            if(!prefs.containsKey(key))null else key to (order.indexOf(page(prefs,folder)).takeIf{it>=0}?:newPrimary)
        }.toMap()
    fun members(entries:List<Entry>,hidden:Set<String>,folder:String):List<String>{
        if(folder !in folderKeys||folder==WorkSpace.FOLDER)return emptyList()
        return entries.asSequence().filter{it.key !in hidden&&'/' in it.key&&!it.key.startsWith("profile:")}
            .filter{entry->
                val pkg=entry.key.substringBefore('/')
                if(folder==GC)native(pkg) else !native(pkg)&&(entry.category=="Productivity"||pkg in productivity)
            }.map{it.key}.distinct().toList()
    }
}
