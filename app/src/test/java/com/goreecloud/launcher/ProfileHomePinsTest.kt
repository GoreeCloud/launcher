package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class ProfileHomePinsTest{
    @Test fun onlyCanonicalSerialQualifiedComponentKeys(){
        assertTrue(ProfileHomePins.valid("profile:12:com.example.work/.Main"))
        for(key in listOf("com.example.work/.Main","profile:-1:com.example.work/.Main","profile:012:com.example.work/.Main","profile:12:https://example.invalid","profile:12:com.example.work/.Main\nother"))assertFalse(ProfileHomePins.valid(key))
    }
    @Test fun legacyFallbackOnlyForExplicitlyAccessibleOtherProfiles(){
        for(api in 26..34){
            assertTrue(ProfileHomePins.eligible(SearchDiscovery.OTHER,api))
            assertFalse(ProfileHomePins.eligible(null,api))
            assertFalse(ProfileHomePins.eligible(SearchDiscovery.STANDARD,api))
            assertEquals("Profile app unavailable",ProfileHomePins.unavailableLabel(api))
        }
        for(api in 35..37){
            assertTrue(ProfileHomePins.eligible(SearchDiscovery.WORK,api))
            assertFalse(ProfileHomePins.eligible(SearchDiscovery.OTHER,api))
            assertFalse(ProfileHomePins.eligible(null,api))
            assertFalse(ProfileHomePins.eligible("Private",api))
            assertEquals("Work app unavailable",ProfileHomePins.unavailableLabel(api))
        }
        assertFalse(ProfileHomePins.eligible(SearchDiscovery.OTHER,25))
    }
}
