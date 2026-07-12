package com.notifyupi.notifyupi.data

import android.content.Context

object AppPreferences {
    private const val PREFS_NAME = "notifyupi_prefs"
    private const val KEY_SERVICE_ENABLED = "service_enabled"
    private const val KEY_TTS_LANGUAGE = "tts_language"
    private const val KEY_TTS_RATE = "tts_rate"
    private const val KEY_ALLOWED_APPS = "allowed_apps"

    private val defaultApps = setOf(
        "com.whatsapp",
        "com.phonepe.app",
        "com.google.android.apps.nbu.paisa.user"
    )

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isServiceEnabled(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_SERVICE_ENABLED, true)
    }

    fun setServiceEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_SERVICE_ENABLED, enabled).apply()
    }

    fun getTtsLanguage(context: Context): String {
        return prefs(context).getString(KEY_TTS_LANGUAGE, "en-US") ?: "en-US"
    }

    fun setTtsLanguage(context: Context, language: String) {
        prefs(context).edit().putString(KEY_TTS_LANGUAGE, language).apply()
    }

    fun getTtsRate(context: Context): Float {
        return prefs(context).getFloat(KEY_TTS_RATE, 1.0f)
    }

    fun setTtsRate(context: Context, rate: Float) {
        prefs(context).edit().putFloat(KEY_TTS_RATE, rate).apply()
    }

    fun getAllowedApps(context: Context): Set<String> {
        return prefs(context).getStringSet(KEY_ALLOWED_APPS, defaultApps) ?: defaultApps
    }

    fun setAllowedApps(context: Context, packages: Set<String>) {
        prefs(context).edit().putStringSet(KEY_ALLOWED_APPS, packages).apply()
    }
}
