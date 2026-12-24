package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class DockLayoutTest{
    @Test fun expandsAndPages(){
        assertEquals(5,DockLayout.perPage(320,56))
        assertEquals(1,DockLayout.pageCount(7,5,1))
        assertEquals(2,DockLayout.pageCount(7,5,2))
        assertEquals(3,DockLayout.pageCount(11,5,2))
        assertEquals(4,DockLayout.pageCount(7,5,4))
        assertEquals(40,DockLayout.decode((1..50).joinToString("\n")).size)
    }
    @Test fun chosenCapacityKeepsAllPinsAndFitsNarrowScreens(){
        assertEquals(5,DockLayout.slots(99))
        for(n in 4..6){
            assertEquals(n,DockLayout.visibleSlots(360,n))
            assertTrue(DockLayout.fittedIcon(360,n,56)<=360/n-8)
            val pins=(1..13).map{it.toString()}
            val cap=DockLayout.visibleSlots(360,n)
            assertEquals(pins,pins.chunked(cap).flatten())
            assertTrue(DockLayout.pageCount(pins.size,cap,2)*cap>=pins.size)
        }
        assertEquals(5,DockLayout.visibleSlots(260,6))
        assertEquals(6,DockLayout.visibleSlots(288,6))
    }
    @Test fun partialPagesDoNotReserveAnExtraTrailingSlot(){
        for(capacity in 4..6){
            assertEquals(capacity,DockLayout.occupiedSlots(capacity,capacity))
            assertEquals(capacity-1,DockLayout.occupiedSlots(capacity-1,capacity))
            assertEquals(1,DockLayout.occupiedSlots(0,capacity))
        }
    }
    @Test fun moveDoesNotLoseIcons(){
        assertEquals(listOf("b","a","c"),DockLayout.place(listOf("a","b","c"),"a",1,3))
        assertEquals(listOf("a","d","b","c"),DockLayout.place(listOf("a","b","c"),"d",1,4))
        assertNull(DockLayout.place(listOf("a"),"b",0,1))
        assertNull(DockLayout.place(listOf("a"),"folder:x",0,40))
    }
    @Test fun managerPreservesOrderAndRejectsIneligiblePins(){
        val pins=listOf("a","b","c")
        assertEquals(listOf("b","a","c"),DockLayout.move(pins,"b",-1))
        assertEquals(listOf("a","c","b"),DockLayout.move(pins,"b",1))
        assertEquals(pins,DockLayout.move(pins,"a",-1))
        assertEquals(pins,DockLayout.move(pins,"x",1))
        assertEquals(pins,DockLayout.add(pins,"hidden",setOf("d")))
        assertEquals(pins,DockLayout.add(pins,"b",setOf("b")))
        assertEquals(pins+"d",DockLayout.add(pins,"d",setOf("d")))
        assertEquals("frosted",DockLayout.style(null))
        assertEquals("frosted",DockLayout.style("unknown"))
        assertEquals("frosted",DockLayout.styles.keys.first())
        assertEquals("frosted",DockLayout.style("frosted"))
        assertEquals("glass",DockLayout.style("glass"))
        assertEquals("solid",DockLayout.style("solid"))
        assertEquals("transparent",DockLayout.style("transparent"))
        assertEquals(8,DockLayout.styles.size)
        assertTrue(DockLayout.darkInk("frosted"))
        assertTrue(DockLayout.darkInk("light"))
        assertFalse(DockLayout.darkInk("dark"))
        assertFalse(DockLayout.darkInk("tinted"))
        for(style in DockLayout.styles.keys)assertEquals(style,LayoutBackup.decode(LayoutBackup.encode(mapOf("dock_style" to style)))["dock_style"])
        assertThrows(IllegalArgumentException::class.java){LayoutBackup.encode(mapOf("dock_style" to "unknown"))}
    }
    @Test fun unresolvedPinNeverTakesAVisiblePosition(){
        // Reported: five saved pins, one app gone, so the dock showed four icons and a gap.
        val saved=listOf("phone","chat","mail","gone","camera")
        val shown=DockLayout.shown(saved,true){it!="gone"}
        assertEquals(listOf("phone","chat","mail","camera"),shown)
        assertEquals(saved,DockLayout.shown(saved,false){it!="gone"})
        val next=DockLayout.placeShown(saved,shown,"browser",4)!!
        assertEquals(listOf("phone","chat","mail","camera","browser","gone"),next)
        assertEquals(1,DockLayout.pageCount(DockLayout.shown(next,true){it!="gone"}.size,5,1))
        assertEquals(listOf("browser","phone","chat","mail","camera","gone"),DockLayout.placeShown(next,next-"gone","browser",0))
        assertEquals(listOf("chat","phone","gone"),DockLayout.merge(listOf("phone","gone","chat"),listOf("phone","chat"),listOf("chat","phone")))
        val full=(1..DockLayout.MAX_APPS).map{it.toString()}
        assertNull(DockLayout.placeShown(full,full.drop(1),"new",0))
        assertEquals(full.toSet(),DockLayout.placeShown(full,full.drop(1),"9",0)!!.toSet())
    }
    @Test fun pagesAreOffByDefaultAndAFullDockRefusesNewIcons(){
        val five=listOf("a","b","c","d","e")
        assertFalse(DockLayout.paged(1));assertTrue(DockLayout.paged(2))
        assertEquals(5,DockLayout.room(1,5));assertEquals(DockLayout.MAX_APPS,DockLayout.room(2,5))
        assertFalse(DockLayout.fits(five,"new",DockLayout.room(1,5)))
        assertTrue(DockLayout.fits(five,"c",DockLayout.room(1,5)))
        assertTrue(DockLayout.fits(five.take(4),"new",DockLayout.room(1,5)))
        assertTrue(DockLayout.fits(five,"new",DockLayout.room(2,5)))
        // Saved beyond the single visible page: kept, but it cannot displace a visible icon.
        assertFalse(DockLayout.fits(five+"f","f",DockLayout.room(1,5)))
    }
    @Test fun pinFormat(){
        for(s in listOf("0123","12345","123456"))assertTrue(AppPinStore.validPin(s))
        for(s in listOf("123","1234567","1a23","１２３４"," 1234"))assertFalse(AppPinStore.validPin(s))
    }
    @Test fun independentDockPresentationRetainsLegacyDefaults(){
        assertEquals(48,DockLayout.preferredIcon(0,48))
        assertEquals(56,DockLayout.preferredIcon(56,40))
        assertEquals(40,DockLayout.preferredIcon(42,40))
        assertEquals(68,DockLayout.tileHeight(false))
        assertEquals(84,DockLayout.tileHeight(true))
        for(n in 4..6)assertTrue(DockLayout.fittedIcon(288,n,DockLayout.preferredIcon(56,40))<=288/n-8)
    }
    @Test fun occupiedDockSpacingAdaptsToActualPins(){
        for(capacity in 4..6)for(pins in 0..capacity){
            val occupied=DockLayout.occupiedSlots(pins,capacity)
            assertEquals(maxOf(1,pins),occupied)
            assertTrue(DockLayout.fittedIcon(300,occupied,56)<=300/occupied-8)
        }
    }
}
