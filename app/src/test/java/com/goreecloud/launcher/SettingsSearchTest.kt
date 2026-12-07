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
}
