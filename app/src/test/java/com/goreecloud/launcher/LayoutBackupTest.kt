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
}
