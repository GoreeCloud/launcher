package com.goreecloud.launcher

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** Original 24-unit stroke outlines drawn with the same weight as the launcher's built-in glyphs. */
internal object LauncherGlyphs {
    val paths=mapOf(
        "grid" to "M4 4h4v4h-4zM10 4h4v4h-4zM16 4h4v4h-4zM4 10h4v4h-4zM10 10h4v4h-4zM16 10h4v4h-4zM4 16h4v4h-4zM10 16h4v4h-4zM16 16h4v4h-4z",
        "dock" to "M6 3h12a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2h-12a2 2 0 0 1 -2 -2v-14a2 2 0 0 1 2 -2zM8 17h8",
        "layout" to "M6 3h12a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2h-12a2 2 0 0 1 -2 -2v-14a2 2 0 0 1 2 -2zM4 9h16M11 9v12",
        "pages" to "M8 4h10a2 2 0 0 1 2 2v11M6 8h8a2 2 0 0 1 2 2v9a2 2 0 0 1 -2 2h-8a2 2 0 0 1 -2 -2v-9a2 2 0 0 1 2 -2z",
        "cloud" to "M7 19h10a4 4 0 0 0 0.6 -7.95a6 6 0 0 0 -11.5 -0.95a4.5 4.5 0 0 0 0.9 8.9z",
        "lock" to "M6 11h12a1.500 1.500 0 0 1 1.500 1.500v7a1.500 1.500 0 0 1 -1.500 1.500h-12a1.500 1.500 0 0 1 -1.500 -1.500v-7a1.500 1.500 0 0 1 1.500 -1.500zM8 11v-3.500a4 4 0 0 1 8 0v3.500M12 15v2",
        "unlock" to "M6 11h12a1.500 1.500 0 0 1 1.500 1.500v7a1.500 1.500 0 0 1 -1.500 1.500h-12a1.500 1.500 0 0 1 -1.500 -1.500v-7a1.500 1.500 0 0 1 1.500 -1.500zM8 11v-3.500a4 4 0 0 1 7.600 -1.700M12 15v2",
        "tip-up" to "M12 19v-13M6.500 11.500l5.500 -5.500l5.500 5.500",
        "tip-down" to "M12 5v13M6.500 12.500l5.500 5.500l5.500 -5.500",
        "tip-side" to "M4 12h16M8 8l-4 4l4 4M16 8l4 4l-4 4",
        "tip-hold" to "M9.500 5h5a4.500 4.500 0 0 1 4.500 4.500v5a4.500 4.500 0 0 1 -4.500 4.500h-5a4.500 4.500 0 0 1 -4.500 -4.500v-5a4.500 4.500 0 0 1 4.500 -4.500zM12 10v4M10 12h4",
        "image" to "M4 5.500h16v13h-16zM4 16l5 -5l4 4l2.500 -2.500l4.500 4.500M15.500 9v0.010",
        "zoomin" to "M10 3a7 7 0 1 0 0 14a7 7 0 1 0 0 -14zM15 15l6 6M7 10h6M10 7v6",
        "zoomout" to "M10 3a7 7 0 1 0 0 14a7 7 0 1 0 0 -14zM15 15l6 6M7 10h6",
        "reset" to "M4 12a8 8 0 1 0 2.600 -5.900M4 4v4.500h4.500",
        "spark" to "M11 3l1.900 5.100l5.100 1.900l-5.100 1.900l-1.900 5.100l-1.900 -5.100l-5.100 -1.900l5.100 -1.900zM19 16v4M17 18h4",
        "label" to "M5 19l7 -14l7 14M7.500 14h9",
        "size" to "M4 9v-5h5M20 15v5h-5M4 4l6.500 6.500M20 20l-6.500 -6.500",
        "shape" to "M9 3.500a5.500 5.500 0 1 0 0 11a5.500 5.500 0 1 0 0 -11zM17 10h2a1.500 1.500 0 0 1 1.500 1.500v7.500a1.500 1.500 0 0 1 -1.500 1.500h-7.500a1.500 1.500 0 0 1 -1.500 -1.500v-1.500",
        "palette" to "M12 3a9 9 0 1 0 0 18c1.600 0 2 -1 1.600 -2.100c-0.500 -1.400 0.300 -2.900 2 -2.900h2.400a3 3 0 0 0 3 -3.200c-0.300 -5.800 -4.100 -9.800 -9 -9.800zM7.500 11.500h0.010M10 7.500h0.010M15 7.500h0.010",
        "theme" to "M20 14.500a8.500 8.500 0 1 1 -10.500 -10.500a7 7 0 0 0 10.500 10.500z",
        "touch" to "M9 13.500v-8a1.750 1.750 0 0 1 3.500 0v5.500M12.500 11v-1.500a1.700 1.700 0 0 1 3.400 0v2.500M15.900 12v-0.800a1.600 1.600 0 0 1 3.200 0v3.800c0 3.500 -2.300 6 -5.800 6c-2.800 0 -4.300 -1.300 -5.500 -3.400l-2.500 -4.100a1.500 1.500 0 0 1 2.500 -1.600l1.200 1.600",
        "moon" to "M19.500 14.500a8 8 0 1 1 -10 -10a6.500 6.500 0 0 0 10 10z",
        "clock" to "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0 -18zM12 7.500v4.500l3 2",
        "backup" to "M12 15v-11M8 8l4 -4l4 4M4 15v4a1.500 1.500 0 0 0 1.500 1.500h13a1.500 1.500 0 0 0 1.500 -1.500v-4",
        "keyboard" to "M4.500 6h15a1.500 1.500 0 0 1 1.500 1.500v9a1.500 1.500 0 0 1 -1.500 1.500h-15a1.500 1.500 0 0 1 -1.500 -1.500v-9a1.500 1.500 0 0 1 1.500 -1.500zM7 10h0.010M11 10h0.010M15 10h0.010M8 14h8",
        "calculator" to "M6.500 3h11a1.500 1.500 0 0 1 1.500 1.500v15a1.500 1.500 0 0 1 -1.500 1.500h-11a1.500 1.500 0 0 1 -1.500 -1.500v-15a1.500 1.500 0 0 1 1.500 -1.500zM8.500 7h7M9 12h0.010M12 12h0.010M15 12h0.010M9 16h0.010M12 16h0.010M15 16h0.010",
        "globe" to "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0 -18zM3 12h18M12 3c5 5.500 5 12.500 0 18c-5 -5.500 -5 -12.500 0 -18z",
        "filter" to "M4 6h16M7 12h10M10 18h4",
        "updown" to "M8 19v-14M4.500 8.500l3.500 -3.500l3.500 3.500M16 5v14M12.500 15.500l3.500 3.500l3.500 -3.500",
        "convert" to "M5 8h14l-3.500 -3.500M19 16h-14l3.500 3.500",
        "check" to "M5 12.500l4.500 4.500l9.500 -9.500",
        "alarm" to "M12 6a7.500 7.500 0 1 0 0 15a7.500 7.500 0 1 0 0 -15zM12 9.500v4l2.500 1.700M3.500 6.500l3.500 -3M20.500 6.500l-3.500 -3",
        "battery" to "M4.500 8h12a1.500 1.500 0 0 1 1.500 1.500v5a1.500 1.500 0 0 1 -1.500 1.500h-12a1.500 1.500 0 0 1 -1.500 -1.500v-5a1.500 1.500 0 0 1 1.500 -1.500zM21 10.500v3M6.500 11v2M9.500 11v2",
        "drop" to "M12 3.500c3.500 4.200 6 7 6 10.200a6 6 0 0 1 -12 0c0 -3.200 2.500 -6 6 -10.200z",
        "sun" to "M12 8a4 4 0 1 0 0 8a4 4 0 1 0 0 -8zM12 2.500v2.500M12 19v2.500M2.500 12h2.500M19 12h2.500M5.300 5.300l1.800 1.800M16.900 16.900l1.800 1.800M5.300 18.700l1.800 -1.800M16.900 7.100l1.800 -1.800"
    )
}

