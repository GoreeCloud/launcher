package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.hypot

class IconMaskTest {
    private val side=48
    private fun icon(color:(Int,Int)->Int)=IntArray(side*side){color(it%side,it/side)}
    private val red=0xFFE4475E.toInt();private val white=-1;private val clear=0
    @Test fun offUnlessChosen(){
        assertEquals(IconMask.OFF,IconMask.of(null));assertEquals(IconMask.OFF,IconMask.of("star"));assertFalse(IconMask.on("original"))
        for(shape in listOf("rounded","circle","square","drop","home")){assertTrue(IconMask.on(shape));assertEquals(shape,SetupOptions(shape=shape).values()["icon_shape"])}
        assertEquals("original",SetupOptions().values()["icon_shape"]);assertEquals("original",SetupOptions(shape="star").values()["icon_shape"])
        assertTrue(IconMask.detail(null).startsWith("Off"));assertEquals("On · Drop",IconMask.detail("drop"))
    }
    @Test fun aRoundTileKeepsItsColorToTheEdge(){
        val fit=IconMask.fit(icon{x,y->if(hypot(x-23.5,y-23.5)<21)(if(x in 20..28&&y in 20..28)white else red) else clear},side)
        assertEquals(red,fit.plate);assertTrue(fit.size>1f)
        // The middle stays in the middle.
        assertEquals(.5f,fit.left+fit.size*.5f,.03f);assertEquals(.5f,fit.top+fit.size*.5f,.03f)
    }
    @Test fun aFullSquareIsOnlyCut(){
        val fit=IconMask.fit(icon{_,_->red},side);assertEquals(red,fit.plate);assertEquals(1f,fit.size,.001f);assertEquals(0f,fit.left,.001f)
    }
    @Test fun aThinIconGetsALightPlateAndIsNotCut(){
        val fit=IconMask.fit(icon{x,y->if(x in 13..34&&y in 1..46)0xFF2E8B6F.toInt() else clear},side)
        val plate=fit.plate;assertTrue("light",(plate shr 16 and 255)>200&&(plate shr 8 and 255)>225&&(plate and 255)>210);assertTrue("green",(plate shr 8 and 255)>(plate shr 16 and 255))
        assertEquals(.62f,fit.size*46/48,.01f);assertEquals(.5f,fit.top+fit.size*(1+23f)/48,.01f);assertEquals(.5f,fit.left+fit.size*(13+11f)/48,.01f)
    }
    @Test fun aWhiteIconGetsADarkPlate(){
        val fit=IconMask.fit(icon{x,y->if(kotlin.math.abs(x-24)+kotlin.math.abs(y-24)<16)white else clear},side)
        assertTrue((fit.plate and 255)<110)
    }
    @Test fun anEmptyPictureIsHarmless(){val fit=IconMask.fit(icon{_,_->clear},side);assertEquals(1f,fit.size,0f);assertFalse(fit.left.isNaN())}
}
