package com.goreecloud.launcher

import java.io.ByteArrayOutputStream
import java.util.Properties

/**
 * How both homes looked at one moment, kept on this phone only: the starting point after setup, and copies before large changes.
 * Unlike a layout file it also holds Work, widgets and wallpapers, so it never leaves the phone.
 * What a reset must not touch is never written: app locks, hidden apps, favorites, history, search and weather settings, keys and accounts.
 */
internal object SavedLayout {
    const val LIMIT=1024*1024
    private const val FORMAT="goreecloud-launcher-version-1"
    enum class Why{SETUP,CHOSEN,RESET,EARLIER,FILE,PAGE,UPDATE}
    data class Copy(val time:Long,val why:Why,val build:Int,val values:Map<String,Any>)

    /** Kept out although a layout file may contain them, because they are not about how Home looks. */
    private fun personal(key:String)=key=="hidden"||key=="favorites"||key=="launcher_layout_mode"||key.startsWith("search_")
    private val widget=Regex("widget_(extra[2-5]?_)?((height|cell)_)?[0-7]|widget_bottom_[0-7]")
    private val wallpaper=setOf(false,true).flatMap{listOf(HomeWallpaper.key(it),HomeWallpaper.dimKey(it),HomeWallpaper.placeKey(it))}.toSet()
    private val work=Regex(Regex.escape(WorkSpace.PREFIX)+"[a-z0-9_]{1,80}")
    fun owns(key:String)=!personal(key)&&key!=WorkSpace.ACTIVE&&(LayoutBackup.ownedKey(key)||key in wallpaper||widget.matches(key)||isWork(key))
    private fun isWork(key:String)=work.matches(key)
    /** The serial says which Work profile a copy is about. It is never written back. */
    fun values(raw:Map<String,*>):Map<String,Any> =buildMap{
        for((key,value)in raw)if((owns(key)||key==WorkSpace.SERIAL)&&(value is String||value is Int||value is Boolean||value is Long))put(key,value)
    }
    fun encode(copy:Copy):ByteArray{
        val p=Properties();p.setProperty("format",FORMAT);p.setProperty("time",copy.time.toString());p.setProperty("why",copy.why.name);p.setProperty("build",copy.build.toString())
        for((key,value)in copy.values)p.setProperty(when(value){is String->"s:";is Int->"i:";is Boolean->"b:";is Long->"l:";else->error("Unknown value")}+key,value.toString())
        return ByteArrayOutputStream().also{p.store(it,null)}.toByteArray().also{require(it.size<=LIMIT){"Too large"}}
    }
    fun decode(bytes:ByteArray):Copy{
        require(bytes.size in 1..LIMIT){"Too large"}
        val p=Properties().apply{load(bytes.inputStream())}
        require(p.getProperty("format")==FORMAT){"Unknown format"}
        val head=setOf("format","time","why","build")
        val values=buildMap<String,Any>{
            for(name in p.stringPropertyNames()-head){
                val key=name.drop(2);val text=p.getProperty(name);require(owns(key)||key==WorkSpace.SERIAL){"Unknown entry"}
                put(key,when(name.take(2)){"s:"->text;"i:"->text.toInt();"l:"->text.toLong();"b:"->text.toBooleanStrict();else->error("Unknown value")})
            }
        }
        return Copy(p.getProperty("time").toLong(),Why.valueOf(p.getProperty("why")),p.getProperty("build").toInt(),values)
    }