/** Data-category color for settings navigation; product identity stays with the primary token. */
internal data class CategoryTone(val container:Color,val ink:Color)
internal object CategoryTones {
    private val light=mapOf(
        "Dock" to CategoryTone(Color(0xFFDCE9FB),Color(0xFF1D5FA8)),"App drawer" to CategoryTone(Color(0xFFEAE1FA),Color(0xFF6A4BA8)),
        "Folders" to CategoryTone(Color(0xFFFBE9C8),Color(0xFF805300)),"Universal Search" to CategoryTone(Color(0xFFD6F0DF),Color(0xFF1C693C)),
        "Appearance" to CategoryTone(Color(0xFFFBDFE8),Color(0xFFA0365E)),"Gestures & interaction" to CategoryTone(Color(0xFFDEE8F0),Color(0xFF3F5B73)),
        "Notification badges" to CategoryTone(Color(0xFFFCE0D4),Color(0xFF9E3F19)),"Privacy & recovery" to CategoryTone(Color(0xFFE8EFC9),Color(0xFF4F5F17)))
    private val dark=mapOf(
        "Dock" to CategoryTone(Color(0xFF1E3A5C),Color(0xFFA9CBFF)),"App drawer" to CategoryTone(Color(0xFF43326A),Color(0xFFD9C6FF)),
        "Folders" to CategoryTone(Color(0xFF533C0E),Color(0xFFF5CD84)),"Universal Search" to CategoryTone(Color(0xFF1B4A2F),Color(0xFF9FE0B5)),
        "Appearance" to CategoryTone(Color(0xFF5E2239),Color(0xFFFFB9CF)),"Gestures & interaction" to CategoryTone(Color(0xFF2C4254),Color(0xFFBDD2E3)),
        "Notification badges" to CategoryTone(Color(0xFF5C2A14),Color(0xFFFFBD9F)),"Privacy & recovery" to CategoryTone(Color(0xFF3A4614),Color(0xFFCFE092)))
    val names=light.keys
    fun of(title:String,scheme:ColorScheme)=(if(scheme.background.luminance()<.5f)dark else light)[title]
        ?:CategoryTone(scheme.primaryContainer,scheme.onPrimaryContainer)
}
