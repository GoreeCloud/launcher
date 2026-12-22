package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class LauncherPresentationTest{
    @Test fun pageSettlesAtFullSizeAndOpacity(){assertEquals(1f,LauncherPresentation.pageScale(0f),0f);assertEquals(1f,LauncherPresentation.pageAlpha(0f),0f)}
    @Test fun symmetricBoundedScrollEffect(){for(x in listOf(.25f,.5f,1f,3f)){assertEquals(LauncherPresentation.pageScale(x),LauncherPresentation.pageScale(-x),0f);assertTrue(LauncherPresentation.pageAlpha(x) in .82f..1f);assertTrue(LauncherPresentation.pageScale(x) in .955f..1f)}}
    @Test fun reducedMotionAndInvalidOffsets(){assertEquals(1f,LauncherPresentation.pageScale(.5f,true),0f);assertEquals(1f,LauncherPresentation.pageAlpha(.5f,true),0f);assertEquals(1f,LauncherPresentation.pageScale(Float.NaN),0f)}
    @Test fun menuTiersKeepFrequentActionsAndRetainEveryAlternative(){
        val tier=LauncherPresentation::menuTier
        for(label in listOf("Lock","Unlock","Add to favorites","Remove from favorites","Personalize app","App info"))assertEquals(label,LauncherPresentation.MenuTier.QUICK,tier(label,false))
        for(label in listOf("Move app","Remove from page","Pin to page 2","Pin to dock","Remove from dock","Hide from drawer"))assertEquals(label,LauncherPresentation.MenuTier.MAIN,tier(label,false))
        for(label in listOf("Move earlier","Move later","Move dock icon left","Move dock icon right","Move to another page"))assertEquals(label,LauncherPresentation.MenuTier.MORE,tier(label,false))
        for(label in listOf("Edit apps and name","Reorder apps","Folder appearance"))assertEquals(label,LauncherPresentation.MenuTier.QUICK,tier(label,true))
        for(label in listOf("Open folder","Move to another page","Remove folder"))assertEquals(label,LauncherPresentation.MenuTier.MAIN,tier(label,true))
        assertEquals("Unfavorite",LauncherPresentation.quickLabel("Remove from favorites"));assertEquals("Lock",LauncherPresentation.quickLabel("Lock"))
    }
    @Test fun menuUsesActionSpecificGlyphs(){assertEquals("star",LauncherPresentation.menuGlyph("Remove from favorites"));assertEquals("pin",LauncherPresentation.menuGlyph("Pin to dock"));assertEquals("eye-off",LauncherPresentation.menuGlyph("Hide from drawer"));assertEquals("lock",LauncherPresentation.menuGlyph("Lock"));assertEquals("pages",LauncherPresentation.menuGlyph("Move to another page"))}
}
