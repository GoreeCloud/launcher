package com.goreecloud.launcher
import android.content.SharedPreferences
import org.junit.Assert.*
import org.junit.Test

class WorkSpaceTest {
    private fun work(name:String,serial:Long=10)=SearchDiscovery.profileKey("org.example.$name/.Main",serial)
    private fun app(name:String)="org.example.$name/.Main"
    private val folder="folder:11111111-1111-1111-1111-111111111111"
    private val personal=mapOf<String,Any?>("seeded" to true,"page_count" to 3,HomePageSettings.PRIMARY_KEY to 1,HomePageSettings.DEFAULT_KEY to 2,
        "home" to app("left"),"home_slots_0" to "4","home_page_1" to listOf(app("a"),work("mail"),app("b"),folder).joinToString("\n"),"home_slots_1" to "0,1,7,9",
        "home_page_2" to app("right"),"widget_1" to 41,"widget_cell_1" to "0,0,5,2","widget_2" to 42,"dock" to app("phone"),"hidden" to work("secret")+"\n"+app("hid"),
        "name_$folder" to "Tools","members_$folder" to app("a"),"home_mode" to "manual",
        "local_launch_history" to UsageRank.encode(mapOf(work("mail") to UsageRank.Record(3,5),app("a") to UsageRank.Record(1,2))))
    private fun apply(raw:Map<String,*>,change:WorkSpace.Change)=(raw-change.remove+change.put)

    /** In-memory store with the platform's semantics for the calls the launcher uses. */
    private class Memory(val map:MutableMap<String,Any?>):SharedPreferences{
        override fun getAll():Map<String,*> =map.toMap()
        override fun getString(k:String,d:String?)=if(k in map)map[k] as String? else d
        @Suppress("UNCHECKED_CAST") override fun getStringSet(k:String,d:MutableSet<String>?)=if(k in map)map[k] as MutableSet<String>? else d
        override fun getInt(k:String,d:Int)=if(k in map)map[k] as Int else d
        override fun getLong(k:String,d:Long)=if(k in map)map[k] as Long else d
        override fun getFloat(k:String,d:Float)=if(k in map)map[k] as Float else d
        override fun getBoolean(k:String,d:Boolean)=if(k in map)map[k] as Boolean else d
        override fun contains(k:String)=k in map
        override fun registerOnSharedPreferenceChangeListener(l:SharedPreferences.OnSharedPreferenceChangeListener)=Unit
        override fun unregisterOnSharedPreferenceChangeListener(l:SharedPreferences.OnSharedPreferenceChangeListener)=Unit
        override fun edit()=object:SharedPreferences.Editor{
            private val changes=mutableListOf<()->Unit>()
            private fun set(k:String,v:Any?)=apply{changes+={if(v==null)map.remove(k) else map[k]=v}}
            override fun putString(k:String,v:String?)=set(k,v)
            override fun putStringSet(k:String,v:MutableSet<String>?)=set(k,v)
            override fun putInt(k:String,v:Int)=set(k,v)
            override fun putLong(k:String,v:Long)=set(k,v)
            override fun putFloat(k:String,v:Float)=set(k,v)
            override fun putBoolean(k:String,v:Boolean)=set(k,v)
            override fun remove(k:String)=set(k,null)
            override fun clear()=apply{changes+={map.clear()}}
            override fun commit():Boolean{changes.forEach{it()};return true}
            override fun apply(){commit()}
        }
    }

