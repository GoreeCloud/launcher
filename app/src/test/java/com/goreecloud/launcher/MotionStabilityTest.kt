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
    @Test fun menuViewportAdaptsWithoutAsyncOrScrollInputs(){
        assertEquals(148f,LauncherPresentation.menuViewportDp(700f,1,1,false,1f),0f)
        assertEquals(440f,LauncherPresentation.menuViewportDp(700f,10,4,true,1f),0f)
        assertEquals(204f,LauncherPresentation.menuViewportDp(220f,10,4,true,2f),0f)
        assertEquals(0f,LauncherPresentation.menuViewportDp(8f,1,1,false,1f),0f)
        assertTrue(LauncherPresentation.menuViewportDp(700f,1,1,false,2f)>148f)
        assertEquals(0f,LauncherPresentation.menuViewportDp(Float.NaN,1,1,false,1f),0f)
    }
    @Test fun editorPreviewAndActionsAdaptToWindowAndType(){
        assertEquals(201.6f,LauncherPresentation.editorPreviewWidth(360f),.01f)
        // Side previews must have meaningful visible area even after their static scale and spacing.
        val width=LauncherPresentation.editorPreviewWidth(360f)
        assertTrue((360f-width)/2-6f-width*.09f>=48f)
        assertEquals(360f,LauncherPresentation.editorPreviewWidth(900f),0f)
        assertEquals(0f,LauncherPresentation.editorPreviewWidth(Float.NaN),0f)
        assertEquals(0f,LauncherPresentation.editorPreviewWidth(-1f),0f)
        assertEquals(4,LauncherPresentation.editorActionColumns(340f,1f))
        assertEquals(2,LauncherPresentation.editorActionColumns(300f,1f))
        assertEquals(2,LauncherPresentation.editorActionColumns(480f,2f))
        assertEquals(4,LauncherPresentation.editorActionColumns(640f,2f))
    }
    @Test fun popupPrefersAboveOrBelow(){assertEquals(80 to 92,LauncherPresentation.menuPosition(360,640,200,200,8,180,300,340));assertEquals(80 to 48,LauncherPresentation.menuPosition(360,640,200,200,8,180,20,40))}
    @Test fun popupClampsInSmallWindow(){for (x in listOf(-100,180,900)){val (px,py)=LauncherPresentation.menuPosition(260,220,240,200,8,x,90,130);assertTrue(px in 8..12);assertTrue(py in 8..12)};assertEquals(0 to 0,LauncherPresentation.menuPosition(100,100,300,300,8,null,null,null))}
}
