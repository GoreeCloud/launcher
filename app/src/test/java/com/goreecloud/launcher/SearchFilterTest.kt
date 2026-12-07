package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class SearchFilterTest {
    @Test fun filtersOnlySelectedSections(){
        assertEquals(SearchOrder.sections(null),SearchOrder.sections(null).filter{SearchFilter.allowed("all",it)})
        assertEquals(listOf("contacts"),SearchOrder.sections(null).filter{SearchFilter.allowed("contacts",it)})
        assertEquals(listOf("web","answer"),SearchOrder.sections(null).filter{SearchFilter.allowed("online",it)})
        assertFalse(SearchFilter.allowed("invalid","apps"))
    }
    @Test fun unavailableSourcesAreNotOffered(){
        assertEquals(setOf("all","apps","extras"),SearchFilter.options(true,false,false,true,false).keys)
        assertEquals(setOf("all"),SearchFilter.options(false,false,false,false,false).keys)
    }
    @Test fun compactBadgesNeverHideProfileDistinctions(){
        assertFalse(SearchFilter.showProfileBadge(SearchDiscovery.STANDARD,false,false))
        assertTrue(SearchFilter.showProfileBadge(SearchDiscovery.STANDARD,false,true))
        assertFalse(SearchFilter.showProfileBadge(SearchDiscovery.STANDARD,true,false))
        assertTrue(SearchFilter.showProfileBadge(SearchDiscovery.WORK,true,false))
        assertTrue(SearchFilter.showProfileBadge(SearchDiscovery.WORK,false,false))
        assertTrue(SearchFilter.showProfileBadge(SearchDiscovery.OTHER,false,false))
    }
}
