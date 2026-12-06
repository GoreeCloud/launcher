package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class ProfileHomePinsTest{
    @Test fun onlyCanonicalSerialQualifiedComponentKeys(){
        assertTrue(ProfileHomePins.valid("profile:12:com.example.work/.Main"))
        for(key in listOf("com.example.work/.Main","profile:-1:com.example.work/.Main","profile:012:com.example.work/.Main","profile:12:https://example.invalid","profile:12:com.example.work/.Main\nother"))assertFalse(ProfileHomePins.valid(key))
    }
}
