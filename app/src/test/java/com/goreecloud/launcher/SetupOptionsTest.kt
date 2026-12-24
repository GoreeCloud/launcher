package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class SetupOptionsTest {
    @Test fun recommendedPrivateDefaults(){val o=SetupOptions();assertEquals(6,o.rows);assertEquals(5,o.columns);assertEquals("frequent",o.homeMode);assertFalse(o.categories);assertFalse(o.search);assertTrue(o.dock);assertEquals("drawer",o.up)}
    @Test fun legacySearchActivationIsSanitized(){
        val o=SetupOptions.from(mapOf("swipe_up" to "search","double_tap" to "search","drawer_search" to true))
        assertEquals("drawer",o.up);assertEquals("none",o.doubleTap);assertFalse(o.search)
        assertEquals("search",o.down)
        assertFalse("search" in SetupOptions.gesturesFor("swipe_up"))
        assertFalse("search" in SetupOptions.gesturesFor("double_tap"))
        assertTrue("search" in SetupOptions.gesturesFor("swipe_down"))
        assertEquals(false,SetupOptions(search=true).values()["drawer_search"])
    }
    @Test fun lightDefaultAndSavedDarkChoice(){
        assertTrue(SetupOptions().light)
        assertTrue(SetupOptions.from(emptyMap<String,Any>()).light)
        assertFalse(SetupOptions.from(mapOf("light_drawer" to false)).light)
        assertTrue(SetupOptions.from(mapOf("light_drawer" to true)).light)
    }
    @Test fun roundTrip(){val o=SetupOptions(columns=6,homeMode="recent",light=true,dock=false,up="settings",doubleTap="edit");assertEquals(o,SetupOptions.from(o.values()))}
    @Test fun dockSlotsRoundTripAndBackup(){
        for(n in 4..6){
            val setup=SetupOptions(dockSlots=n)
            assertEquals(n,SetupOptions.from(setup.values()).dockSlots)
            assertEquals(n,LayoutBackup.decode(LayoutBackup.encode(setup.values()))["dock_slots"])
        }
        assertEquals(5,SetupOptions.from(emptyMap<String,Any>()).dockSlots)
        assertEquals(5,SetupOptions.from(mapOf("dock_slots" to 8)).dockSlots)
    }
    @Test fun boundedInputs(){val o=SetupOptions.from(mapOf("rows" to 99,"columns" to -1,"home_mode" to "unknown","icon_shape" to "invalid","swipe_up" to "invalid","icon_size" to 72));assertEquals(7,o.rows);assertEquals(4,o.columns);assertEquals("manual",o.homeMode);assertEquals("original",o.shape);assertEquals("drawer",o.up);assertEquals(48,o.iconSize)}
    @Test fun firstLaunchAndLegacy(){assertTrue(SetupOptions.shouldShow(emptyMap<String,Any>()));assertTrue(SetupOptions.fresh(emptyMap<String,Any>()));assertFalse(SetupOptions.shouldShow(mapOf("home_onboarding_done" to true)));assertFalse(SetupOptions.fresh(mapOf("seeded" to true)));assertFalse(SetupOptions.fresh(mapOf("home" to "")))}
    @Test fun setupCannotReplaceWorkspace(){val values=SetupOptions().values();assertTrue(values.keys.all(LayoutBackup::ownedKey));assertFalse(values.keys.any{it=="home"||it=="dock"||it=="page_count"||it.startsWith("widget_")||it.startsWith("home_page_")||it=="local_launch_history"});assertEquals(3,HomeDefaults.pageCount(values))}
    @Test fun rankingIsTheDefaultOnlyForAFreshStart(){assertEquals("frequent",SetupOptions.from(emptyMap<String,Any>()).homeMode);assertEquals("manual",SetupOptions.from(mapOf("seeded" to true)).homeMode)}
    @Test fun setupExtrasSurviveRecreation(){val e=SetupExtras(true,"recent","Full Moon",null,true,false,true);assertEquals(e,SetupExtras.unpack(e.pack()))}
    @Test fun setupColumnsSeedCount(){val o=SetupOptions(columns=6,dock=false);val installed=(1..20).map{"com.app$it/.Main"};val (_,home)=HomeDefaults.select(installed.take(5),installed,emptySet(),o.columns);assertEquals(12,home.size);assertEquals("",HomeDefaults.seedPages(o.values(),home)["home_page_2"])}
}
