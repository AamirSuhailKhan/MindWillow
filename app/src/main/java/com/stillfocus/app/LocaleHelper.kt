package com.stillfocus.app

import android.content.Context
import android.content.res.Configuration
import com.stillfocus.core.ModeCatalog
import com.stillfocus.core.ModeConfig
import java.util.Locale

object LocaleHelper {
    const val LANG_SYSTEM = "system"
    const val LANG_EN = "en"
    const val LANG_HI = "hi"

    private val builtinEnglishNames: Map<String, String> by lazy {
        ModeCatalog.defaultModes().associate { it.templateKey to it.name }
    }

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

    fun localizedModeName(context: Context, mode: ModeConfig): String {
        val defaultEnglish = builtinEnglishNames[mode.templateKey]
        if (mode.templateKey == "custom" || (defaultEnglish != null && mode.name != defaultEnglish)) {
            return mode.name
        }
        val resId = when (mode.templateKey) {
            "study" -> R.string.mode_title_study
            "kids" -> R.string.mode_title_kids
            "youtube_study" -> R.string.mode_title_youtube_study
            "deep_focus" -> R.string.mode_title_deep_focus
            "pomodoro" -> R.string.mode_title_pomodoro
            "exam" -> R.string.mode_title_exam
            "sleep" -> R.string.mode_title_sleep
            "work" -> R.string.mode_title_work
            "social_detox" -> R.string.mode_title_social_detox
            "reels_free" -> R.string.mode_title_reels_free
            "shorts_free" -> R.string.mode_title_shorts_free
            "browser_study" -> R.string.mode_title_browser_study
            "custom" -> R.string.mode_title_custom
            "safe_browsing" -> R.string.mode_title_safe_browsing
            "gaming_detox" -> R.string.mode_title_gaming_detox
            "morning_routine" -> R.string.mode_title_morning_routine
            "family_time" -> R.string.mode_title_family_time
            "reading" -> R.string.mode_title_reading
            "digital_minimalist" -> R.string.mode_title_digital_minimalist
            "weekend" -> R.string.mode_title_weekend
            "meeting" -> R.string.mode_title_meeting
            "meditation" -> R.string.mode_title_meditation
            "mindful" -> R.string.mode_title_mindful
            "screen_reduction", "screen_time_reduction" -> R.string.mode_title_screen_time_reduction
            "group_study" -> R.string.mode_title_group_study
            else -> 0
        }
        return if (resId != 0) context.getString(resId) else mode.name
    }

    fun resolveActiveLabel(
        context: Context,
        activeMode: ActiveModeState?,
        modeObj: ModeConfig?
    ): String? = when {
        activeMode?.sessionLabel?.isNotBlank() == true -> activeMode.sessionLabel
        modeObj != null -> localizedModeName(context, modeObj)
        else -> null
    }
}
