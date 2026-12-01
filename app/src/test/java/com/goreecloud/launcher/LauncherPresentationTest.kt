package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class LauncherPresentationTest{
    @Test fun pageSettlesAtFullSizeAndOpacity(){assertEquals(1f,LauncherPresentation.pageScale(0f),0f);assertEquals(1f,LauncherPresentation.pageAlpha(0f),0f)}
    @Test fun symmetricBoundedScrollEffect(){for(x in listOf(.25f,.5f,1f,3f)){assertEquals(LauncherPresentation.pageScale(x),LauncherPresentation.pageScale(-x),0f);assertTrue(LauncherPresentation.pageAlpha(x) in .82f..1f);assertTrue(LauncherPresentation.pageScale(x) in .955f..1f)}}
    @Test fun reducedMotionAndInvalidOffsets(){assertEquals(1f,LauncherPresentation.pageScale(.5f,true),0f);assertEquals(1f,LauncherPresentation.pageAlpha(.5f,true),0f);assertEquals(1f,LauncherPresentation.pageScale(Float.NaN),0f)}
    @Test fun groupMenuAndUseActionSpecificGlyphs(){assertEquals("Home & dock",LauncherPresentation.menuSection("Remove from page"));assertEquals("Organize",LauncherPresentation.menuSection("Remove from favorites"));assertEquals("App",LauncherPresentation.menuSection("App info"));assertEquals("star",LauncherPresentation.menuGlyph("Remove from favorites"));assertEquals("pin",LauncherPresentation.menuGlyph("Pin to dock"));assertEquals("eye-off",LauncherPresentation.menuGlyph("Hide from drawer"))}
}
