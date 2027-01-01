package com.goreecloud.launcher

import android.content.SharedPreferences

/**
 * Two homes while a Work profile is set up: page 0 is Personal and page 1 is Work.
 * Work data has its own keys. Personal pages keep theirs, so the ones that are not shown are never rewritten.
 */
internal object WorkSpace {
    const val REMOVAL_CHECKS=15
    const val REMOVAL_CHECK_MS=2_000L
    const val SERIAL="work_profile_serial"
    const val ASKED="work_profile_asked"
    const val REMOVED="work_profile_removed_notice"
    const val PREFIX="work_space_"
    const val PERSONAL_PAGE=0
    const val PAGE=1
    const val COUNT=2
    const val DOCK=PREFIX+"dock"
    const val MODE=PREFIX+"home_mode"
    /** The default Work folder. It exists only while the Work home does. */
    const val FOLDER="home_work_goreecloud"
    /** The three Work widgets: the workday, what is waiting, and the switch. The first keeps the key of the card it replaced. */
    const val BRIEF="home_work_brief"
    const val WAITING="home_work_waiting"
    const val SWITCH="home_work_switch"
    val widgets=listOf(BRIEF,WAITING,SWITCH)
    /** Built-in items that belong to Work. */
    val items=setOf(FOLDER)+widgets
    /** Present only in the two-home view, never stored. */
    const val ACTIVE=PREFIX+"active"

    fun serial(raw:Map<String,*>)=(raw[SERIAL] as? Long)?.takeIf{it>=0}
    fun isWork(key:String)=ProfileHomePins.valid(key)
    fun owns(key:String,serial:Long)=SearchDiscovery.serial(key)==serial

    // This runs for every saved value on every redraw, so the page keys are worked out only once.
    private val pageKeys=List(Workspace.MAX_PAGES,PageOrder::keys)
    private val ownedPageKeys=pageKeys.flatten().toSet()
    private val personalIndex=pageKeys[PERSONAL_PAGE].withIndex().associate{it.value to it.index}
    private val workIndex=pageKeys[PAGE].withIndex().associate{it.value to it.index}
    private val placements=HomeCompanions.titles.keys.map(HomeCompanions::pageKey).toSet()
    private val virtual=mapOf<String,Any>("page_count" to COUNT,HomePageSettings.PRIMARY_KEY to PERSONAL_PAGE,HomePageSettings.DEFAULT_KEY to PERSONAL_PAGE,ACTIVE to true)
    fun virtual(key:String):Any?=virtual[key]

    /** Where a key of the two-home view is stored. Null means the view must not store it. */
    fun physical(key:String,personalPage:Int):String?{
        if(key in virtual)return null
        personalIndex[key]?.let{return (pageKeys.getOrNull(personalPage)?:PageOrder.keys(personalPage))[it]}
        workIndex[key]?.let{return PREFIX+pageKeys[PERSONAL_PAGE][it]}
        if(key in ownedPageKeys)return null
        return if(key in placements||items.any(key::startsWith))PREFIX+key else key
    }
    fun view(raw:Map<String,*>):Map<String,Any?>{
        val page=HomeDefaults.primaryPage(raw)
        val out=linkedMapOf<String,Any?>()
        for((key,value)in raw)if(key !in ownedPageKeys&&key !in placements&&key !in virtual&&items.none{key.startsWith(PREFIX+it)}&&!key.startsWith(PREFIX+"home_default_"))out[key]=value
        for(key in pageKeys[PERSONAL_PAGE]+pageKeys[PAGE]+placements+items+items.map(HomeCompanions::cellKey)+HomeSurface.BRIEF_KEY+WorkMeeting.ENABLED)
            physical(key,page)?.let{stored->if(raw.containsKey(stored))out[key]=raw[stored]}
        out.putAll(virtual)
        return out
    }

    /** Only the chosen page belongs to Personal in the two-home view; the others are kept and hidden. */
    fun hiddenPages(raw:Map<String,*>)=HomeDefaults.pageCount(raw)-1

