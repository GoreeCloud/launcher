package com.goreecloud.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection

/** Wallpaper continues behind navigation. Gesture navigation needs no protection; three-button
 * navigation reports tappable insets and receives only a soft fade behind its white glyphs. */
@Composable
internal fun BoxScope.WallpaperNavigationFade() {
    val density=LocalDensity.current
    val direction=LocalLayoutDirection.current
    val buttons=WindowInsets.tappableElement
    if(buttons.getBottom(density)>0)Spacer(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
        .windowInsetsBottomHeight(WindowInsets.navigationBars)
        .background(Brush.verticalGradient(listOf(Color.Transparent,Color.Black.copy(alpha=.42f)))))
    if(buttons.getLeft(density,direction)>0||buttons.getRight(density,direction)>0){
        Spacer(Modifier.align(Alignment.CenterStart).fillMaxHeight().windowInsetsStartWidth(WindowInsets.navigationBars).background(Color.Black.copy(alpha=.28f)))
        Spacer(Modifier.align(Alignment.CenterEnd).fillMaxHeight().windowInsetsEndWidth(WindowInsets.navigationBars).background(Color.Black.copy(alpha=.28f)))
    }
}
