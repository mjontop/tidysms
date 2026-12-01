package com.linearsms.data.preferences

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val title: String) {
    SYSTEM("System Default"),
    DARK("Dark (Obsidian)"),
    LIGHT("Light (Minimalist)")
}

class AppPreferences private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("linearsms_preferences", Context.MODE_PRIVATE)

    private val _fontSize = MutableStateFlow(loadFontSize())
    val fontSize: StateFlow<AppFontSize> = _fontSize.asStateFlow()

    private val _themeMode = MutableStateFlow(loadThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private fun loadFontSize(): AppFontSize {
        val savedName = prefs.getString(KEY_FONT_SIZE, AppFontSize.DEFAULT.name)
        return AppFontSize.fromName(savedName)
    }

    fun setFontSize(size: AppFontSize) {
        prefs.edit().putString(KEY_FONT_SIZE, size.name).apply()
        _fontSize.value = size
    }

    private fun loadThemeMode(): ThemeMode {
        val saved = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        return runCatching { ThemeMode.valueOf(saved ?: ThemeMode.SYSTEM.name) }.getOrDefault(ThemeMode.SYSTEM)
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }

    fun hasPromptedDefaultSmsOnLaunch(): Boolean {
        return prefs.getBoolean(KEY_PROMPTED_DEFAULT_SMS, false)
    }

    fun setPromptedDefaultSmsOnLaunch(prompted: Boolean) {
        prefs.edit().putBoolean(KEY_PROMPTED_DEFAULT_SMS, prompted).apply()
    }

    companion object {
        private const val KEY_FONT_SIZE = "key_app_font_size"
        private const val KEY_THEME_MODE = "key_app_theme_mode"
        private const val KEY_PROMPTED_DEFAULT_SMS = "key_prompted_default_sms_on_launch"

        @Volatile
        private var INSTANCE: AppPreferences? = null

        fun getInstance(context: Context): AppPreferences {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AppPreferences(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
