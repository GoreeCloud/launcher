package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class WidgetPickerSearchTest {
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
