package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class HomeWallpaperTest {
    @Test fun updateKeepsTheAndroidWallpaperAndWorkStartsWithItsOwn(){
        assertEquals(HomeWallpaper.ANDROID,HomeWallpaper.choice(emptyMap<String,Any>(),false))
        assertEquals(HomeWallpaper.DEFAULT_WORK,HomeWallpaper.choice(emptyMap<String,Any>(),true))
        assertTrue(HomeWallpaper.design(HomeWallpaper.DEFAULT_WORK,true)>=0)
    }
    @Test fun aDesignOfTheOtherProfileIsNotAccepted(){
        assertEquals(HomeWallpaper.ANDROID,HomeWallpaper.choice(mapOf("wallpaper" to "Obsidian Glass"),false))
        assertEquals(HomeWallpaper.DEFAULT_WORK,HomeWallpaper.choice(mapOf(HomeWallpaper.key(true) to "Blue Hour"),true))
        assertEquals("Blue Hour",HomeWallpaper.choice(mapOf("wallpaper" to "Blue Hour"),false))
        assertEquals(HomeWallpaper.PHOTO,HomeWallpaper.choice(mapOf(HomeWallpaper.key(true) to HomeWallpaper.PHOTO),true))
    }
    @Test fun workChoiceIsErasedWithTheWorkHomeAndPersonalStays(){
        val raw=mapOf(WorkSpace.SERIAL to 10L,"wallpaper" to "Blue Hour","wallpaper_dim" to 20,HomeWallpaper.key(true) to "Jade Silk",HomeWallpaper.dimKey(true) to 30,HomeWallpaper.versionKey(true) to 2)
        val change=WorkSpace.erase(raw,10);val left=raw-change.remove
        assertEquals(setOf("wallpaper","wallpaper_dim"),left.keys)
    }
    @Test fun theLayerFollowsTheLoopingSwipe(){
        val personal=LoopingHomePages.center(2,WorkSpace.PERSONAL_PAGE).toFloat()
        assertEquals(0f,HomeWallpaper.workShare(personal,2,true),.001f)
        assertEquals(.25f,HomeWallpaper.workShare(personal+.25f,2,true),.001f);assertEquals(.25f,HomeWallpaper.workShare(personal-.25f,2,true),.001f)
        assertEquals(1f,HomeWallpaper.workShare(personal+1f,2,true),.001f);assertEquals(.6f,HomeWallpaper.workShare(personal+1.4f,2,true),.001f)
        assertEquals(0f,HomeWallpaper.workShare(personal+1f,3,false),0f)
    }
    @Test fun noDarkGapBetweenTwoPicturesAndBrightOnesAreToned(){
        assertEquals(1f,HomeWallpaper.personalAlpha(.5f,true),0f);assertEquals(.5f,HomeWallpaper.personalAlpha(.5f,false),0f);assertEquals(0f,HomeWallpaper.personalAlpha(1f,true),0f)
        assertEquals(0f,HomeWallpaper.contrastDim(.2f),0f);assertTrue(HomeWallpaper.contrastDim(1f) in .3f..0.34f)
        assertEquals(.6f,HomeWallpaper.dim(mapOf("wallpaper_dim" to 99),false),.001f)
    }
    @Test fun columnsStayCloseCenteredAndOnScreen(){
        assertEquals(60f,HomeLayout.columnWidth(379f,5,48,HomeLayout.DEFAULT_GAP),0f)
        assertEquals(379f/5,HomeLayout.columnWidth(379f,5,48,40),.001f)
        assertEquals(68f,HomeLayout.columnWidth(379f,5,56,12),0f)
        for(width in listOf(240f,320f,379f,800f))for(columns in 3..7)for(gap in HomeLayout.gapRange)assertTrue(HomeLayout.columnWidth(width,columns,56,gap)*columns<=width+.01f)
        assertEquals(0f,HomeLayout.columnWidth(Float.NaN,5,48,12),0f)
    }
}
