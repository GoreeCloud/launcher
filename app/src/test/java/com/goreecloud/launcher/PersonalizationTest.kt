package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class PersonalizationTest {
    private val key="com.example/com.example.Main"
    @Test fun safeLabels(){assertTrue(Personalization.valid("app_label:$key","Family chat"));assertFalse(Personalization.valid("app_label:$key","\nBad"));assertFalse(Personalization.valid("app_label:$key","x".repeat(61)))}
    @Test fun safeCategory(){assertTrue(Personalization.valid("app_category:$key","Family"));assertFalse(Personalization.valid("app_category:$key"," "))}
    @Test fun iconOverride(){assertTrue(Personalization.valid("app_icon:$key","system"));assertEquals("com.example.icons" to "chat",Personalization.packParts("pack:com.example.icons:chat"));assertNull(Personalization.packParts("pack:com.example.icons:../bad"))}
    @Test fun searchOriginalAndCustom(){assertTrue(Personalization.matches("chat","Family","Chat","$key"));assertTrue(Personalization.matches("family","Family","Chat","$key"));assertFalse(Personalization.matches("absent","Family","Chat","$key"))}
    @Test fun categoryFilter(){assertTrue(Personalization.categoryMatches(null,"Games"));assertTrue(Personalization.categoryMatches("Games","Games"));assertFalse(Personalization.categoryMatches("Maps","Games"))}
    @Test fun backupOverrides(){val original=mapOf("page_count" to 1,"home" to key,"dock" to "","hidden" to "","app_label:$key" to "Family","app_category:$key" to "Family","app_icon:$key" to "system");assertEquals(original,LayoutBackup.decode(LayoutBackup.encode(original)))}
    @Test fun invalidBackupOverride(){assertThrows(IllegalArgumentException::class.java){LayoutBackup.encode(mapOf("page_count" to 1,"app_icon:$key" to "file:bad"))}}
}
