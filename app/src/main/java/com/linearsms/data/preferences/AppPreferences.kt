package com.linearsms.data.preferences

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppPreferences private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("linearsms_preferences", Context.MODE_PRIVATE)

    private val _fontSize = MutableStateFlow(loadFontSize())
    val fontSize: StateFlow<AppFontSize> = _fontSize.asStateFlow()

    private fun loadFontSize(): AppFontSize {
        val savedName = prefs.getString(KEY_FONT_SIZE, AppFontSize.DEFAULT.name)
        return AppFontSize.fromName(savedName)
    }

    fun setFontSize(size: AppFontSize) {
        prefs.edit().putString(KEY_FONT_SIZE, size.name).apply()
        _fontSize.value = size
    }

    companion object {
        private const val KEY_FONT_SIZE = "key_app_font_size"

        @Volatile
        private var INSTANCE: AppPreferences? = null

        fun getInstance(context: Context): AppPreferences {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AppPreferences(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
