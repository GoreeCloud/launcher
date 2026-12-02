package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class SearchOrderTest{
    @Test fun eachPresetIncludesEachSectionExactlyOnce(){
        for(preset in SearchOrder.labels.keys){
            val order=SearchOrder.sections(preset)
            assertEquals(6,order.size)
            assertEquals(setOf("extras","apps","contacts","shortcuts","web","answer"),order.toSet())
        }
    }
    @Test fun firstSectionMatchesPreset(){
        assertEquals("extras",SearchOrder.sections(null).first())
        assertEquals("apps",SearchOrder.sections("apps_first").first())
        assertEquals("contacts",SearchOrder.sections("people_first").first())
        assertEquals("web",SearchOrder.sections("web_first").first())
        assertEquals(SearchOrder.sections(null),SearchOrder.sections("invalid"))
    }
    @Test fun newGesturesRoundTrip(){
        val options=SetupOptions(up="device_settings",down="wallpapers",doubleTap="notification_access")
        assertEquals(options,SetupOptions.from(options.values()))
        assertFalse("search" in SetupOptions.gesturesFor("double_tap"))
    }
}
