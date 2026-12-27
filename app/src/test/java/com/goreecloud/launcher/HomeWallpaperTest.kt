package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class HomeWallpaperTest {
    @Test fun updateKeepsTheAndroidWallpaperAndWorkStartsWithItsOwn(){
        assertEquals(HomeWallpaper.ANDROID,HomeWallpaper.choice(emptyMap<String,Any>(),false))
        assertEquals(HomeWallpaper.DEFAULT_WORK,HomeWallpaper.choice(emptyMap<String,Any>(),true))
        assertTrue(HomeWallpaper.design(HomeWallpaper.DEFAULT_WORK,true)>=0);assertTrue(HomeWallpaper.design(HomeWallpaper.DEFAULT_PERSONAL,false)>=0)
    }
    @Test fun aDesignOfTheOtherProfileIsNotAccepted(){
        assertEquals(HomeWallpaper.DEFAULT_PERSONAL,HomeWallpaper.choice(mapOf("wallpaper" to "Morning Desk"),false))
        // Designs of earlier versions no longer exist.
        assertEquals(HomeWallpaper.DEFAULT_PERSONAL,HomeWallpaper.choice(mapOf("wallpaper" to "Blue Hour"),false));assertEquals(HomeWallpaper.ANDROID,HomeWallpaper.choice(mapOf("wallpaper" to HomeWallpaper.ANDROID),false))
        assertEquals(HomeWallpaper.DEFAULT_WORK,HomeWallpaper.choice(mapOf(HomeWallpaper.key(true) to "First Snow"),true))
        assertEquals("First Snow",HomeWallpaper.choice(mapOf("wallpaper" to "First Snow"),false))
        for(old in listOf("Evening Tide","Violet Range","Full Moon"))assertEquals(HomeWallpaper.DEFAULT_PERSONAL,HomeWallpaper.choice(mapOf("wallpaper" to old),false))
        assertEquals(HomeWallpaper.DEFAULT_WORK,HomeWallpaper.choice(mapOf(HomeWallpaper.key(true) to "Connected World"),true))
        assertEquals(HomeWallpaper.PHOTO,HomeWallpaper.choice(mapOf(HomeWallpaper.key(true) to HomeWallpaper.PHOTO),true))
    }
    @Test fun workChoiceIsErasedWithTheWorkHomeAndPersonalStays(){
        val raw=mapOf(WorkSpace.SERIAL to 10L,"wallpaper" to "Blue Hour","wallpaper_dim" to 20,HomeWallpaper.key(true) to "Jade Silk",HomeWallpaper.dimKey(true) to 30,HomeWallpaper.versionKey(true) to 2,HomeWallpaper.placeKey(true) to "2,0,0")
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
    @Test fun columnsUseTheFullWidthUnlessAskedAndStayOnScreen(){
        assertEquals(379f/5,HomeLayout.columnWidth(379f,5,48,HomeLayout.DEFAULT_GAP),.001f);assertEquals(200f,HomeLayout.columnWidth(1000f,5,48,HomeLayout.DEFAULT_GAP),0f)
        assertEquals(60f,HomeLayout.columnWidth(379f,5,48,12),0f)
        for(width in listOf(240f,320f,379f,800f))for(columns in 3..7)for(gap in HomeLayout.gapRange)assertTrue(HomeLayout.columnWidth(width,columns,56,gap)*columns<=width+.01f)
        assertEquals(0f,HomeLayout.columnWidth(Float.NaN,5,48,12),0f)
    }
    @Test fun linesStayTogetherAboveTheDockAndWidgetsStayOnTop(){
        val rows=HomeLayout.rows(630f,6,48,1f,HomeLayout.DEFAULT_ROW_GAP,1)
        assertEquals(84f,rows.height,0f);assertEquals(0f,rows.top(0),0f);assertEquals(630f,rows.top(5)+rows.height,.01f);assertEquals(84f,rows.top(5)-rows.top(4),.01f)
        assertEquals(HomeLayout.cellHeight(630f,6,48,1f),HomeLayout.rows(630f,6,48,1f,HomeLayout.gapRange.last,1).height,0f)
        assertEquals(0f,HomeLayout.rows(300f,6,48,1f,4,0).let{it.slack},0f)
    }
    @Test fun aFingerPositionFindsTheLineThatIsDrawnThere(){
        for(split in 0..3)for(gap in listOf(4,16,30,40)){
            val rows=HomeLayout.rows(700f,6,48,1f,gap,split)
            for(row in 0..5)for(part in listOf(.1f,.5f,.9f))assertEquals("$split $gap $row",row,kotlin.math.floor(rows.at(rows.top(row)+rows.height*part)).toInt())
        }
        val rows=HomeLayout.rows(700f,6,48,1f,16,2);val edge=2*rows.height
        assertEquals(1,kotlin.math.floor(rows.at(edge+rows.slack*.2f)).toInt());assertEquals(2,kotlin.math.floor(rows.at(edge+rows.slack*.8f)).toInt())
        assertEquals(rows.height*2+rows.slack,rows.height(1,2),.01f)
    }
}
