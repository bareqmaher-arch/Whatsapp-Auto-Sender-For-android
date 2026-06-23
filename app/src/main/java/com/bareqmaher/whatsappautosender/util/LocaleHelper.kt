package com.bareqmaher.whatsappautosender.util

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

object LocaleHelper {

    /** Returns a context configured with [language] ("ar" / "en"), including layout direction. */
    fun wrap(base: Context, language: String): Context {
        val locale = Locale(language)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }
}
