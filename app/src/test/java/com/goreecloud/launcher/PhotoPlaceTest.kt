package com.goreecloud.launcher

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.*
import org.junit.Test

class PhotoPlaceTest {
    private val w=1080;private val h=2400
    @Test fun aNewPhotoFillsTheScreenFromItsMiddle(){
        for((pw,ph) in listOf(3000 to 2000,2000 to 3200,1080 to 2400,500 to 500)){
            val part=PhotoPlace().part(pw,ph,w,h)
            assertEquals(w.toFloat()/h,part.width/part.height,.001f);assertEquals(pw/2f,part.left+part.width/2,.1f);assertEquals(ph/2f,part.top+part.height/2,.1f)
            assertTrue(part.width<=pw+.1f&&part.height<=ph+.1f&&(part.width>=pw-.1f||part.height>=ph-.1f))
        }
    }
    @Test fun nothingOutsideThePhotoIsEverShown(){
        val random=java.util.Random(4)
        for((pw,ph) in listOf(3000 to 2000,2000 to 3200,1080 to 2400,700 to 3200)){
            var place=PhotoPlace()
            repeat(400){
                place=place.moved(Offset((random.nextFloat()-.5f)*900,(random.nextFloat()-.5f)*1500),.7f+random.nextFloat()*.7f,Offset(random.nextFloat()*w,random.nextFloat()*h),pw,ph,w,h)
                val part=place.part(pw,ph,w,h);assertTrue("$place",place.zoom in 1f..PhotoPlace.MAX_ZOOM)
                assertTrue("$place $part",part.left>=-.5f&&part.top>=-.5f&&part.left+part.width<=pw+.5f&&part.top+part.height<=ph+.5f)
            }
        }
    }
    @Test fun thePhotoFollowsTheFinger(){
        val before=PhotoPlace(2f).part(3000,3000,w,h);val after=PhotoPlace(2f).moved(Offset(108f,-240f),1f,Offset(500f,500f),3000,3000,w,h).part(3000,3000,w,h)
        assertEquals(before.left-108*before.width/w,after.left,.2f);assertEquals(before.top+240*before.height/h,after.top,.2f);assertEquals(before.width,after.width,.01f)
    }
    @Test fun zoomKeepsThePointUnderTheFingers(){
        val focus=Offset(300f,1700f);val start=PhotoPlace(1.5f,.2f,-.1f);val before=start.part(3000,3000,w,h);val after=start.moved(Offset.Zero,1.6f,focus,3000,3000,w,h).part(3000,3000,w,h)
        assertEquals(before.left+focus.x*before.width/w,after.left+focus.x*after.width/w,.5f);assertEquals(before.top+focus.y*before.height/h,after.top+focus.y*after.height/h,.5f)
    }
    @Test fun savedPlacesAreCheckedBeforeUse(){
        val place=PhotoPlace(2.25f,-.5f,1f);assertEquals(place,PhotoPlace.parse(place.encode()))
        for(bad in listOf(null,"","1","a,b,c","1,2","NaN,0,0","1,Infinity,0","1,0,0,0","9".repeat(60)))assertEquals("$bad",PhotoPlace(),PhotoPlace.parse(bad))
        assertEquals(PhotoPlace(4f,1f,-1f),PhotoPlace.parse("99,7,-7"));assertEquals(PhotoPlace(1f,0f,0f),PhotoPlace.parse("0.2,0,0"))
        assertEquals(place,place.moved(Offset(Float.NaN,0f),1f,Offset.Zero,3000,3000,w,h));assertEquals(place,place.moved(Offset.Zero,1f,Offset.Zero,0,0,w,h))
    }
}