    data class Change(val put:Map<String,Any>,val remove:Set<String>)
    /**
     * First Work home. Work shortcuts that were pinned to Personal pages move to it in their saved order;
     * everything else on those pages keeps its exact position.
     */
    fun create(raw:Map<String,*>,serial:Long,available:List<String>,preferredDock:List<String>,dockSlots:Int):Change{
        val put=linkedMapOf<String,Any>(SERIAL to serial,ASKED to true);val remove=mutableSetOf(REMOVED)
        val moved=linkedSetOf<String>()
        for(page in 0 until HomeDefaults.pageCount(raw)){
            val tiles=Workspace.decode(raw[Workspace.pageKey(page)] as? String?:"")
            if(tiles.none(::isWork))continue
            moved+=tiles.filter{owns(it,serial)}
            put+=without(raw,page,::isWork)
        }
        // Creating again after an interrupted setup must not discard an existing Work home.
        val home=PREFIX+Workspace.pageKey(0)
        if(!raw.containsKey(home))put[home]=moved.take(Workspace.MAX_TILES).joinToString("\n")
        if(!raw.containsKey(MODE))put[MODE]=if(moved.isEmpty())"frequent" else "manual"
        if(!raw.containsKey(DOCK))put[DOCK]=(preferredDock.filter{it in available}+available).distinct().filterNot{it in moved}
            .take(if(preferredDock.isEmpty())0 else preferredDock.count{it in available}.coerceAtMost(DockLayout.slots(dockSlots))).joinToString("\n")
        return Change(put,remove)
    }
    /** Everything the launcher stored about a Work profile Android no longer has. Personal data is not listed. */
    /** Takes items off a Personal page and writes down where the others are shown.
     * A page may have no saved positions, and then its items would close the gap. */
    private fun without(raw:Map<String,*>,page:Int,drop:(String)->Boolean):Map<String,String>{
        val tiles=Workspace.decode(raw[Workspace.pageKey(page)] as? String?:"")
        val cells=WorkspaceSlots.arrange(tiles,raw[WorkspaceSlots.key(page)] as? String?:"",raw["rows"] as? Int?:HomeDefaults.ROWS,raw["columns"] as? Int?:HomeDefaults.COLUMNS)
        val kept=tiles.filterNot(drop)
        return mapOf(Workspace.pageKey(page) to kept.joinToString("\n"),WorkspaceSlots.key(page) to kept.joinToString(","){cells.indexOf(it).toString()})
    }
    /** Launch history of profiles that no longer exist, with or without a Work home. Pins stay for the person to remove. */
    fun forgetGone(raw:Map<String,*>,exists:(Long)->Boolean):Map<String,String> =buildMap{
        for(key in listOf("local_launch_history",SearchDiscovery.HISTORY_KEY)){
            val old=UsageRank.decode(raw[key] as? String?:continue)
            val next=old.filterKeys{SearchDiscovery.serial(it)?.let(exists)!=false}
            if(next!=old)put(key,UsageRank.encode(next))
        }
    }
    fun erase(raw:Map<String,*>,serial:Long):Change{
        val put=linkedMapOf<String,Any>(REMOVED to true);val remove=mutableSetOf(SERIAL,ASKED)
        remove+=raw.keys.filter{it.startsWith(PREFIX)}
        Workspace.decode(raw[PREFIX+Workspace.pageKey(0)] as? String?:"").filter{it.startsWith("folder:")}.forEach{remove+="name_$it";remove+="members_$it"}
        fun mine(key:String)=owns(key,serial)
        for((key,value)in raw)if(value is String&&key !in remove)when{
            key=="local_launch_history"||key==SearchDiscovery.HISTORY_KEY->{
                val old=UsageRank.decode(value);val next=old.filterKeys{!mine(it)}
                if(next!=old)put[key]=UsageRank.encode(next)
            }
            key=="hidden"||key=="favorites"->{
                val old=value.lines();val next=old.filterNot(::mine)
                if(next!=old)put[key]=next.joinToString("\n")
            }
        }
        for(page in 0 until Workspace.MAX_PAGES){
            val tiles=Workspace.decode(raw[Workspace.pageKey(page)] as? String?:"")
            if(tiles.none(::mine))continue
            put+=without(raw,page,::mine)
        }
        return Change(put,remove)
    }
    fun widgetIds(raw:Map<String,*>)=(0 until WidgetSlots.CAPACITY).mapNotNull{(raw[PREFIX+WidgetSlots.idKey(0,it)] as? Int)?.takeIf{id->id>=0}}

    /** A change is allowed only when the item, where it comes from and where it goes are all in one home. */
    fun sameHome(itemIsWork:Boolean?,fromWork:Boolean?,toWork:Boolean)=(itemIsWork==null||itemIsWork==toWork)&&(fromWork==null||fromWork==toWork)

