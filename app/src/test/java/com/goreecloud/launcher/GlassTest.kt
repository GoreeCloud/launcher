package com.goreecloud.launcher
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.*
import org.junit.Test
class GlassTest {
    private fun contrast(a:Color,b:Color):Float{val x=a.luminance();val y=b.luminance();return (maxOf(x,y)+.05f)/(minOf(x,y)+.05f)}
    @Test fun textIsReadableOverAnyWallpaperWithoutBlur(){
        for((name,scheme) in listOf("light" to lightColorScheme(),"dark" to darkColorScheme())){
            val t=GlassTone.of(name=="dark");val glass=glassScheme(scheme)
            for(wallpaper in listOf(Color.Black,Color.White,Color.Red,Color.Blue,Color.Green,Color.Gray))for(sheet in t.sheet){
                val surface=sheet.compositeOver(wallpaper)
                for((role,ink) in listOf("ink" to glass.onSurface,"soft" to glass.onSurfaceVariant,"accent" to glass.primary,"error" to glass.error))
                    assertTrue("$name $role on $wallpaper: ${contrast(ink,surface)}",contrast(ink,surface)>=4.5f)
                assertTrue(contrast(glass.onPrimaryContainer,glass.primaryContainer.compositeOver(surface))>=4.5f)
                assertTrue(contrast(glass.onSurfaceVariant,glass.surfaceContainerHigh.compositeOver(surface))>=4.5f)
            }
            assertTrue(contrast(glass.onPrimary,glass.primary)>=4.5f)
        }
    }
    @Test fun surfaceIsTranslucentAndOpaquePagesKeepTheirTheme(){
        for(t in listOf(GlassTone.LIGHT,GlassTone.DARK))assertTrue(t.sheet.all{it.alpha<.85f&&it.alpha>.7f})
        val base=lightColorScheme();val glass=glassScheme(base)
        assertEquals(base.background,glass.background);assertEquals(base.surface,glass.surface)
        assertEquals("Applying glass twice changes nothing",glass.onSurface,glassScheme(glass).onSurface)
    }
}
