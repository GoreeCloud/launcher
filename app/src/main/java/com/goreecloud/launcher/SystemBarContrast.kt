package com.goreecloud.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush

/** Draw only in system-owned inset space, outside the interactive workspace. */
@Composable
internal fun BoxScope.SystemBarContrastScrims(darkSurface:Color, status:Boolean, wallpaperStatus:Boolean=false) {
    if(status) Spacer(Modifier.align(Alignment.TopCenter).fillMaxWidth()
        .windowInsetsTopHeight(WindowInsets.statusBars).background(darkSurface))
    // Never paint an opaque status strip over Home wallpaper. Fade only the inset,
    // retaining enough protection for white system glyphs over pale images.
    if(wallpaperStatus) Spacer(Modifier.align(Alignment.TopCenter).fillMaxWidth()
        .windowInsetsTopHeight(WindowInsets.statusBars)
        .background(Brush.verticalGradient(0f to Color.Black.copy(alpha=.54f),.72f to Color.Black.copy(alpha=.54f),1f to Color.Transparent)))
    Spacer(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
        .windowInsetsBottomHeight(WindowInsets.navigationBars).background(darkSurface))
    Spacer(Modifier.align(Alignment.CenterStart).fillMaxHeight()
        .windowInsetsStartWidth(WindowInsets.navigationBars).background(darkSurface))
    Spacer(Modifier.align(Alignment.CenterEnd).fillMaxHeight()
        .windowInsetsEndWidth(WindowInsets.navigationBars).background(darkSurface))
}