    private val dockPackages=listOf("com.google.android.dialer","com.google.android.gm","com.microsoft.office.outlook","com.google.android.calendar",
        "com.microsoft.teams","com.Slack","com.google.android.apps.dynamite","com.android.chrome","com.microsoft.emmx","com.google.android.contacts","com.google.android.apps.docs")
    fun preferredDock(available:List<String>)=dockPackages.mapNotNull{pkg->available.firstOrNull{SearchDiscovery.component(it).substringBefore('/')==pkg}}
}

/** Shows the two-home view to the rest of the launcher and stores each value under its own profile. */
internal class ScopedPreferences(val raw:SharedPreferences):SharedPreferences{
    private fun two()=raw.contains(WorkSpace.SERIAL)
    private fun personalPage()=HomeDefaults.primaryPage(raw.all)
    private var cachedPage=-1;private val cache=HashMap<String,String?>()
    @Synchronized private fun stored(key:String):String?{
        val page=pageForReads
        if(page!=cachedPage){cache.clear();cachedPage=page}
        return if(cache.containsKey(key))cache[key] else WorkSpace.physical(key,page).also{cache[key]=it}
    }
    /** The Personal page cannot change while two homes are shown, so it is read once for each setup. */
    private var pageSerial=-1L;private var pageValue=0
    private val pageForReads:Int get(){
        val serial=raw.getLong(WorkSpace.SERIAL,-1L)
        if(serial!=pageSerial){pageValue=personalPage();pageSerial=serial}
        return pageValue
    }
    private inline fun <reified T> value(key:String,fallback:T,read:(String)->T):T{
        if(!two())return read(key)
        (WorkSpace.virtual(key) as? T)?.let{return it}
        return read(stored(key)?:return fallback)
    }
    override fun getAll():Map<String,*> =raw.all.let{if(it.containsKey(WorkSpace.SERIAL))WorkSpace.view(it) else it}
    override fun getString(key:String,defValue:String?):String? =value(key,defValue){raw.getString(it,defValue)}
    override fun getStringSet(key:String,defValues:MutableSet<String>?):MutableSet<String>? =value(key,defValues){raw.getStringSet(it,defValues)}
    override fun getInt(key:String,defValue:Int)=value(key,defValue){raw.getInt(it,defValue)}
    override fun getLong(key:String,defValue:Long)=value(key,defValue){raw.getLong(it,defValue)}
    override fun getFloat(key:String,defValue:Float)=value(key,defValue){raw.getFloat(it,defValue)}
    override fun getBoolean(key:String,defValue:Boolean)=value(key,defValue){raw.getBoolean(it,defValue)}
    override fun contains(key:String)=if(!two())raw.contains(key) else WorkSpace.virtual(key)!=null||stored(key)?.let(raw::contains)==true
    override fun registerOnSharedPreferenceChangeListener(listener:SharedPreferences.OnSharedPreferenceChangeListener)=raw.registerOnSharedPreferenceChangeListener(listener)
    override fun unregisterOnSharedPreferenceChangeListener(listener:SharedPreferences.OnSharedPreferenceChangeListener)=raw.unregisterOnSharedPreferenceChangeListener(listener)
    override fun edit():SharedPreferences.Editor=if(!two())raw.edit() else Scoped(raw.edit())
    private inner class Scoped(private val editor:SharedPreferences.Editor):SharedPreferences.Editor{
        private fun at(key:String,change:(String)->Unit):SharedPreferences.Editor{stored(key)?.let(change);return this}
        override fun putString(key:String,value:String?)=at(key){editor.putString(it,value)}
        override fun putStringSet(key:String,values:MutableSet<String>?)=at(key){editor.putStringSet(it,values)}
        override fun putInt(key:String,value:Int)=at(key){editor.putInt(it,value)}
        override fun putLong(key:String,value:Long)=at(key){editor.putLong(it,value)}
        override fun putFloat(key:String,value:Float)=at(key){editor.putFloat(it,value)}
        override fun putBoolean(key:String,value:Boolean)=at(key){editor.putBoolean(it,value)}
        override fun remove(key:String)=at(key){editor.remove(it)}
        override fun clear():SharedPreferences.Editor=throw UnsupportedOperationException("Clearing both homes is not supported")
        override fun commit()=editor.commit()
        override fun apply()=editor.apply()
    }
}
