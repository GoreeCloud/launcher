package com.goreecloud.launcher

/** White status icons on wallpaper; dark icons only on an opaque light screen. */
internal object StatusBarContrast {
    fun darkIcons(lightTheme:Boolean,opaqueScreen:Boolean):Boolean = lightTheme && opaqueScreen
}