    /**
     * What to save so that Home looks like [copy] again. A Work home changes only when the copy is about the same Work profile; otherwise it stays as it is.
     * [gone] names apps that Android says are no longer installed. [widgetAlive] says whether a widget still exists.
     */
    fun restore(raw:Map<String,*>,copy:Copy,gone:(String)->Boolean,widgetAlive:(Int)->Boolean):WorkSpace.Change{
        val serial=WorkSpace.serial(raw);val same=serial!=null&&WorkSpace.serial(copy.values)==serial
        fun touched(key:String)=owns(key)&&(same||!isWork(key))
        // Without the same Work profile, Work icons on Personal pages of the copy would point to nothing.
        fun keep(item:String)=item.startsWith("folder:")||PinnedShortcuts.isPin(item)||(if(WorkSpace.isWork(item))serial!=null&&WorkSpace.owns(item,serial)&&!gone(item) else !gone(item))
        val put=copy.values.filterKeys(::touched).toMutableMap()
        for(prefix in listOf("",WorkSpace.PREFIX))for(page in 0 until Workspace.MAX_PAGES){
            val pageKey=prefix+Workspace.pageKey(page);val tiles=Workspace.decode(put[pageKey] as? String?:continue)
            val slots=prefix+WorkspaceSlots.key(page);val cells=(put[slots] as? String)?.let{WorkspaceSlots.indices(it,tiles.size)}
            val folders=tiles.filter{it.startsWith("folder:")}.associateWith{Workspace.decode(put["members_$it"] as? String?:"").filter(::keep)}
            folders.forEach{(id,members)->put["members_$id"]=members.joinToString("\n")}
            val kept=tiles.indices.filter{if(tiles[it] in folders)folders.getValue(tiles[it]).isNotEmpty() else keep(tiles[it])}
            put[pageKey]=kept.joinToString("\n"){tiles[it]}
            if(cells!=null)put[slots]=kept.joinToString(","){cells[it].toString()} else put.remove(slots)
        }
        for(key in listOf("dock",WorkSpace.DOCK))(put[key] as? String)?.let{put[key]=it.lines().filter{item->item.isBlank()||keep(item)}.joinToString("\n")}
        for((key,id)in widgets(put))if(!widgetAlive(id))put.remove(key)
        return WorkSpace.Change(put,raw.keys.filter(::touched).toSet()-put.keys)
    }
    /** A copy without anything of the Work profile. Work apps and shortcuts on Personal pages leave with it. */
    fun withoutWork(copy:Copy):Copy{
        val values=copy.values.filterKeys{!isWork(it)&&it!=WorkSpace.SERIAL}
        val change=restore(emptyMap<String,Any>(),copy.copy(values=values),{false},{true});return copy.copy(values=change.put)
    }
    private val widgetId=Regex("(${Regex.escape(WorkSpace.PREFIX)})?widget_(extra[2-5]?_)?[0-7]")
    /** Every widget a layout refers to, by the setting that names it. */
    fun widgets(values:Map<String,*>):Map<String,Int> =buildMap{for((key,value)in values)if(widgetId.matches(key)&&value is Int&&value>=0)put(key,value)}

    data class Difference(val apps:Int,val folders:List<String>,val wallpapers:List<String>,val lostWidgets:Int,val other:Boolean)
    /** What the person is told before a copy is used. */
    fun difference(raw:Map<String,*>,copy:Copy,change:WorkSpace.Change):Difference{
        val now=values(raw);val then=now-change.remove+change.put
        fun places(all:Map<String,*>)=buildSet{
            for(prefix in listOf("",WorkSpace.PREFIX))for(page in 0 until Workspace.MAX_PAGES){
                val tiles=Workspace.decode(all[prefix+Workspace.pageKey(page)] as? String?:"");val cells=WorkspaceSlots.indices(all[prefix+WorkspaceSlots.key(page)] as? String?:"",tiles.size)
                tiles.forEachIndexed{index,item->if(!item.startsWith("folder:"))add("$prefix$page/${cells?.get(index)?:index}/$item")}
            }
            for(key in listOf("dock",WorkSpace.DOCK))(all[key] as? String).orEmpty().lines().forEachIndexed{index,item->if(item.isNotBlank())add("$key/$index/$item")}
        }
        fun folders(all:Map<String,*>)=all.keys.filter{it.startsWith("members_folder:")}.map{it.removePrefix("members_")}.toSet()
        val was=folders(now);val back=(folders(then)-was).mapNotNull{then["name_$it"] as? String}.sorted()
        val looks=listOf(false,true).filter{HomeWallpaper.key(it) in change.put||HomeWallpaper.key(it) in change.remove}
            .filter{HomeWallpaper.choice(now,it)!=HomeWallpaper.choice(then,it)}.map{HomeWallpaper.choice(then,it)}
        val lost=widgets(copy.values).count{(key,_)->key !in change.put&&(WorkSpace.serial(raw)==WorkSpace.serial(copy.values)||!isWork(key))}
        return Difference((places(then)-places(now)).size,back,looks,lost,now!=then)
    }

    /** Which copies stay: the starting point always, and the newest [count] of the others. */
    const val KEPT=10
    fun surplus(copies:List<Copy>,count:Int=KEPT)=copies.filter{it.why!=Why.SETUP&&it.why!=Why.CHOSEN}.sortedByDescending{it.time}.drop(count)
    fun start(copies:List<Copy>)=copies.filter{it.why==Why.SETUP||it.why==Why.CHOSEN}.maxByOrNull{it.time}
}
