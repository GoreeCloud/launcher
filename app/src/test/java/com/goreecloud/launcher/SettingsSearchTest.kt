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
}
