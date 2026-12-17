package com.ascend.app.data

import android.content.Context

/**
 * Small local settings store. Values stay in the app's private preferences and
 * never enter backups or source control.
 */
class AscendPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("ascend_settings", Context.MODE_PRIVATE)

    fun model(): String = prefs.getString(KEY_MODEL, DEFAULT_MODEL)
        ?.takeIf { it.isNotBlank() } ?: DEFAULT_MODEL

    fun saveModel(value: String) {
        val safe = value.trim()
        require(safe.isNotBlank()) { "Identyfikator modelu nie może być pusty." }
        prefs.edit().putString(KEY_MODEL, safe).apply()
    }

    fun instructions(): String = prefs.getString(KEY_INSTRUCTIONS, "") ?: ""

    fun saveInstructions(value: String) {
        prefs.edit().putString(KEY_INSTRUCTIONS, value.trim().take(2_000)).apply()
    }

    companion object {
        const val DEFAULT_MODEL = "openai/gpt-4o-mini"
        private const val KEY_MODEL = "model"
        private const val KEY_INSTRUCTIONS = "chat_instructions"
    }
}
