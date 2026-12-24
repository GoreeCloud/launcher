package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class MotionStabilityTest{
    @Test fun editorScrimProtectsWhiteTextWithoutChangingNormalWallpaper(){
        assertEquals(.60f,LauncherPresentation.wallpaperScrimAlpha(true,false),0f)
        assertEquals(.14f,LauncherPresentation.wallpaperScrimAlpha(false,false),0f)
        assertEquals(.14f,LauncherPresentation.wallpaperScrimAlpha(true,true),0f)
        val brightest=(1f-LauncherPresentation.wallpaperScrimAlpha(true,false))
        val luminance=Math.pow((brightest+.055)/1.055,2.4)
        assertTrue(1.05/(luminance+.05)>=4.5)
    }
    @Test fun reducedMotionAndContrast(){assertEquals(0,LauncherPresentation.drawerDuration(true,true));assertEquals(280,LauncherPresentation.drawerDuration(true,false));assertFalse(LauncherPresentation.darkStatusIcons(true,false,0f));assertTrue(LauncherPresentation.darkStatusIcons(true,false,1f));assertFalse(LauncherPresentation.darkStatusIcons(false,true,1f))}
    @Test fun foldersOpenAtTheBottom(){
        assertEquals(20 to 1_380,LauncherPresentation.folderPosition(1_080,2_000,1_040,600,20))
        assertEquals("a full panel starts at the top",0,LauncherPresentation.folderPosition(1_080,2_000,1_080,2_000,20).second)
    }
    @Test fun menuHeightIsBoundedByAvailableSpace(){
        assertEquals(560f,LauncherPresentation.menuMaxHeightDp(900f),0f)
        assertEquals(204f,LauncherPresentation.menuMaxHeightDp(220f),0f)
        assertEquals(0f,LauncherPresentation.menuMaxHeightDp(8f),0f)
        assertEquals(0f,LauncherPresentation.menuMaxHeightDp(Float.NaN),0f)
    }
    @Test fun editorPreviewAndActionsAdaptToWindowAndType(){
        assertEquals(244.8f,LauncherPresentation.editorPreviewWidth(360f,600f),.01f)
        // Reported: previews were tall and skinny. Short windows narrow the page instead of stretching it.
        assertEquals(200f,LauncherPresentation.editorPreviewWidth(360f,330f),.01f)
        assertTrue(LauncherPresentation.PREVIEW_RATIO in 1.3f..1.7f)
        // Side previews must have meaningful visible area even after their static scale and spacing.
        val width=LauncherPresentation.editorPreviewWidth(360f,600f)
        assertTrue((360f-width)/2-10f-width*.05f>=34f)
        assertEquals(400f,LauncherPresentation.editorPreviewWidth(900f,900f),0f)
        assertEquals(0f,LauncherPresentation.editorPreviewWidth(Float.NaN,600f),0f)
        assertEquals(0f,LauncherPresentation.editorPreviewWidth(-1f,600f),0f)
        assertEquals(4,LauncherPresentation.editorActionColumns(340f,1f))
        assertEquals(2,LauncherPresentation.editorActionColumns(230f,1f))
        assertEquals(2,LauncherPresentation.editorActionColumns(470f,2f))
        assertEquals(4,LauncherPresentation.editorActionColumns(640f,2f))
    }
    @Test fun popupPrefersAboveOrBelow(){assertEquals(80 to 92,LauncherPresentation.menuPosition(360,640,200,200,8,180,300,340));assertEquals(80 to 48,LauncherPresentation.menuPosition(360,640,200,200,8,180,20,40))}
    @Test fun popupClampsInSmallWindow(){for (x in listOf(-100,180,900)){val (px,py)=LauncherPresentation.menuPosition(260,220,240,200,8,x,90,130);assertTrue(px in 8..12);assertTrue(py in 8..12)};assertEquals(0 to 0,LauncherPresentation.menuPosition(100,100,300,300,8,null,null,null))}
}
