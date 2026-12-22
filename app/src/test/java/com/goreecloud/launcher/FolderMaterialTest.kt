package com.goreecloud.launcher
import androidx.compose.material3.lightColorScheme
import org.junit.Assert.*
import org.junit.Test
class FolderMaterialTest {
    private val scheme=lightColorScheme()
    @Test fun onlyOpaqueMaterialsCastShadow(){
        for(tone in FolderPreferences.tones.keys)for(opacity in listOf(80,90,100)){
            val expected=opacity==100&&tone !in setOf("frosted","glass")
            assertEquals("$tone $opacity",expected,folderMaterial(FolderPreferences(tone=tone,opacity=opacity),scheme).opaque)
        }
        assertFalse("Frosted default",folderMaterial(FolderPreferences(),scheme).opaque)
    }
    @Test fun panelTextStaysReadableAndClosedFrostedFoldersShowMoreWallpaper(){
        for(tone in FolderPreferences.tones.keys)for(opacity in listOf(80,90,100)){
            val panel=folderMaterial(FolderPreferences(tone=tone,opacity=opacity),scheme)
            assertTrue("$tone $opacity",panel.colors.all{it.alpha>=.715f})
            val tile=panel.closed(tone)
            if(tone=="frosted")assertTrue(tile.colors.first().alpha<panel.colors.first().alpha) else assertEquals(panel,tile)
        }
    }
}
