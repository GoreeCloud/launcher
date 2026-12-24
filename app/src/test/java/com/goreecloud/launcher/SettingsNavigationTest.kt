package com.goreecloud.launcher
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.addPathNodes
import org.junit.Assert.*
import org.junit.Test
class SettingsNavigationTest {
    private fun entry(title:String)=SettingEntry(title,""){}
    @Test fun railFollowsTheSingleSettingsList(){
        val groups=listOf(SettingGroup("Home screen",listOf(entry("a"),entry("b"))),SettingGroup("Dock",listOf(entry("c"))),SettingGroup("Folders",listOf(entry("d"))))
        val starts=SettingsCatalog.starts(groups)
        assertEquals(mapOf("Home screen" to 0,"Dock" to 3,"Folders" to 5),starts)
        assertEquals("Home screen",SettingsCatalog.current(starts,2));assertEquals("Dock",SettingsCatalog.current(starts,3));assertEquals("Folders",SettingsCatalog.current(starts,99))
        assertNull(SettingsCatalog.current(emptyMap(),0))
        assertTrue(SettingsCatalog.categories.all{SettingsCatalog.short(it.title).isNotBlank()})
    }
    @Test fun aiButtonPrefersTheMainApp(){
        assertEquals(listOf(0,1,2),listOf("com.goreecloud.ai","com.goreecloud.ai.preview.connected","com.goreecloud.ai.preview").map(EcosystemApps::aiRank))
        assertNull(EcosystemApps.aiRank("com.goreecloud.aide"));assertNull(EcosystemApps.aiRank("com.example.ai"))
    }
    @Test fun categoryColorsStayReadableInBothThemes(){
        fun contrast(a:Color,b:Color):Float{val x=maxOf(a.luminance(),b.luminance());val y=minOf(a.luminance(),b.luminance());return (x+.05f)/(y+.05f)}
        val light=lightColorScheme(background=Color(0xFFF7F7F7));val dark=darkColorScheme(background=Color(0xFF121212))
        for(name in CategoryTones.names)for(scheme in listOf(light,dark)){
            val tone=CategoryTones.of(name,scheme)
            assertTrue("$name icon",contrast(tone.ink,tone.container)>=4.5f)
            assertTrue("$name heading",contrast(tone.ink,scheme.background)>=4.5f)
        }
        assertEquals(CategoryTones.names.size,CategoryTones.names.map{CategoryTones.of(it,light).ink}.distinct().size)
        assertTrue(CategoryTones.names.all{name->SettingsCatalog.categories.any{it.title==name}})
    }
    @Test fun everyOutlineParses(){for((name,path) in LauncherGlyphs.paths)assertTrue(name,addPathNodes(path).size>1)}
}
