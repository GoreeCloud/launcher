package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class StatusBarContrastTest {
    @Test fun wallpaperIgnoresLightDrawerTheme(){
        assertFalse(StatusBarContrast.darkIcons(true,false))
        assertFalse(StatusBarContrast.darkIcons(false,false))
    }
    @Test fun opaqueScreensFollowTheirTheme(){
        assertTrue(StatusBarContrast.darkIcons(true,true))
        assertFalse(StatusBarContrast.darkIcons(false,true))
    }
}
