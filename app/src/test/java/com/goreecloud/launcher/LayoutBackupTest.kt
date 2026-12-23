package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class LayoutBackupTest {
    private val id="folder:12345678-1234-1234-1234-123456789abc"
    private val values=mapOf("page_count" to 2,"home" to "com.a/.Main\n$id","home_page_1" to "com.b/.Other","dock" to "com.c/.Main","hidden" to "com.d/.Main","name_$id" to "Family","members_$id" to "com.a/.Main","icon_shape" to "circle","show_clock" to false,"widget_0" to 991,"pending_widget" to 999)
    @Test fun roundTrip() {
        val result=LayoutBackup.decode(LayoutBackup.encode(values))
        assertEquals(values.filterKeys{!it.startsWith("widget_")&&!it.startsWith("pending_")},result)
    }
    @Test fun searchSourcePreferencesOnly(){
        val result=LayoutBackup.decode(LayoutBackup.encode(values+mapOf("search_apps_enabled" to false,"search_contacts_enabled" to false,"search_web_enabled" to true,"openrouter_token" to "synthetic-not-exported")))
        assertEquals(false,result["search_apps_enabled"])
        assertEquals(false,result["search_contacts_enabled"])
        assertEquals(true,result["search_web_enabled"])
        assertFalse(result.containsKey("openrouter_token"))
    }
    /** Fixed field set written by public v0.20.3; its users can move only through export and import. */
    @Test fun publicV0203BackupStillImports(){
        val fixture="""
            format=goreecloud-launcher-layout-1
            page_count=2
            home=com.a/.Main\n$id
            home_page_1=com.b/.Other
            home_slots_0=3,7
            dock=com.c/.Main
            hidden=com.d/.Main
            favorites=com.a/.Main
            name_${id.replace(":","\\:")}=Family
            members_${id.replace(":","\\:")}=com.a/.Main\ncom.e/.Main
            columns=5
            rows=6
            drawer_columns=5
            icon_size=48
            dock_pages=1
            labels=true
            show_dock=true
            search_web_enabled=true
            icon_shape=circle
            swipe_down=search
            drawer_sort=ascending
            search_mode=windowed
        """.trimIndent().toByteArray()
        val result=LayoutBackup.decode(fixture)
        assertEquals("com.a/.Main\n$id",result["home"])
        assertEquals("3,7",result["home_slots_0"])
        assertEquals("com.a/.Main\ncom.e/.Main",result["members_$id"])
        assertEquals(48,result["icon_size"])
        assertEquals("windowed",result["search_mode"])
        // Importing must not enable web search against any server.
        assertFalse(result.containsKey(WebSearchEngine.ENABLED_KEY))
        assertFalse(result.containsKey(WebSearchEngine.ORIGIN_KEY))
        assertEquals(result,LayoutBackup.decode(LayoutBackup.encode(result)))
    }
    @Test fun unknownFieldRejected() {
        val bytes=LayoutBackup.encode(values)+"widget_0=1\n".toByteArray()
        assertThrows(IllegalArgumentException::class.java){LayoutBackup.decode(bytes)}
    }
    @Test fun tooLargeRejected(){assertThrows(IllegalArgumentException::class.java){LayoutBackup.decode(ByteArray(LayoutBackup.LIMIT+1))}}
    @Test fun invalidComponentRejected(){assertThrows(IllegalArgumentException::class.java){LayoutBackup.encode(values+("dock" to "https://bad"))}}
    @Test fun invalidSettingRejected(){assertThrows(IllegalArgumentException::class.java){LayoutBackup.encode(values+("icon_shape" to "unknown"))}}
    @Test fun duplicateFolderRejected(){assertThrows(IllegalArgumentException::class.java){LayoutBackup.encode(values+("home_page_1" to id))}}
    @Test fun ownershipBounded(){assertTrue(LayoutBackup.ownedKey("home_page_7"));assertFalse(LayoutBackup.ownedKey("widget_0"));assertFalse(LayoutBackup.ownedKey("pending_widget"))}
    @Test fun dockPresentationIsOptionalAndStrict(){
        val legacy=LayoutBackup.decode(LayoutBackup.encode(values))
        assertFalse(legacy.containsKey("dock_icon_size"))
        assertFalse(legacy.containsKey("dock_labels"))
        val result=LayoutBackup.decode(LayoutBackup.encode(values+mapOf("dock_icon_size" to 56,"dock_labels" to true)))
        assertEquals(56,result["dock_icon_size"])
        assertEquals(true,result["dock_labels"])
        assertEquals(values["dock"],result["dock"])
        assertTrue(LayoutBackup.ownedKey("dock_icon_size"))
        assertTrue(LayoutBackup.ownedKey("dock_labels"))
        assertThrows(IllegalArgumentException::class.java){LayoutBackup.encode(values+("dock_icon_size" to 42))}
        assertThrows(IllegalArgumentException::class.java){LayoutBackup.encode(values+("dock_labels" to "yes"))}
    }
    @Test fun pageNamesAndDefaultAreOptionalAndValidated(){
        val extra=mapOf(HomePageSettings.nameKey(1) to "Family",HomePageSettings.DEFAULT_KEY to 1)
        val result=LayoutBackup.decode(LayoutBackup.encode(values+extra))
        assertEquals("Family",result[HomePageSettings.nameKey(1)])
        assertEquals(1,result[HomePageSettings.DEFAULT_KEY])
        assertFalse(LayoutBackup.decode(LayoutBackup.encode(values)).containsKey(HomePageSettings.DEFAULT_KEY))
        assertTrue(LayoutBackup.ownedKey(HomePageSettings.nameKey(7)))
        assertTrue(LayoutBackup.ownedKey(HomePageSettings.DEFAULT_KEY))
        assertFalse(LayoutBackup.ownedKey(HomePageSettings.nameKey(8)))
        assertThrows(IllegalArgumentException::class.java){LayoutBackup.encode(values+(HomePageSettings.DEFAULT_KEY to 2))}
        assertThrows(IllegalArgumentException::class.java){LayoutBackup.encode(values+(HomePageSettings.nameKey(1) to "x\n"))}
        assertThrows(IllegalArgumentException::class.java){LayoutBackup.encode(values+(HomePageSettings.nameKey(1) to "x".repeat(33)))}
        assertEquals(0,HomePageSettings.defaultIndex(7,2))
        assertEquals("Main home",HomePageSettings.title(0,null))
        assertEquals("Home 2",HomePageSettings.title(1,null))
    }
    @Test fun combinedPersonalizationPreservesLayoutAndExcludesDeviceLock(){
        val settings=mapOf("dock_icon_size" to 56,"dock_labels" to true,HomePageSettings.nameKey(1) to "Family",HomePageSettings.DEFAULT_KEY to 1,WorkspaceEditLock.KEY to true)
        val result=LayoutBackup.decode(LayoutBackup.encode(values+settings))
        assertEquals(56,result["dock_icon_size"])
        assertEquals(true,result["dock_labels"])
        assertEquals("Family",result[HomePageSettings.nameKey(1)])
        assertEquals(1,result[HomePageSettings.DEFAULT_KEY])
        assertEquals(values["home"],result["home"])
        assertEquals(values["dock"],result["dock"])
        assertFalse(result.containsKey(WorkspaceEditLock.KEY))
    }
    @Test fun workPinsAreNotPortableAndPersonalPositionsSurvive(){
        val work="profile:12:com.example.work/.Main"
        val result=LayoutBackup.decode(LayoutBackup.encode(values+mapOf("home" to "com.a/.Main\n"+work+"\n"+id,"home_slots_0" to "4,5,6")))
        assertEquals("com.a/.Main\n"+id,result["home"])
        assertEquals("4,6",result["home_slots_0"])
        assertFalse(result.values.any{it.toString().contains("com.example.work")})
        assertThrows(IllegalArgumentException::class.java){LayoutBackup.decode(LayoutBackup.encode(values)+"home_page_1=profile:12:com.example.work/.Main\n".toByteArray())}
    }
    @Test fun primaryPageBackupValidatedAndIndependent(){
        val p=values+(HomePageSettings.PRIMARY_KEY to 1)+(HomePageSettings.DEFAULT_KEY to 0)
        val result=LayoutBackup.decode(LayoutBackup.encode(p))
        assertEquals(1,result[HomePageSettings.PRIMARY_KEY]);assertEquals(0,result[HomePageSettings.DEFAULT_KEY])
        assertTrue(LayoutBackup.ownedKey(HomePageSettings.PRIMARY_KEY))
        assertThrows(IllegalArgumentException::class.java){LayoutBackup.encode(values+(HomePageSettings.PRIMARY_KEY to 2))}
        assertFalse(LayoutBackup.decode(LayoutBackup.encode(values)).containsKey(HomePageSettings.PRIMARY_KEY))
    }
    @Test fun retiredLayoutModeIsCheckedThenIgnored(){
        val bytes=LayoutBackup.encode(mapOf("home" to "","dock" to "","hidden" to "","page_count" to 1))
        val older=(bytes.toString(Charsets.ISO_8859_1)+"launcher_layout_mode=apps_only\n").toByteArray(Charsets.ISO_8859_1)
        assertFalse(LayoutBackup.decode(older).containsKey("launcher_layout_mode"))
        val invalid=(bytes.toString(Charsets.ISO_8859_1)+"launcher_layout_mode=other\n").toByteArray(Charsets.ISO_8859_1)
        assertThrows(IllegalArgumentException::class.java){LayoutBackup.decode(invalid)}
    }
}
