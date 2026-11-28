package com.stillfocus.app

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

object LocaleHelper {
    const val LANG_SYSTEM = "system"
    const val LANG_EN = "en"
    const val LANG_HI = "hi"

    fun wrapContext(base: Context): Context {
        val prefs = base.getSharedPreferences("settings", Context.MODE_PRIVATE)
        val lang = prefs.getString("lang", LANG_SYSTEM) ?: LANG_SYSTEM
        if (lang != LANG_EN && lang != LANG_HI) return base
        val locale = Locale.forLanguageTag(lang)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }
}
