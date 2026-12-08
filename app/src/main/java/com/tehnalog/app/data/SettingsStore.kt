package com.tehnalog.app.data

import android.content.Context
import com.tehnalog.app.data.model.enumOrDefault
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val label: String) {
    SYSTEM("Prema sistemu"),
    LIGHT("Svetla"),
    DARK("Tamna"),
}

/** Jednostavna podešavanja u SharedPreferences. */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(enumOrDefault(prefs.getString(KEY_THEME, null), ThemeMode.SYSTEM))
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _technicianName = MutableStateFlow(prefs.getString(KEY_TECHNICIAN, "") ?: "")
    val technicianName: StateFlow<String> = _technicianName.asStateFlow()

    private val _includePhotos = MutableStateFlow(prefs.getBoolean(KEY_INCLUDE_PHOTOS, true))
    val includePhotosInBackup: StateFlow<Boolean> = _includePhotos.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _themeMode.value = mode
    }

    fun setTechnicianName(name: String) {
        prefs.edit().putString(KEY_TECHNICIAN, name).apply()
        _technicianName.value = name
    }

    fun setIncludePhotosInBackup(include: Boolean) {
        prefs.edit().putBoolean(KEY_INCLUDE_PHOTOS, include).apply()
        _includePhotos.value = include
    }

    private companion object {
        const val KEY_THEME = "theme_mode"
        const val KEY_TECHNICIAN = "technician_name"
        const val KEY_INCLUDE_PHOTOS = "backup_include_photos"
    }
}
