package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class AppRefreshPolicyTest {
    @Test fun coldStartAndInFlightDeduplication(){
        assertTrue(AppRefreshPolicy.shouldRefresh(false,false,false,0))
        assertFalse(AppRefreshPolicy.shouldRefresh(true,false,false,0))
        assertFalse(AppRefreshPolicy.shouldRefresh(true,true,true,120000))
    }
    @Test fun automaticHomeWaitsForInitialCatalogs(){
        assertFalse(AppRefreshPolicy.automaticHomeReady(false,false))
        assertFalse(AppRefreshPolicy.automaticHomeReady(true,false))
        assertFalse(AppRefreshPolicy.automaticHomeReady(false,true))
        assertTrue(AppRefreshPolicy.automaticHomeReady(true,true))
    }
    @Test fun stableResumeRetainsVerifiedScopeButUncertaintyInvalidates(){
        val personalOnly=emptySet<String>()
        val workAvailable=setOf("work:available")
        val workUnavailable=setOf("work:unavailable")
        assertFalse(AppRefreshPolicy.invalidateRelatedOnResume(true,personalOnly,personalOnly))
        assertFalse(AppRefreshPolicy.invalidateRelatedOnResume(true,workAvailable,workAvailable))
        assertTrue(AppRefreshPolicy.invalidateRelatedOnResume(true,workAvailable,workUnavailable))
        assertTrue(AppRefreshPolicy.invalidateRelatedOnResume(true,workAvailable,personalOnly))
        assertTrue(AppRefreshPolicy.invalidateRelatedOnResume(false,workAvailable,workAvailable))
        assertTrue(AppRefreshPolicy.invalidateRelatedOnResume(true,workAvailable,null))
        assertTrue(AppRefreshPolicy.invalidateRelatedOnResume(true,null,workAvailable))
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
