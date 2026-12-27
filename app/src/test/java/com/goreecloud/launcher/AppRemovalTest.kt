package com.goreecloud.launcher

import android.content.pm.ApplicationInfo.*
import org.junit.Assert.*
import org.junit.Test

class AppRemovalTest {
    private val own="com.goreecloud.launcher"
    @Test fun onlyAppsThatAPersonInstalledAreOffered(){
        assertTrue(AppRemoval.offered("org.example.notes",own,FLAG_INSTALLED,false))
        assertFalse("Part of the phone",AppRemoval.offered("com.android.settings",own,FLAG_INSTALLED or FLAG_SYSTEM,false))
        assertFalse("Part of the phone, with updates",AppRemoval.offered("com.android.chrome",own,FLAG_INSTALLED or FLAG_SYSTEM or FLAG_UPDATED_SYSTEM_APP,false))
        assertFalse("Not in this profile",AppRemoval.offered("org.example.notes",own,0,false))
        assertFalse("Forbidden by an organization",AppRemoval.offered("org.example.notes",own,FLAG_INSTALLED,true))
        assertFalse("The launcher itself",AppRemoval.offered(own,own,FLAG_INSTALLED,false))
    }
}
