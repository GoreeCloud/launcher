package com.goreecloud.launcher

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Properties

/** Portable, bounded, non-executable settings format. Widget host IDs are deliberately excluded. */
internal object LayoutBackup {
    const val LIMIT = 262144
    private const val FORMAT = "goreecloud-launcher-layout-1"
    private val folderId = Regex("folder:[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
    private val component = Regex("[A-Za-z0-9_.]+/[A-Za-z0-9_.$]+")
    private val shapes = IconMask.values.toSet()
    private val gestures = SetupOptions.gestures.toSet()
    private val sorts = DrawerOrganization.sortLabels.keys
    private val ints = mapOf("page_count" to 1..8, "dock_pages" to 1..DockLayout.MAX_PAGES, "dock_slots" to DockLayout.slotRange, "columns" to HomeDefaults.columnRange, HomeLayout.GAP_KEY to HomeLayout.gapRange, HomeLayout.ROW_GAP_KEY to HomeLayout.gapRange, "rows" to HomeDefaults.rowRange, "drawer_rows" to HomeDefaults.rowRange, "drawer_columns" to HomeDefaults.columnRange, "icon_size" to 40..56, "dock_icon_size" to 40..56,FolderPreferences.COLUMNS to FolderPreferences.columnRange,FolderPreferences.OPACITY to FolderPreferences.opacityRange,FolderPreferences.ROWS to FolderPreferences.rowRange)+HomeCompanions.placementKeys.associateWith{0 until Workspace.MAX_PAGES}
    private val bools = setOf("labels","dock_labels","light_drawer","show_clock","show_dock","drawer_categories","drawer_search","search_apps_enabled","search_contacts_enabled","search_shortcuts_enabled","search_web_enabled","search_calculator_enabled","search_actions_enabled","search_standard_badges","search_result_filters",HomeMotion.ICONS,HomeMotion.WIDGETS)+HomeCompanions.portable+FolderPreferences.bools+SearchConversions.preferenceKeys
    private val enums = mapOf(HomeSurface.GLANCE_KEY to HomeSurface.glance.keys, "icon_shape" to shapes, "dock_style" to DockLayout.styles.keys, DrawerSurface.KEY to DrawerSurface.styles.keys, "swipe_up" to gestures, "swipe_down" to gestures, "double_tap" to gestures, "drawer_sort" to sorts, "home_mode" to UsageRank.modes, "search_mode" to (SearchPresentation.modes.keys+"drawer"), "home_search_position" to SearchPresentation.positions.keys,"search_result_order" to SearchOrder.labels.keys)+FolderPreferences.enums
    private fun allowedApp(s:String) = s.length <= 300 && component.matches(s) && !PinnedShortcuts.isPin(s)
    /** Work apps and shortcuts that other apps added mean something on this phone only. */
    private fun stays(s:String) = ProfileHomePins.valid(s) || PinnedShortcuts.isPin(s)
    private fun portable(s:Any?) = (s as? String ?: "").let{list->if(list.isEmpty())list else list.split("\n").filterNot(::stays).joinToString("\n")}
    private fun entries(s:String, limit:Int, predicate:(String)->Boolean): List<String> {
        if(s.isEmpty()) return emptyList()
        val list=s.split("\n")
        require(list.size<=limit && list.distinct().size==list.size && list.all(predicate)){"Invalid shortcut list"}
        return list
    }
    fun encode(prefs:Map<String, *>):ByteArray {
        val count=HomeDefaults.pageCount(prefs)
        val p=Properties()
        p.setProperty("format",FORMAT)
        p.setProperty("page_count",count.toString())
        val folders=mutableSetOf<String>()
        for(i in 0 until count) {
            val key=Workspace.pageKey(i)
            val original=entries(prefs[key] as? String ?: "",Workspace.MAX_TILES){allowedApp(it)||folderId.matches(it)||stays(it)}
            val kept=original.filterNot(::stays)
            val value=kept.joinToString("\n")
            p.setProperty(key,value)
            (prefs[HomePageSettings.nameKey(i)] as? String)?.let{p.setProperty(HomePageSettings.nameKey(i),it)}
            (prefs[WorkspaceSlots.key(i)] as? String)?.let{raw->
                val indices=WorkspaceSlots.indices(raw,original.size)?:error("Invalid shortcut positions")
                p.setProperty(WorkspaceSlots.key(i),indices.filterIndexed{index,_->!stays(original[index])}.joinToString(","))
            }
            folders += value.lineSequence().filter { folderId.matches(it) }.toList()
        }
        for(key in listOf(HomePageSettings.DEFAULT_KEY,HomePageSettings.PRIMARY_KEY)){
            val value=prefs[key]?:if(HomeDefaults.freshWorkspace(prefs))HomeDefaults.primaryPage(prefs) else null
            value?.let{p.setProperty(key,it.toString())}
        }
        for(key in listOf("dock","hidden")) p.setProperty(key,portable(prefs[key]))
        (prefs["favorites"] as? String)?.let { p.setProperty("favorites",it) }
        for(id in folders) for(prefix in listOf("name_","members_")) p.setProperty(prefix+id,if(prefix=="members_")portable(prefs[prefix+id]) else prefs[prefix+id] as? String ?: "")
        for(key in (ints.keys+bools+enums.keys+HomeCompanions.cellKeys)-"page_count") prefs[key]?.let { p.setProperty(key,it.toString()) }
        (prefs["icon_pack"] as? String)?.let { p.setProperty("icon_pack",it) }
        prefs.filterKeys(Personalization::owns).forEach { (key,value) ->
            require(value is String && Personalization.valid(key,value)){"Invalid app preference"}
            p.setProperty(key,value)
        }
        val bytes=ByteArrayOutputStream().also { p.store(it,"GoreeCloud Launcher layout; contains local app identifiers") }.toByteArray()
        decode(bytes)
        return bytes
    }
    fun decode(bytes:ByteArray):Map<String,Any> {
        require(bytes.size in 1..LIMIT){"Backup exceeds size limit"}
        val p=object:Properties(){
            override fun put(key:Any,value:Any):Any? {
                require(!containsKey(key)){"Duplicate backup field"}
                return super.put(key,value)
            }
        }.apply { load(ByteArrayInputStream(bytes)) }
        require(p.getProperty("format")==FORMAT){"Unsupported backup format"}
        val count=p.getProperty("page_count")?.toIntOrNull()
        require(count!=null && count in 1..8){"Invalid page count"}
        val out=linkedMapOf<String,Any>("page_count" to count)
        for(key in listOf(HomePageSettings.DEFAULT_KEY,HomePageSettings.PRIMARY_KEY))if(p.containsKey(key)){
            val index=p.getProperty(key).toIntOrNull()
            require(index!=null&&index in 0 until count){"Invalid home page index"}
            out[key]=index
        }
        val folders=mutableSetOf<String>()
        for(i in 0 until count){
            val key=Workspace.pageKey(i)
            val v=p.getProperty(key) ?: error("Missing page")
            val values=entries(v,Workspace.MAX_TILES){allowedApp(it)||folderId.matches(it)}
            for(id in values.filter{folderId.matches(it)}) require(folders.add(id)){"Duplicate folder reference"}
            out[key]=v
            val nameKey=HomePageSettings.nameKey(i)
            if(p.containsKey(nameKey)){
                val name=p.getProperty(nameKey);require(HomePageSettings.validName(name)){"Invalid page name"};out[nameKey]=name
            }
            val slots=WorkspaceSlots.key(i)
            if(p.containsKey(slots)){val raw=p.getProperty(slots);require(WorkspaceSlots.indices(raw,values.size)!=null){"Invalid shortcut positions"};out[slots]=raw}
        }
        for(key in listOf("dock","hidden")){
            val v=p.getProperty(key)?:error("Missing shortcut list")
            entries(v,if(key=="dock")DockLayout.MAX_APPS else 2000,::allowedApp);out[key]=v
        }
        if(p.containsKey("favorites")){val v=p.getProperty("favorites");entries(v,DrawerOrganization.FAVORITES_LIMIT,::allowedApp);out["favorites"]=v}
        for(id in folders){
            val name=p.getProperty("name_$id")?:error("Missing folder name")
            require(name.isNotBlank()&&name.length<=40&&name.none{it.isISOControl()}){"Invalid folder name"}
            val members=p.getProperty("members_$id")?:error("Missing folder members")
            require(entries(members,40,::allowedApp).isNotEmpty()){"Empty folder"}
            out["name_$id"]=name;out["members_$id"]=members
        }
        for((key,range) in ints) if(key!="page_count"&&p.containsKey(key)){
            val n=p.getProperty(key).toIntOrNull();require(n!=null&&n in range){"Invalid numeric preference"}
            if(key=="icon_size"||key=="dock_icon_size")require(n in DockLayout.iconSizes)
            if(key in HomeCompanions.placementKeys)require(n in 0 until count){"Invalid default folder page"}
            out[key]=n
        }
        for(key in bools)if(p.containsKey(key)){
            val v=p.getProperty(key);require(v=="true"||v=="false"){"Invalid boolean"};out[key]=v=="true"
        }
        for(key in HomeCompanions.cellKeys)if(p.containsKey(key)){
            val v=p.getProperty(key);require(HomeGrid.parse(v)?.encode()==v){"Invalid default item position"};out[key]=v
        }
        for((key,values)in enums)if(p.containsKey(key)){
            val v=p.getProperty(key);require(v in values){"Invalid option"};out[key]=v
        }
        if(p.containsKey("icon_pack")){
            val v=p.getProperty("icon_pack")
            require(v==""||IconMapping.validPackage(v)){"Invalid icon pack"};out["icon_pack"]=v
        }
        val overrides=p.stringPropertyNames().filter(Personalization::owns)
        require(overrides.size<=Personalization.MAX_OVERRIDES){"Too many app preferences"}
        for(key in overrides){
            val value=p.getProperty(key)
            require(Personalization.valid(key,value)){"Invalid app preference"}
            out[key]=value
        }
        // Legacy v0.19.1 backups remain importable, but never restore a search provider.
        val legacyEngine=if(p.containsKey("search_web_engine")){
            require(p.getProperty("search_web_engine") in setOf("duckduckgo","brave","google","bing")){"Invalid legacy search engine"}
            setOf("search_web_engine")
        }else emptySet()
        // Builds 62 to 69 could save an alternative Home layout. It no longer exists, so it is checked and ignored.
        val legacyLayout=if(p.containsKey("launcher_layout_mode")){
            require(p.getProperty("launcher_layout_mode") in setOf("standard","search_only","apps_only")){"Invalid legacy layout"}
            setOf("launcher_layout_mode")
        }else emptySet()
        require(p.stringPropertyNames()==out.keys+"format"+legacyEngine+legacyLayout){"Unexpected backup fields"}
        return out
    }
    fun ownedKey(key:String):Boolean = key=="home"||key=="dock"||key=="hidden"||key=="favorites"||key=="icon_pack"||key=="search_web_engine"||key=="launcher_layout_mode"||key in ints||key in bools||key in enums||key in HomeCompanions.cellKeys||
        HomePageSettings.owns(key)||Regex("home_page_[1-7]").matches(key)||Regex("home_slots_[0-7]").matches(key)||key.startsWith("name_folder:")||key.startsWith("members_folder:")||Personalization.owns(key)
}
