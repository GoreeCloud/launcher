package com.goreecloud.launcher

/** Setup is a draft until Finish; only this allowlist is written. No workspace or widget data. */
internal data class SetupOptions(
    val rows:Int=HomeDefaults.ROWS,val columns:Int=HomeDefaults.COLUMNS,
    val drawerRows:Int=HomeDefaults.ROWS,val drawerColumns:Int=HomeDefaults.COLUMNS,
    val homeMode:String="manual",val light:Boolean=true,val labels:Boolean=true,
    val dock:Boolean=true,val categories:Boolean=false,val search:Boolean=false,
    val shape:String="original",val iconSize:Int=48,
    val up:String="drawer",val down:String=SearchPresentation.DEFAULT_SWIPE_DOWN,val doubleTap:String="none",
    val dockSlots:Int=DockLayout.DEFAULT_SLOTS,val layoutMode:String=LauncherLayoutMode.STANDARD
){
    fun values():Map<String,Any> = mapOf(
        LauncherLayoutMode.KEY to LauncherLayoutMode.sanitize(layoutMode),
        "rows" to rows.coerceIn(HomeDefaults.rowRange),"columns" to columns.coerceIn(HomeDefaults.columnRange),
        "drawer_rows" to drawerRows.coerceIn(HomeDefaults.rowRange),"drawer_columns" to drawerColumns.coerceIn(HomeDefaults.columnRange),
        "home_mode" to homeMode.takeIf{it in UsageRank.modes}.orEmpty().ifBlank{"manual"},
        "light_drawer" to light,"labels" to labels,"show_dock" to dock,"dock_slots" to DockLayout.slots(dockSlots),"drawer_categories" to categories,"drawer_search" to false,
        "icon_shape" to shape.takeIf{it in shapes}.orEmpty().ifBlank{"original"},
        "icon_size" to iconSize.takeIf{it in sizes}.let{it?:48},
        "swipe_up" to up.takeIf{it in gesturesFor("swipe_up")}.orEmpty().ifBlank{"drawer"},
        "swipe_down" to (down.takeIf{it in gestures}?:SearchPresentation.DEFAULT_SWIPE_DOWN),
        "double_tap" to doubleTap.takeIf{it in gesturesFor("double_tap")}.orEmpty().ifBlank{"none"})
    companion object {
        val shapes=listOf("original","rounded","circle","square")
        val sizes=listOf(40,48,56)
        val gestures=listOf("drawer","search","edit","settings","device_settings","wallpapers","notification_access","none")
        fun gestureLabel(action:String)=when(action){
            "drawer"->"App drawer";"search"->"Universal Search";"edit"->"Home Editor";"settings"->"Launcher Settings"
            "device_settings"->"Android settings";"wallpapers"->"Wallpapers";"notification_access"->"Notification access"
            else->"No action"
        }
        fun gesturesFor(setting:String)=if(setting=="swipe_down")gestures else gestures.filterNot{it=="search"}
        fun from(p:Map<String,*>):SetupOptions {
            fun i(key:String,default:Int)=p[key] as? Int?:default
            fun b(key:String,default:Boolean)=p[key] as? Boolean?:default
            fun s(key:String,default:String)=p[key] as? String?:default
            return SetupOptions(i("rows",6).coerceIn(HomeDefaults.rowRange),i("columns",5).coerceIn(HomeDefaults.columnRange),
                i("drawer_rows",6).coerceIn(HomeDefaults.rowRange),i("drawer_columns",5).coerceIn(HomeDefaults.columnRange),
                s("home_mode","manual").takeIf{it in UsageRank.modes}?:"manual",b("light_drawer",true),b("labels",true),
                b("show_dock",true),b("drawer_categories",false),false,
                s("icon_shape","original").takeIf{it in shapes}?:"original",i("icon_size",48).takeIf{it in sizes}?:48,
                s("swipe_up","drawer").takeIf{it in gesturesFor("swipe_up")}?:"drawer",s("swipe_down",SearchPresentation.DEFAULT_SWIPE_DOWN).takeIf{it in gestures}?:SearchPresentation.DEFAULT_SWIPE_DOWN,s("double_tap","none").takeIf{it in gesturesFor("double_tap")}?: "none",DockLayout.slots(i("dock_slots",DockLayout.DEFAULT_SLOTS)),LauncherLayoutMode.from(p))
        }
        fun shouldShow(p:Map<String,*>)=p["home_onboarding_done"]!=true
        fun fresh(p:Map<String,*>)=p["seeded"]!=true&&!p.containsKey("home")&&!p.containsKey("dock")
    }
}