    @Test fun oneProfileReadsAndWritesPassThrough(){
        val raw=Memory(personal.toMutableMap());val prefs=ScopedPreferences(raw)
        assertEquals(raw.all,prefs.all)
        prefs.edit().putInt("page_count",5).putString("home_page_4","").commit()
        assertEquals(5,raw.getInt("page_count",0));assertTrue(raw.contains("home_page_4"))
    }
    @Test fun workPinsMoveAndEveryPersonalPositionIsKept(){
        val change=WorkSpace.create(personal,10,listOf(work("mail"),work("chat")),listOf(work("chat")),5)
        val raw=apply(personal,change)
        assertEquals(listOf(app("a"),app("b"),folder).joinToString("\n"),raw["home_page_1"]);assertEquals("0,7,9",raw["home_slots_1"])
        for(key in listOf("home","home_slots_0","home_page_2","widget_1","widget_2","widget_cell_1","dock","page_count",HomePageSettings.PRIMARY_KEY,HomePageSettings.DEFAULT_KEY,"members_$folder","home_mode"))
            assertEquals(key,personal[key],raw[key])
        assertEquals(work("mail"),raw[WorkSpace.PREFIX+"home"]);assertEquals("manual",raw[WorkSpace.MODE]);assertEquals(work("chat"),raw[WorkSpace.DOCK])
        assertEquals("frequent",WorkSpace.create(personal-"home_page_1",10,emptyList(),emptyList(),5).put[WorkSpace.MODE])
    }
    @Test fun twoHomesNeverTouchHiddenPersonalPages(){
        val raw=Memory(apply(personal,WorkSpace.create(personal,10,emptyList(),emptyList(),5)).toMutableMap());val before=raw.all
        val prefs=ScopedPreferences(raw)
        assertEquals(2,HomeDefaults.pageCount(prefs.all));assertEquals(0,HomeDefaults.primaryPage(prefs.all));assertEquals(0,HomeDefaults.defaultPage(prefs.all))
        assertEquals(before["home_page_1"],prefs.getString("home",null));assertEquals(41,prefs.getInt("widget_0",-1));assertEquals(-1,prefs.getInt("widget_1",-1))
        assertEquals(work("mail"),prefs.getString("home_page_1",null));assertEquals(prefs.all["home_page_1"],prefs.getString("home_page_1",null))
        assertFalse(prefs.contains("home_page_2"));assertFalse(prefs.all.containsKey("home_page_2"))
        val editor=prefs.edit()
        for(page in 0 until Workspace.MAX_PAGES)for(key in PageOrder.keys(page))editor.remove(key)
        editor.putInt("page_count",7).putInt(HomePageSettings.PRIMARY_KEY,1).putString("home",app("new")).putInt("widget_1",77).putString("home_page_5","x").commit()
        for(key in listOf("home","home_slots_0","home_page_2","widget_2","page_count",HomePageSettings.PRIMARY_KEY))assertEquals(key,before[key],raw.all[key])
        assertEquals(app("new"),raw.all["home_page_1"]);assertEquals(77,raw.all[WorkSpace.PREFIX+"widget_0"]);assertFalse(raw.contains("home_page_5"))
        assertEquals(listOf(77),WorkSpace.widgetIds(raw.all))
        assertThrows(UnsupportedOperationException::class.java){prefs.edit().clear()}
    }
    @Test fun viewAndSingleReadsAgreeForEveryKey(){
        val raw=Memory(apply(personal,WorkSpace.create(personal,10,emptyList(),emptyList(),5)).toMutableMap());val prefs=ScopedPreferences(raw)
        prefs.edit().putBoolean(WorkSpace.FOLDER,false).putString(HomeCompanions.cellKey(WorkSpace.FOLDER),"1,1,1,1").putInt(HomeCompanions.pageKey(HomeCompanions.GLANCE),1).commit()
        for((key,value)in prefs.all){
            assertTrue(key,prefs.contains(key))
            when(value){is String->assertEquals(key,value,prefs.getString(key,null));is Int->assertEquals(key,value,prefs.getInt(key,-9));is Long->assertEquals(key,value,prefs.getLong(key,-9));is Boolean->assertEquals(key,value,prefs.getBoolean(key,!value))}
        }
        assertFalse(HomeCompanions.enabled(prefs.all,WorkSpace.FOLDER));assertEquals(1,HomeCompanions.page(prefs.all,HomeCompanions.GLANCE))
        assertFalse("Placement in the two-home view changed the earlier layout",raw.contains(HomeCompanions.pageKey(HomeCompanions.GLANCE)))
    }
    @Test fun portableBackupHasNoWorkData(){
        val raw=apply(personal,WorkSpace.create(personal,10,listOf(work("mail"),work("chat")),listOf(work("chat")),5))
        val text=LayoutBackup.encode(raw-"hidden"+("hidden" to "")).toString(Charsets.ISO_8859_1)
        assertFalse(text.contains("work_")||text.contains("profile\\:")||text.contains("profile:")||text.contains(WorkSpace.FOLDER))
        assertFalse(LayoutBackup.ownedKey(WorkSpace.SERIAL)||LayoutBackup.ownedKey(WorkSpace.DOCK)||LayoutBackup.ownedKey(WorkSpace.PREFIX+"home")||LayoutBackup.ownedKey(WorkSpace.FOLDER))
    }
    @Test fun removalErasesWorkAndReturnsEveryPersonalPage(){
        val created=apply(personal,WorkSpace.create(personal,10,listOf(work("chat")),listOf(work("chat")),5))
        val used=created+(WorkSpace.PREFIX+"widget_0" to 90)+(WorkSpace.PREFIX+"home" to work("mail")+"\nfolder:22222222-2222-2222-2222-222222222222")+
            ("members_folder:22222222-2222-2222-2222-222222222222" to work("mail"))+("name_folder:22222222-2222-2222-2222-222222222222" to "W")
        val raw=apply(used,WorkSpace.erase(used,10))
        assertTrue(raw.keys.none{it.startsWith(WorkSpace.PREFIX)||it==WorkSpace.SERIAL});assertTrue(raw.values.none{it is String&&it.contains("profile:10:")})
        assertFalse(raw.containsKey("members_folder:22222222-2222-2222-2222-222222222222"));assertEquals(personal["members_$folder"],raw["members_$folder"])
        assertEquals(3,HomeDefaults.pageCount(raw));for(key in listOf("home","home_slots_0","home_page_2","widget_1","widget_2","dock"))assertEquals(key,personal[key],raw[key])
        assertEquals(app("hid"),raw["hidden"]);assertEquals(setOf(app("a")),UsageRank.decode(raw["local_launch_history"] as String).keys)
        // A different related profile is not this Work profile.
        assertTrue(apply(mapOf("hidden" to work("x",11)),WorkSpace.erase(mapOf("hidden" to work("x",11)),10))["hidden"]==work("x",11))
    }
    @Test fun nothingCrossesBetweenHomes(){
        assertTrue(WorkSpace.sameHome(true,true,true));assertTrue(WorkSpace.sameHome(false,null,false));assertTrue(WorkSpace.sameHome(null,false,false))
        for((item,from,to)in listOf(Triple(true,true,false),Triple(false,false,true),Triple(null,true,false),Triple(true,null,false),Triple(false,null,true)))assertFalse(WorkSpace.sameHome(item,from,to))
    }

