package com.goreecloud.launcher

/** Local settings lookup; no history, app inventory, or network access. */
internal object SettingsSearch {
    // Exact row titles keep aliases scoped to the relevant action.
    private val aliases = mapOf(
        "Work profile" to "work home two homes company",
        "GoreeCloud Glance" to "clock time weather date widget at a glance",
        "Work Brief" to "notifications waiting widget",
        "Next Work meeting" to "calendar event",
        "Personal app ranking" to "most used recent manual home app selection",
        "Work app ranking" to "most used recent manual home app selection",
        "Wallpapers" to "background picture photo",
        "Personal wallpaper" to "background picture photo",
        "Work wallpaper" to "background picture photo",
        "Setup Wizard" to "onboarding first run getting started",
        "Home grid" to "workspace layout density rows",
        "Home grid columns" to "workspace layout density width",
        "Dock apps per page" to "bottom bar capacity slots",
        "Manage dock apps" to "bottom bar pins shortcuts",
        "Dock appearance" to "bottom bar background glass transparency frosted frost dark tinted light solid clear",
        "Dock pages" to "bottom bar pagination overflow off on multiple",
        "Manage hidden apps" to "hide unhide reveal",
        "Favorites" to "star starred favourites",
        "Launcher theme" to "dark mode night mode light mode",
        "Icon pack" to "icon theme custom icons",
        "Icon labels" to "app names captions",
        "Home gestures" to "swipe double tap shortcuts",
        "Set as default launcher" to "home app default home",
        "Show notification badges" to "notification dots unread counts",
        "Android notification access" to "notification permission",
        "Layout backup and restore" to "export import save layout",
        "Local recovery copy" to "snapshot rollback",
        "Clear launch history" to "delete usage history",
        "Privacy & about" to "version information telemetry",
        "Search presentation" to "search window floating immersive"
    )

    /** Universal Search shows a setting only when every typed word starts a word of its name or its other names. */
    fun starts(query:String,title:String):Boolean{
        val words=(UniversalSearch.normalize(title)+" "+UniversalSearch.normalize(aliases[title].orEmpty())).split(' ')
        val terms=UniversalSearch.normalize(query).split(' ').filter{it.isNotBlank()}
        return terms.isNotEmpty()&&terms.all{term->words.any{it.startsWith(term)}}
    }

    fun matches(query: String, group: String, title: String, detail: String): Boolean {
        val terms = UniversalSearch.normalize(query).split(' ').filter { it.isNotBlank() }
        val fields = listOf(group, title, detail, aliases[title].orEmpty())
        val normalized = fields.map(UniversalSearch::normalize)
        return terms.all { term -> normalized.any { it.contains(term) } }
    }
}
