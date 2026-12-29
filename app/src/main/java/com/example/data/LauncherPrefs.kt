package com.example.data

import android.content.Context

enum class AppsLayout(val key: String, val label: String, val hint: String) {
    BENTO("bento", "ბენტო", "სხვადასხვა ზომის ბარათები"),
    GRID("grid", "ბადე", "ბევრი აპი ერთ ეკრანზე"),
    LIST("list", "სია", "სახელი და მისამართი"),
    CARDS("cards", "დიდი ბარათები", "რამდენიმე მთავარი აპი");

    companion object {
        fun fromKey(key: String?): AppsLayout = entries.firstOrNull { it.key == key } ?: BENTO
    }
}

/**
 * Look-and-feel choices of this phone. Layouts are keyed by category name, so they survive a
 * restore from the cloud (which recreates the categories) without a database change.
 */
class LauncherPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("launcher_ui", Context.MODE_PRIVATE)

    fun layouts(): Map<String, AppsLayout> = prefs.all
        .filterKeys { it.startsWith(LAYOUT_PREFIX) }
        .map { (key, value) -> key.removePrefix(LAYOUT_PREFIX) to AppsLayout.fromKey(value as? String) }
        .toMap()

    fun setLayout(category: String, layout: AppsLayout) {
        prefs.edit().putString(LAYOUT_PREFIX + category, layout.key).apply()
    }

    fun removeLayout(category: String) {
        prefs.edit().remove(LAYOUT_PREFIX + category).apply()
    }

    fun renameLayout(oldName: String, newName: String) {
        val layout = prefs.getString(LAYOUT_PREFIX + oldName, null) ?: return
        prefs.edit().remove(LAYOUT_PREFIX + oldName).putString(LAYOUT_PREFIX + newName, layout).apply()
    }

    /** null until the user picks a theme, meaning "follow the phone". */
    var darkTheme: Boolean?
        get() = if (prefs.contains(DARK_KEY)) prefs.getBoolean(DARK_KEY, false) else null
        set(value) {
            prefs.edit().apply { if (value == null) remove(DARK_KEY) else putBoolean(DARK_KEY, value) }.apply()
        }

    /** "Later" on the update dialog hides it until this moment. */
    var updatePostponedUntil: Long
        get() = prefs.getLong(UPDATE_LATER_KEY, 0L)
        set(value) = prefs.edit().putLong(UPDATE_LATER_KEY, value).apply()

    /** Sites the user asked to see as on a computer. */
    fun isDesktopMode(url: String): Boolean = url in (prefs.getStringSet(DESKTOP_KEY, emptySet()) ?: emptySet())

    fun setDesktopMode(url: String, desktop: Boolean) {
        val urls = (prefs.getStringSet(DESKTOP_KEY, emptySet()) ?: emptySet()).toMutableSet()
        if (desktop) urls.add(url) else urls.remove(url)
        prefs.edit().putStringSet(DESKTOP_KEY, urls).apply()
    }

    private companion object {
        const val DESKTOP_KEY = "desktop_urls"
        const val UPDATE_LATER_KEY = "update_later_until"
        const val LAYOUT_PREFIX = "layout:"
        const val DARK_KEY = "dark_theme"
    }
}