    @Test fun historyIsForgottenOnlyForProfilesThatNoLongerExist(){
        val gone="profile:12:p/p.A";val paused="profile:13:p/p.A";val own="p/p.A"
        val history=UsageRank.encode(listOf(gone,paused,own).associateWith{UsageRank.Record(2,5)})
        val raw=mapOf("local_launch_history" to history,SearchDiscovery.HISTORY_KEY to history,"home" to "$gone\n$own")
        val changes=WorkSpace.forgetGone(raw){it==13L}
        assertEquals(setOf("local_launch_history",SearchDiscovery.HISTORY_KEY),changes.keys)
        for(value in changes.values)assertEquals(setOf(paused,own),UsageRank.decode(value).keys)
        assertTrue(WorkSpace.forgetGone(raw){true}.isEmpty());assertTrue(WorkSpace.forgetGone(emptyMap<String,Any>()){false}.isEmpty())
    }

    @Test fun personalItemsStayInPlaceWhenAPageHasNoSavedPositions(){
        val names=listOf(app("a"),work("mail"),app("b"),folder,app("c"),work("chat"),app("d"))
        fun cells(raw:Map<String,*>)=WorkspaceSlots.arrange(Workspace.decode(raw["home_page_1"] as String),raw["home_slots_1"] as? String?:"",raw["rows"] as Int,raw["columns"] as Int)
        for(columns in listOf(4,5))for(slots in listOf(null,"","1,2","3,1,0,8,12,5,6")){
            val raw=personal+mapOf("home_page_1" to names.joinToString("\n"),"home_slots_1" to slots,"rows" to 6,"columns" to columns)
            val before=cells(raw)
            for(change in listOf(WorkSpace.create(raw,10,emptyList(),emptyList(),5),WorkSpace.erase(raw+(WorkSpace.SERIAL to 10L),10))){
                val after=cells(apply(raw,change))
                assertEquals("$columns $slots",before.map{it?.takeUnless(WorkSpace::isWork)},after)
            }
        }
    }
}
