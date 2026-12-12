package com.goreecloud.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/** Draw only in system-owned inset space, outside the interactive workspace. */
@Composable
internal fun BoxScope.SystemBarContrastScrims(darkSurface:Color, status:Boolean) {
    if(status) Spacer(Modifier.align(Alignment.TopCenter).fillMaxWidth()
        .windowInsetsTopHeight(WindowInsets.statusBars).background(darkSurface))
    Spacer(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
        .windowInsetsBottomHeight(WindowInsets.navigationBars).background(darkSurface))
    Spacer(Modifier.align(Alignment.CenterStart).fillMaxHeight()
        .windowInsetsStartWidth(WindowInsets.navigationBars).background(darkSurface))
    Spacer(Modifier.align(Alignment.CenterEnd).fillMaxHeight()
        .windowInsetsEndWidth(WindowInsets.navigationBars).background(darkSurface))
}
