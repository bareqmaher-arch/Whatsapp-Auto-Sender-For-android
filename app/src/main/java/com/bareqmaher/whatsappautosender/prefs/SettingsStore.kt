package com.bareqmaher.whatsappautosender.prefs

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val language: String = "ar",       // "ar" or "en"
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultWhatsAppPackage: String? = null  // null = automatic
)

/**
 * Lightweight settings store backed by SharedPreferences so the language can be
 * read synchronously in [android.content.ContextWrapper.attachBaseContext].
 */
class SettingsStore private constructor(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(read())
    val state: StateFlow<AppSettings> = _state.asStateFlow()

    private fun read(): AppSettings = AppSettings(
        language = prefs.getString(KEY_LANG, "ar") ?: "ar",
        themeMode = runCatching {
            ThemeMode.valueOf(prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)!!)
        }.getOrDefault(ThemeMode.SYSTEM),
        defaultWhatsAppPackage = prefs.getString(KEY_WA_PKG, null)?.ifBlank { null }
    )

    val language: String get() = _state.value.language

    fun setLanguage(lang: String) {
        prefs.edit().putString(KEY_LANG, lang).apply()
        _state.value = _state.value.copy(language = lang)
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _state.value = _state.value.copy(themeMode = mode)
    }

    fun setDefaultWhatsAppPackage(pkg: String?) {
        prefs.edit().putString(KEY_WA_PKG, pkg).apply()
        _state.value = _state.value.copy(defaultWhatsAppPackage = pkg?.ifBlank { null })
    }

    companion object {
        private const val KEY_LANG = "language"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_WA_PKG = "default_wa_pkg"

        @Volatile private var INSTANCE: SettingsStore? = null
        fun get(context: Context): SettingsStore =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: SettingsStore(context).also { INSTANCE = it }
            }
    }
}
