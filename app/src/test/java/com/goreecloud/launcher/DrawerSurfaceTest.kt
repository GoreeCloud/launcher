package com.goreecloud.launcher
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.*
import org.junit.Test
class DrawerSurfaceTest{
    private fun contrast(a:Color,b:Color):Float{val x=maxOf(a.luminance(),b.luminance());val y=minOf(a.luminance(),b.luminance());return (x+.05f)/(y+.05f)}
    @Test fun unknownStylesFallBackToFrosted(){assertEquals("frosted",DrawerSurface.style(null));assertEquals("frosted",DrawerSurface.style("neon"));assertEquals("tinted",DrawerSurface.style("tinted"))}
    @Test fun textStaysReadableOnEveryCoverOverAnyWallpaper(){
        for(light in listOf(true,false))for(style in DrawerSurface.styles.keys-setOf("transparent","solid"))for(behind in listOf(Color.White,Color.Black,Color.Yellow,Color.Blue,Color.Gray)){
            // The launcher always shades its wallpaper a little first.
            val shaded=Color.Black.copy(alpha=LauncherPresentation.wallpaperScrimAlpha(false,false)).compositeOver(behind)
            val ink=if(DrawerSurface.light(style,light))GlassTone.LIGHT.ink else GlassTone.DARK.ink
            for(cover in DrawerSurface.cover(style,light,Color.Black)){val ratio=contrast(ink,cover.compositeOver(shaded));assertTrue("$style light=$light on $behind: $ratio",ratio>=4.5f)}
        }
    }
    @Test fun styleIsPartOfAPortableLayout(){
        for(style in DrawerSurface.styles.keys)assertEquals(style,LayoutBackup.decode(LayoutBackup.encode(mapOf(DrawerSurface.KEY to style)))[DrawerSurface.KEY])
        assertThrows(IllegalArgumentException::class.java){LayoutBackup.encode(mapOf(DrawerSurface.KEY to "neon"))}
    }
}
