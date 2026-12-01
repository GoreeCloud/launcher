package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class MotionStabilityTest{
    @Test fun reducedMotionAndContrast(){assertEquals(0,LauncherPresentation.drawerDuration(true,true));assertEquals(280,LauncherPresentation.drawerDuration(true,false));assertFalse(LauncherPresentation.darkStatusIcons(true,false,0f));assertTrue(LauncherPresentation.darkStatusIcons(true,false,1f));assertFalse(LauncherPresentation.darkStatusIcons(false,true,1f))}
    @Test fun popupPrefersAboveOrBelow(){assertEquals(80 to 92,LauncherPresentation.menuPosition(360,640,200,200,8,180,300,340));assertEquals(80 to 48,LauncherPresentation.menuPosition(360,640,200,200,8,180,20,40))}
    @Test fun popupClampsInSmallWindow(){for (x in listOf(-100,180,900)){val (px,py)=LauncherPresentation.menuPosition(260,220,240,200,8,x,90,130);assertTrue(px in 8..12);assertTrue(py in 8..12)};assertEquals(0 to 0,LauncherPresentation.menuPosition(100,100,300,300,8,null,null,null))}
}
