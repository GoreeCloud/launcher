package com.goreecloud.launcher

/** Device-local accidental-edit protection, not authentication. Not portable in layout backups. */
internal object WorkspaceEditLock {
    const val KEY = "workspace_edit_locked"
    fun blockReason(mode:String,seeded:Boolean,pendingWidget:Boolean,recoveryBusy:Boolean):String? = when {
        !seeded -> "Finish initial layout setup first"
        pendingWidget -> "Finish or cancel the pending widget first"
        recoveryBusy -> "Finish the current layout recovery operation first"
        mode!="manual" -> "Choose Manual shortcuts before locking the layout"
        else -> null
    }
    fun protectedList(key:String):Boolean = key=="dock" || key==WorkSpace.DOCK || key=="home" ||
        key.startsWith("home_page_") || key.startsWith("members_folder:")
}
