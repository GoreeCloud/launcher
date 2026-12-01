package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class IconMappingTest {
    @Test fun normalizesShortComponent(){assertEquals("com.example/com.example.Main",IconMapping.componentKey("ComponentInfo{com.example/.Main}"))}
    @Test fun acceptsFullComponent(){assertEquals("com.example/com.example.Main",IconMapping.componentKey("ComponentInfo{com.example/com.example.Main}"))}
    @Test fun rejectsMalformedComponent(){listOf("https://example.com","ComponentInfo{../.Main}","ComponentInfo{com.example/.}","ComponentInfo{com.example/a/b}").forEach{assertNull(IconMapping.componentKey(it))}}
    @Test fun restrictsDrawableNames(){assertTrue(IconMapping.validDrawable("icon_123"));assertFalse(IconMapping.validDrawable("../secret"));assertFalse(IconMapping.validDrawable("file:icon"))}
    @Test fun validatesPackName(){assertTrue(IconMapping.validPackage("com.example.icons"));assertFalse(IconMapping.validPackage("com.example/Bad"))}
    @Test fun backupPackRoundtrip(){val input=mapOf("page_count" to 1,"home" to "","dock" to "","hidden" to "","icon_pack" to "com.example.icons");assertEquals(input,LayoutBackup.decode(LayoutBackup.encode(input)))}
}
