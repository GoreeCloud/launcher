package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class BadgeCountsTest {
    @Test fun separatesProfilesAndFiltersNonBadgeNotifications(){
        val a=BadgeCounts.Entry("app",0,true,false,false)
        val entries=listOf(a,a,a.copy(serial=7),a.copy(summary=true),a.copy(ongoing=true),a.copy(eligible=false),a.copy(serial=-1))
        assertEquals(mapOf("0:app" to 2,"7:app" to 1),BadgeCounts.aggregate(entries))
    }
    @Test fun capsDisplayNotActualCount(){
        assertEquals("1",BadgeCounts.label(1));assertEquals("99",BadgeCounts.label(99));assertEquals("99+",BadgeCounts.label(100))
    }
    @Test fun emptyStateClearsAllBadges(){assertTrue(BadgeCounts.aggregate(emptyList()).isEmpty())}
}
