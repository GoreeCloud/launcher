package com.goreecloud.launcher

import android.content.pm.ApplicationInfo

/** Uninstalling from a menu. The launcher only opens Android's own question; it never removes anything itself. */
internal object AppRemoval {
    const val LABEL="Uninstall"
    /** Apps that belong to the phone cannot be uninstalled, and an organization or a parent may forbid it. */
    fun offered(pkg:String,launcher:String,flags:Int,forbidden:Boolean)=
        !forbidden&&pkg!=launcher&&flags and ApplicationInfo.FLAG_SYSTEM==0&&flags and ApplicationInfo.FLAG_INSTALLED!=0
}
