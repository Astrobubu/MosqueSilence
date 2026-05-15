package com.astrobubu.mosquesilence

import android.content.Context

class AppPrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)

    var autoSilenceEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_SILENCE, false)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_SILENCE, value).apply()

    var darkModeEnabled: Boolean
        get() = prefs.getBoolean(KEY_DARK_MODE, true)
        set(value) = prefs.edit().putBoolean(KEY_DARK_MODE, value).apply()

    var onboardingComplete: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_COMPLETE, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETE, value).apply()

    val radiusMeters: Int
        get() = 50

    var lastServiceMessage: String
        get() = prefs.getString(KEY_LAST_SERVICE_MESSAGE, "Waiting for location") ?: "Waiting for location"
        set(value) = prefs.edit().putString(KEY_LAST_SERVICE_MESSAGE, value).apply()

    companion object {
        private const val KEY_AUTO_SILENCE = "auto_silence"
        private const val KEY_DARK_MODE = "dark_mode"
        private const val KEY_LAST_SERVICE_MESSAGE = "last_service_message"
        private const val KEY_ONBOARDING_COMPLETE = "onboarding_complete"
    }
}
