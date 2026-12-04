package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class AppRefreshPolicyTest {
    @Test fun coldStartAndInFlightDeduplication(){
        assertTrue(AppRefreshPolicy.shouldRefresh(false,false,false,0))
        assertFalse(AppRefreshPolicy.shouldRefresh(true,false,false,0))
        assertFalse(AppRefreshPolicy.shouldRefresh(true,true,true,120000))
    }
    @Test fun warmResumeAndFailureRecovery(){
        assertFalse(AppRefreshPolicy.shouldRefresh(false,true,false,59999))
        assertTrue(AppRefreshPolicy.shouldRefresh(false,true,false,60000))
        assertTrue(AppRefreshPolicy.shouldRefresh(false,true,true,10))
        assertTrue(AppRefreshPolicy.shouldRefresh(false,true,false,-1))
        assertTrue(AppRefreshPolicy.pendingCatalog(false,true))
        assertTrue(AppRefreshPolicy.pendingCatalog(true,false))
        assertFalse(AppRefreshPolicy.pendingCatalog(false,false))
    }
}
