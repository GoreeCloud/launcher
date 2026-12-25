package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test

class PinnedShortcutsTest {
    private val pkg="org.example.browser"
    private val app="$pkg/$pkg.Main"
    private val pin=PinnedShortcuts.key(pkg,"site/https://a.example/?q=1\n2",null)
    private val work=PinnedShortcuts.key(pkg,"site",12)
    @Test fun keyIsStableAndLooksLikeTheAppItBelongsTo(){
        assertEquals(pin,PinnedShortcuts.key(pkg,"site/https://a.example/?q=1\n2",null))
        assertNotEquals(pin,PinnedShortcuts.key(pkg,"site/https://a.example/?q=1\n3",null))
        assertNotEquals(PinnedShortcuts.key("$pkg.a","b",null),PinnedShortcuts.key(pkg,"b",null))
        assertTrue(PinnedShortcuts.isPin(pin));assertTrue(PinnedShortcuts.isPin(work));assertFalse(PinnedShortcuts.isPin(app))
        assertEquals(pkg,SearchDiscovery.component(work).substringBefore('/'))
        assertTrue(WorkSpace.isWork(work));assertFalse(WorkSpace.isWork(pin));assertTrue(WorkSpace.owns(work,12));assertFalse(WorkSpace.owns(work,13))
        for(bad in listOf("","folder:$pin","$pkg/pin\$12","$pkg/pin\$"+"g".repeat(24),"$pin\n$pin","profile:x:$pin","profile:-1:$pin","../a/pin\$"+"a".repeat(24)))assertFalse(bad,PinnedShortcuts.isPin(bad))
    }
    @Test fun recordsSurviveAnyTextAndRefuseForeignKeys(){
        val records=listOf(PinnedShortcuts.Record(pin,"site/https://a.example/?q=1\n2","Rezepte\t& more ✓"),PinnedShortcuts.Record(work,"site","Work site"))
        assertEquals(records,PinnedShortcuts.decode(PinnedShortcuts.encode(records)))
        assertEquals(emptyList<PinnedShortcuts.Record>(),PinnedShortcuts.decode(null))
        assertEquals(emptyList<PinnedShortcuts.Record>(),PinnedShortcuts.decode("x\ty\n%zz\ta\tb\n\n"+PinnedShortcuts.encode(listOf(PinnedShortcuts.Record(pin,"another id","A")))))
    }
    @Test fun usedLooksEverywhereButNotAtTheListItself(){
        val saved=PinnedShortcuts.encode(listOf(PinnedShortcuts.Record(pin,"site/https://a.example/?q=1\n2","A")))
        assertEquals(emptySet<String>(),PinnedShortcuts.used(mapOf("home" to app,PinnedShortcuts.STORE to "$saved\n$pin")))
        for(place in listOf("home","home_page_3","dock","members_folder:one",WorkSpace.PREFIX+"home"))assertEquals(place,setOf(pin),PinnedShortcuts.used(mapOf(place to "$app\n$pin","columns" to 5)))
    }
    @Test fun removingTheAppRemovesItsShortcutsInThatProfileOnly(){
        val x=RemovedApps.changes(mapOf("home" to "$pin\n$work\norg.example.a/org.example.a.Main","home_slots_0" to "3,4,5","dock" to pin),pkg,null)
        assertEquals("$work\norg.example.a/org.example.a.Main",x["home"]);assertEquals("4,5",x["home_slots_0"]);assertEquals("",x["dock"])
    }
    @Test fun layoutFilesCarryNoShortcut(){
        val folder="folder:00000000-0000-0000-0000-000000000001"
        val bytes=LayoutBackup.encode(mapOf("page_count" to 1,"home" to "$app\n$pin\n$folder\n$work","home_slots_0" to "1,2,3,4","dock" to "$pin\n$app","members_$folder" to "$app\n$pin","name_$folder" to "Food",
            PinnedShortcuts.STORE to PinnedShortcuts.encode(listOf(PinnedShortcuts.Record(work,"site","Private name")))))
        val text=String(bytes);assertFalse(text.contains("pin$"));assertFalse(text.contains("Private name"))
        val back=LayoutBackup.decode(bytes)
        assertEquals("$app\n$folder",back["home"]);assertEquals("1,3",back["home_slots_0"]);assertEquals(app,back["dock"]);assertEquals(app,back["members_$folder"])
        val forged=text.replace("dock=","dock="+pin.replace("/","/")+"\\n")
        assertThrows(IllegalArgumentException::class.java){LayoutBackup.decode(forged.toByteArray())}
    }
    @Test fun addUsesTheFirstFreePlaceAndMovesNothing(){
        val a="org.example.a/org.example.a.Main";val b="org.example.b/org.example.b.Main"
        val all=mapOf<String,Any?>("page_count" to 2,"columns" to 5,"rows" to 6,"home" to "$a\n$b","home_slots_0" to "20,22",HomeCompanions.GLANCE to false)
        val change=HomePages.add(all,0,pin)!!
        assertEquals("$a\n$b\n$pin",change["home"]);assertEquals("20,22,21",change["home_slots_0"])
        assertEquals(emptyMap<String,String>(),HomePages.add(all+change,0,pin))
        assertEquals(mapOf("home" to "$a\n$b","home_slots_0" to "20,22"),HomePages.remove(all+change,0,pin))
        assertEquals(mapOf("home" to "$b\n$pin","home_slots_0" to "22,21"),HomePages.remove(all+change,0,a))
        assertEquals(emptyMap<String,String>(),HomePages.remove(all,0,pin))
        val empty=HomePages.add(all,1,pin)!!;assertEquals(pin,empty["home_page_1"])
    }
    @Test fun addRefusesAFullPageAndLeavesARankedPageRanked(){
        val many=(1..30).joinToString("\n"){"org.example.n$it/org.example.n$it.Main"}
        val full=mapOf<String,Any?>("page_count" to 1,"columns" to 5,"rows" to 6,"home" to many,"home_slots_0" to (0..29).joinToString(","),HomeCompanions.GLANCE to false)
        assertNull(HomePages.add(full,0,pin))
        val ranked=mapOf<String,Any?>("page_count" to 1,"columns" to 5,"rows" to 6,"home" to app,"home_slots_0" to "4","home_mode" to "frequent")
        val change=HomePages.add(ranked,0,pin)!!
        assertTrue(HomePages.ranked(ranked,0));assertFalse("home_mode" in change);assertEquals("$app\n$pin",change["home"])
    }
}
