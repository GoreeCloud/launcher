package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class WidgetPickerSearchTest {
    @Test fun transparentWidgetPreviewsUseContrastingNeutralSurface(){
        val light=0xffeeeeee.toInt()
        val dark=0xff292929.toInt()
        val white=0xffffffff.toInt()
        val black=0xff000000.toInt()
        fun choose(vararg pixels:Int)=WidgetPreviewContrast.darkBackdrop(pixels,light,dark)
        assertEquals(true,choose(0,0,white,white))
        assertEquals(false,choose(0,0,black,black))
        assertEquals(true,choose(0,0,0x99ffffff.toInt()))
        assertNull(choose(white,white))
        assertNull(choose(0,0,0))
        assertNull(choose())
    }

    @Test fun secondaryLabelAvoidsDuplicatingProviderName() {
        assertNull(WidgetPickerSearch.secondaryLabel("Messaging", "Messaging"))
        assertNull(WidgetPickerSearch.secondaryLabel("Messaging", " messaging "))
        assertNull(WidgetPickerSearch.secondaryLabel("Clock", ""))
        assertEquals("Calendar", WidgetPickerSearch.secondaryLabel("Monthly view", "Calendar"))
    }
    @Test fun blankQueryShowsAll() {
        assertTrue(WidgetPickerSearch.matches("   ", "Calendar monthly", "Calendar", "com.example.calendar"))
    }
    @Test fun matchesLabelAndAppAcrossTerms() {
        assertTrue(WidgetPickerSearch.matches("CALENDAR monthly", "Monthly view", "Calendar", "com.example.calendar"))
        assertTrue(WidgetPickerSearch.matches("example calendar", "Monthly view", "Calendar", "com.example.calendar"))
    }
    @Test fun rejectsUnmatchedTerm() {
        assertFalse(WidgetPickerSearch.matches("calendar weather", "Monthly view", "Calendar", "com.example.calendar"))
    }
    @Test fun searchDoesNotConflateDifferentProviders() {
        assertTrue(WidgetPickerSearch.matches("clock", "Analogue clock", "Tools", "com.example.tools"))
        assertFalse(WidgetPickerSearch.matches("clock", "Calendar", "Tools", "com.example.tools"))
    }
}
