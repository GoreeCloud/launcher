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
        for(label in listOf("Move app","Remove from page","Pin to page 2","Pin to dock","Remove from dock","Hide from drawer","Uninstall"))assertEquals(label,LauncherPresentation.MenuTier.MAIN,tier(label,false))
        for(label in listOf("Move earlier","Move later","Move dock icon left","Move dock icon right","Move to another page"))assertEquals(label,LauncherPresentation.MenuTier.MORE,tier(label,false))
        for(label in listOf("Edit apps and name","Reorder apps","Folder appearance"))assertEquals(label,LauncherPresentation.MenuTier.QUICK,tier(label,true))
        for(label in listOf("Open folder","Move to another page","Remove folder"))assertEquals(label,LauncherPresentation.MenuTier.MAIN,tier(label,true))
        assertEquals("Unfavorite",LauncherPresentation.quickLabel("Remove from favorites"));assertEquals("Lock",LauncherPresentation.quickLabel("Lock"))
    }
    @Test fun menuTilesFillWholeRowsAndMakeRoomForLargeText(){
        for((count,columns) in listOf(3 to 3,4 to 4,5 to 3,6 to 3,7 to 4,8 to 4,9 to 3,12 to 4))assertEquals("$count",columns,LauncherPresentation.menuColumns(count,1f))
        assertEquals(3,LauncherPresentation.menuColumns(8,1.3f));assertEquals(2,LauncherPresentation.menuColumns(8,2f))
        assertEquals(4,LauncherPresentation.menuColumns(8,Float.NaN))
        for(columns in 2..4)assertTrue(LauncherPresentation.menuWidthDp(columns,1000f)/columns>=60f)
        assertEquals(224f,LauncherPresentation.menuWidthDp(4,240f),0f)
    }
    @Test fun menuTileLabelsStayShortAndDistinct(){
        val app=listOf("Lock","Move app","Remove from page","Pin to dock","Add to favorites","Hide from drawer","Personalize app","App info","Uninstall","Move earlier","Move later","Move to another page","Move dock icon left","Move dock icon right")
        val folder=listOf("Open folder","Edit apps and name","Reorder apps","Folder appearance","Columns · 3","Rows · Auto","Folder icon · Grid","Hide app names","Sort · Manual","Window · Compact","Show folder search","Move to another page","Remove folder")
        for(labels in listOf(app,folder)){
            val short=labels.map(LauncherPresentation::shortLabel)
            assertEquals(short.toString(),short.size,short.toSet().size)
            for(label in short)assertTrue(label,label.length<=11)
        }
        assertEquals("3 columns",LauncherPresentation.shortLabel("Columns · 3"));assertEquals("Unfavorite",LauncherPresentation.shortLabel("Remove from favorites"))
    }
    @Test fun menuUsesActionSpecificGlyphs(){assertEquals("trash",LauncherPresentation.menuGlyph("Uninstall"));assertEquals("back",LauncherPresentation.menuGlyph("Move earlier"));assertEquals("forward",LauncherPresentation.menuGlyph("Move dock icon right"));assertEquals("move",LauncherPresentation.menuGlyph("Move app"));assertEquals("star",LauncherPresentation.menuGlyph("Remove from favorites"));assertEquals("pin",LauncherPresentation.menuGlyph("Pin to dock"));assertEquals("eye-off",LauncherPresentation.menuGlyph("Hide from drawer"));assertEquals("lock",LauncherPresentation.menuGlyph("Lock"));assertEquals("pages",LauncherPresentation.menuGlyph("Move to another page"))}
}
