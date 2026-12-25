package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test

class HomeGridTest {
    private val glance=HomeGrid.Block("glance",null,5,1,HomeGrid.Near.TOP)
    private val folder=HomeGrid.Block("folder",null,1,1,HomeGrid.Near.ABOVE_APPS)
    private fun cells(vararg items:Pair<Int,String>,size:Int=30)=MutableList<String?>(size){null}.apply{items.forEach{(i,k)->this[i]=k}}
    private fun saved(page:HomeGrid.Page,blocks:List<HomeGrid.Block>)=blocks.map{it.copy(saved=page.positions[it.key])}

    @Test fun startingPositionsMatchTheEarlierHome(){
        val page=HomeGrid.arrange(5,cells(20 to "a",21 to "b",25 to "c"),listOf(glance,folder))
        assertEquals(HomeGrid.Span(0,0,5,1),page.blocks["glance"])
        assertEquals(HomeGrid.Span(3,0,1,1),page.blocks["folder"])
        assertEquals(6,page.totalRows)
    }
    @Test fun freeSpaceNeverStretchesAWidget(){
        // Found with the Favorites widget: Glance on top, a 4 x 2 widget below it and a folder beside its second row.
        fun page(vararg blocks:Pair<String,HomeGrid.Span>)=HomeGrid.Page(5,cells(20 to "a",25 to "b"),mapOf(*blocks))
        val mine=HomeGrid.Span(2,1,4,2)
        val beside=page(HomeCompanions.GLANCE to HomeGrid.Span(0,0,5,2),"widget:7" to mine,HomeCompanions.GC to HomeGrid.Span(3,0,1,1))
        assertEquals(2,beside.topBlockRows)
        val lines=HomeLayout.rows(700f,6,48,1f,HomeLayout.DEFAULT_ROW_GAP,beside.topBlockRows)
        assertTrue(lines.slack>0f);assertEquals(2*lines.height,lines.height(mine.row,mine.h),.01f)
        assertEquals(4,page(HomeCompanions.GLANCE to HomeGrid.Span(0,0,5,2),"widget:7" to mine).topBlockRows)
        // A chain of widgets that overlap each other's rows moves the space above all of them.
        assertEquals(0,page("widget:7" to HomeGrid.Span(0,0,2,2),"widget:8" to HomeGrid.Span(1,2,2,2),HomeCompanions.GC to HomeGrid.Span(2,4,1,1)).topBlockRows)
    }
    @Test fun newShortcutNeverMovesAnythingElse(){
        // Reported: dropping an app from the drawer shifted items that were not close to it.
        val before=HomeGrid.arrange(5,cells(20 to "a",21 to "b",25 to "c"),listOf(glance,folder))
        val kept=saved(before,listOf(glance,folder))
        for(target in 0 until 30){
            val next=HomeGrid.placeApp(before,"new",target,false)!!
            for(k in listOf("a","b","c"))assertEquals("$k at $target",before.cells.indexOf(k),next.indexOf(k))
            val after=HomeGrid.arrange(5,next,kept)
            assertEquals(before.blocks,after.blocks)
            if(before.cells[target]==null&&target !in before.blocked)assertEquals(target,next.indexOf("new"))
        }
    }
    @Test fun everyOpenPositionIsReachableAndSwapStaysOnThePage(){
        val page=HomeGrid.arrange(5,cells(20 to "a",21 to "b"),listOf(glance))
        for(target in 5 until 30)if(page.cells[target]==null)assertEquals(target,HomeGrid.placeApp(page,"a",target,true)!!.indexOf("a"))
        val swapped=HomeGrid.placeApp(page,"a",21,true)!!
        assertEquals(21,swapped.indexOf("a"));assertEquals(20,swapped.indexOf("b"))
        // Under the glance row the nearest open position is used; glance is never covered.
        assertEquals(7,HomeGrid.placeApp(page,"a",2,true)!!.indexOf("a"))
    }
    @Test fun undrawnPinMakesRoomWithoutBlockingTheVisiblePosition(){
        val page=HomeGrid.arrange(5,cells(20 to "a",21 to "gone"),emptyList())
        val next=HomeGrid.placeApp(page,"new",21,false,setOf("gone"))!!
        assertEquals(21,next.indexOf("new"));assertEquals(20,next.indexOf("a"));assertTrue("gone" in next)
    }
    @Test fun widgetsMoveInBothDirectionsAndKeepTheirSize(){
        val widget=HomeGrid.Block("widget:0",HomeGrid.Span(1,0,3,2),5,2,HomeGrid.Near.TOP)
        val page=HomeGrid.arrange(5,cells(25 to "a"),listOf(widget))
        assertEquals(HomeGrid.Span(3,2,3,2),HomeGrid.landBlock(page,"widget:0",3,2,3,2))
        assertEquals(HomeGrid.Span(0,1,3,2),HomeGrid.landBlock(page,"widget:0",3,2,-4,1))
        // The bottom-left cell is taken, so the closest full space is used instead of moving the shortcut.
        assertEquals(HomeGrid.Span(3,0,3,2),HomeGrid.landBlock(page,"widget:0",3,2,4,0))
        assertEquals(HomeGrid.Span(2,0,3,2),HomeGrid.shift(page,"widget:0",1,0))
        assertNull(HomeGrid.shift(page,"widget:0",0,-1))
    }
    @Test fun resizeUsesOnlyFreeSpace(){
        val widget=HomeGrid.Block("widget:0",HomeGrid.Span(4,3,2,1),5,1,HomeGrid.Near.TOP)
        val page=HomeGrid.arrange(5,cells(21 to "a",28 to "b"),listOf(widget))
        assertEquals(HomeGrid.Span(4,2,3,1),HomeGrid.resize(page,"widget:0",1,0))
        assertEquals(HomeGrid.Span(3,3,2,2),HomeGrid.resize(page,"widget:0",0,1))
        assertNull(HomeGrid.resize(page,"widget:0",2,0))
        assertEquals(HomeGrid.Span(4,3,1,1),HomeGrid.resize(page,"widget:0",-1,0))
        assertNull(HomeGrid.resize(page,"widget:0",0,-1))
    }
    @Test fun fullPageAddsDisplayRowsInsteadOfDroppingItems(){
        val full=(0 until 30).map<Int,String?>{"$it"}
        val bottom=HomeGrid.Block("widget:0",null,5,2,HomeGrid.Near.BOTTOM)
        val page=HomeGrid.arrange(5,full,listOf(glance,bottom))
        assertEquals(1,page.lead);assertEquals(2,page.tail);assertEquals(9,page.totalRows)
        assertEquals(0,page.blocks["glance"]!!.row);assertEquals(7,page.blocks["widget:0"]!!.row)
        assertEquals(1,page.row(0));assertEquals(0,page.index(1,0))
        assertTrue("Display rows are not saved",page.positions.isEmpty())
        assertNull(HomeGrid.placeApp(page,"new",3,false))
        assertNull(HomeGrid.landBlock(page,null,1,1,0,0))
    }
    @Test fun damagedOrOversizedPositionsAreBounded(){
        for(raw in listOf(null,"","1,2,3","a,b,c,d","-1,0,1,1","0,9,1,1","0,0,0,1","0,0,1,99","99999999999,0,1,1"))assertNull(HomeGrid.parse(raw))
        assertEquals("2,1,3,2",HomeGrid.parse("2,1,3,2")!!.encode())
        val wide=HomeGrid.Block("widget:0",HomeGrid.Span(60,6,7,7),1,1,HomeGrid.Near.TOP)
        val page=HomeGrid.arrange(4,cells(0 to "a",size=16),listOf(wide))
        assertEquals(1,page.blocks.size);assertTrue(page.blocks.values.single().w<=4)
        assertTrue(page.blocks.values.single().let{s->s.row+s.h<=page.totalRows})
    }
    @Test fun automaticAppsFlowAroundChosenPositions(){
        val tiles=(1..10).map{"$it"}
        val usual=WorkspaceSlots.arrange(tiles,"",6,5)
        assertEquals(usual,HomeGrid.flow(tiles,usual,5,emptyList()))
        val flowed=HomeGrid.flow(tiles,usual,5,listOf(HomeGrid.Span(5,0,5,1)))
        assertEquals(tiles,flowed.filterNotNull());assertTrue((25..29).all{flowed[it]==null})
    }
    @Test fun gridSizeChangeKeepsRowsAndColumns(){
        val from=cells(21 to "a",24 to "b")
        val wider=HomeGrid.regrid(from,5,6,6)
        assertEquals(25,wider.indexOf("a"));assertEquals(28,wider.indexOf("b"))
        val smaller=HomeGrid.regrid(from,5,4,4)
        assertEquals(setOf("a","b"),smaller.filterNotNull().toSet());assertEquals(16,smaller.size)
        val full=(0 until 30).map<Int,String?>{"$it"}
        assertEquals(30,HomeGrid.regrid(full,5,4,4).filterNotNull().distinct().size)
    }
    @Test fun editedListsKeepPositions(){
        val from=cells(3 to "a",11 to "b",29 to "c")
        assertEquals(listOf(3,29),WorkspaceSlots.retain(from,listOf("a","c"),5,emptySet()))
        assertEquals(listOf(3,11,29),WorkspaceSlots.retain(from,listOf("b","a","c"),5,emptySet()))
        val added=WorkspaceSlots.retain(from,listOf("a","b","c","d"),5,setOf(0,1,2))!!
        assertEquals(listOf(3,11,29),added.take(3));assertEquals(4,added.last())
    }
    @Test fun earlierWidgetHeightsBecomeRows(){
        assertEquals(1,HomeGrid.rowsFor(80));assertEquals(2,HomeGrid.rowsFor(120));assertEquals(3,HomeGrid.rowsFor(240));assertEquals(1,HomeGrid.rowsFor(-5))
    }
    @Test fun defaultItemPositionsAreBackedUpAndWidgetsAreNot(){
        val base=mapOf("page_count" to 2,"home" to "","home_page_1" to "","dock" to "","hidden" to "")
        val key=HomeCompanions.cellKey(HomeCompanions.GLANCE)
        val state=base+(key to "2,0,5,1")+(HomeCompanions.pageKey(HomeCompanions.GLANCE) to 1)
        val restored=LayoutBackup.decode(LayoutBackup.encode(state))
        assertEquals("2,0,5,1",restored[key]);assertEquals(1,HomeCompanions.page(restored,HomeCompanions.GLANCE))
        assertTrue(LayoutBackup.ownedKey(key));assertFalse(LayoutBackup.ownedKey(WidgetSlots.cellKey(0,0)))
        for(bad in listOf("x","0,0,0,0","01,0,1,1"))assertThrows(IllegalArgumentException::class.java){LayoutBackup.encode(base+(key to bad))}
    }
    @Test fun weatherMovementEndsAfterSevenSecondsAndSkipsMostFrames(){
        assertEquals(0f,WeatherMotion.phase(0f,0L),0f);assertEquals(0f,WeatherMotion.phase(0f,-5L),0f)
        assertEquals(.5f,WeatherMotion.phase(0f,3_500_000_000L),.001f);assertEquals(1f,WeatherMotion.phase(0f,7_000_000_000L),0f)
        assertEquals(1f,WeatherMotion.phase(.4f,60_000_000_000L),0f)
        // A 90 Hz screen offers 630 frames in that time.
        assertTrue(WeatherMotion.LENGTH_MS/WeatherMotion.STEP_MS<=240)
    }
    @Test fun weatherScenesCoverEveryAcceptedCondition(){
        for(code in 0..99)if(GlanceWeather.condition(code,true)!=null)for(day in listOf(true,false)){
            val scene=WeatherScene.of(code,day)
            if(code!=3)assertNotEquals("$code",WeatherScene.CLOUDY,scene)
            // White text needs 4.5:1 across the whole sky.
            for(c in scene.sky){
                fun l(v:Float)=if(v<=.04045f)v/12.92f else Math.pow((v+.055)/1.055,2.4).toFloat()
                val y=.2126f*l(c.red)+.7152f*l(c.green)+.0722f*l(c.blue)
                assertTrue("$scene",1.05f/(y+.05f)>=4.5f)
            }
        }
    }
    @Test fun cellsStayReadableAndShareSpace(){
        assertEquals(110f,HomeLayout.cellHeight(660f,6,48,1f),.01f)
        assertEquals(80f,HomeLayout.cellHeight(200f,6,48,1f),.01f)
        assertTrue(HomeLayout.cellHeight(200f,6,56,2f)>=112f)
        assertEquals(80f,HomeLayout.cellHeight(Float.NaN,6,48,Float.NaN),.01f)
    }
}
