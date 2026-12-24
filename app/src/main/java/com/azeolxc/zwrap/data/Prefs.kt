package com.azeolxc.zwrap.data

import android.content.Context

class Prefs(context: Context) {
    private val prefs = context.getSharedPreferences("zwrap", Context.MODE_PRIVATE)

    var sortMode: SortMode
        get() = runCatching {
            SortMode.valueOf(prefs.getString(KEY_SORT, SortMode.NAME.name)!!)
        }.getOrDefault(SortMode.NAME)
        set(value) = prefs.edit().putString(KEY_SORT, value.name).apply()

    var sortDescending: Boolean
        get() = prefs.getBoolean(KEY_SORT_DESC, false)
        set(value) = prefs.edit().putBoolean(KEY_SORT_DESC, value).apply()

    var viewMode: ViewMode
        get() = runCatching {
            ViewMode.valueOf(prefs.getString(KEY_VIEW, ViewMode.DETAILED.name)!!)
        }.getOrDefault(ViewMode.DETAILED)
        set(value) = prefs.edit().putString(KEY_VIEW, value.name).apply()

    var showHidden: Boolean
        get() = prefs.getBoolean(KEY_HIDDEN, false)
        set(value) = prefs.edit().putBoolean(KEY_HIDDEN, value).apply()

    var lastPath: String?
        get() = prefs.getString(KEY_LAST_PATH, null)
        set(value) = prefs.edit().putString(KEY_LAST_PATH, value).apply()

    // Null follows the system theme until the user picks one.
    var darkTheme: Boolean?
        get() = if (prefs.contains(KEY_DARK_THEME)) {
            prefs.getBoolean(KEY_DARK_THEME, true)
        } else {
            null
        }
        set(value) = prefs.edit().apply {
            if (value == null) remove(KEY_DARK_THEME) else putBoolean(KEY_DARK_THEME, value)
        }.apply()

    var rootEnabled: Boolean
        get() = prefs.getBoolean(KEY_ROOT, false)
        set(value) = prefs.edit().putBoolean(KEY_ROOT, value).apply()

    var bookmarks: List<String>
        get() = prefs.getString(KEY_BOOKMARKS, "")
            ?.split('\n')
            ?.filter { it.isNotBlank() }
            ?: emptyList()
        set(value) = prefs.edit()
            .putString(KEY_BOOKMARKS, value.joinToString("\n"))
            .apply()

    companion object {
        const val KEY_SORT = "sort_mode"
        const val KEY_SORT_DESC = "sort_descending"
        const val KEY_VIEW = "view_mode"
        const val KEY_HIDDEN = "show_hidden"
        const val KEY_LAST_PATH = "last_path"
        const val KEY_BOOKMARKS = "bookmarks"
        const val KEY_ROOT = "root_enabled"
        const val KEY_DARK_THEME = "dark_theme"
    }
}
