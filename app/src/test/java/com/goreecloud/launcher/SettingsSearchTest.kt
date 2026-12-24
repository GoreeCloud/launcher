package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class SettingsSearchTest{
    @Test fun matchesMultipleTermsAcrossFields(){
        assertTrue(SettingsSearch.matches("  DOCK  page ","Home screen","Dock apps per page","5 apps"))
        assertTrue(SettingsSearch.matches("home 5","Home screen","Dock apps per page","5 apps"))
        assertTrue(SettingsSearch.matches("","Appearance","Wallpapers","Built in"))
        assertFalse(SettingsSearch.matches("dock wallpaper","Home screen","Dock apps per page","5 apps"))
    }
    @Test fun accentInsensitiveAndScopedAliases(){
        assertTrue(SettingsSearch.matches("dark mode","Appearance","Launcher theme","Light"))
        assertTrue(SettingsSearch.matches("bottom bar capacity","Home screen","Dock apps per page","5 apps"))
        assertTrue(SettingsSearch.matches("notification dots","Notification badges","Show notification badges","Off"))
        assertTrue(SettingsSearch.matches("cafe","Appearance","Wallpapers","Café"))
        assertTrue(SettingsSearch.matches("import layout","Privacy & recovery","Layout backup and restore","Local portable layout file"))
        assertFalse(SettingsSearch.matches("dark mode","Appearance","Icon shape","Original"))
        assertFalse(SettingsSearch.matches("notification dots","Home screen","Dock appearance","Solid"))
    }
    @Test fun unifiedCatalogOrdersAllGroupsIncludingUnknownOnes(){
        val entries=listOf(SettingEntry("Example","Detail"){})
        val groups=listOf("Future","Getting started","Dock","Home screen","Folders","Other").map{SettingGroup(it,entries)}
        val ordered=SettingsCatalog.ordered(groups)
        assertEquals(listOf("Home screen","Dock","Folders","Getting started","Future","Other"),ordered.map{it.title})
        assertEquals(groups.toSet(),ordered.toSet())
        assertTrue(SettingsCatalog.ordered(emptyList()).isEmpty())
    }
    @Test fun categoryCatalogGroupsAndFiltersWithoutDroppingKnownGroups(){
        val titles=SettingsCatalog.categories.map{it.title}
        assertEquals(titles.size,titles.distinct().size)
        val sections=SettingsCatalog.sections(titles.toSet())
        assertEquals(listOf("Screens","Look & behavior","General"),sections.keys.toList())
        assertEquals(titles.size,sections.values.flatten().size)
        assertEquals(listOf("Folders"),SettingsCatalog.sections(setOf("Folders","Unknown")).values.flatten().map{it.title})
        assertTrue(SettingsCatalog.sections(emptySet()).isEmpty())
    }
    @Test fun universalSearchShowsOnlySettingsWhoseWordsStartTheQuery(){
        assertTrue(SettingsSearch.starts("icon lab","Icon labels"));assertTrue(SettingsSearch.starts("photo","Wallpapers"))
        assertFalse(SettingsSearch.starts("cal","Local recovery copy"));assertFalse(SettingsSearch.starts("cal","Search keyboard automatically"))
        assertFalse(SettingsSearch.starts("  ","Icon labels"))
    }
}
