package com.ascend.app.data

import android.content.Context
import com.ascend.app.core.HistoricalMentorEngine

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

    fun agentModel(agent: String): String =
        prefs.getString("agent_model_${agent.lowercase()}", "").orEmpty()

    fun modelForAgent(agent: String, fallback: String): String =
        agentModel(agent).ifBlank { fallback }

    fun saveAgentModel(agent: String, value: String) {
        prefs.edit().putString("agent_model_${agent.lowercase()}", value.trim().take(180)).apply()
    }

    fun historyMessages(): Int = prefs.getInt("history_messages", 24).coerceIn(4, 40)
    fun saveHistoryMessages(value: Int) { prefs.edit().putInt("history_messages", value.coerceIn(4, 40)).apply() }

    fun historyCharacters(): Int = prefs.getInt("history_characters", 48_000).coerceIn(8_000, 80_000)
    fun saveHistoryCharacters(value: Int) { prefs.edit().putInt("history_characters", value.coerceIn(8_000, 80_000)).apply() }

    fun responseTokens(): Int = prefs.getInt("response_tokens", 4_096).coerceIn(512, 8_192)
    fun saveResponseTokens(value: Int) { prefs.edit().putInt("response_tokens", value.coerceIn(512, 8_192)).apply() }

    fun temperature(): Double = prefs.getFloat("temperature", 0.4f).toDouble().coerceIn(0.0, 1.5)
    fun saveTemperature(value: Double) { prefs.edit().putFloat("temperature", value.toFloat().coerceIn(0f, 1.5f)).apply() }

    fun historicalMentorId(): String {
        val id = prefs.getString(KEY_HISTORICAL_MENTOR, "none") ?: "none"
        return if (HistoricalMentorEngine.isKnown(id)) id else "none"
    }

    fun saveHistoricalMentorId(value: String) {
        require(HistoricalMentorEngine.isKnown(value)) { "Nieznany mentor historyczny." }
        prefs.edit().putString(KEY_HISTORICAL_MENTOR, value).apply()
    }

    fun instructions(): String = prefs.getString(KEY_INSTRUCTIONS, "") ?: ""

    fun saveInstructions(value: String) {
        prefs.edit().putString(KEY_INSTRUCTIONS, value.trim().take(2_000)).apply()
    }

    companion object {
        const val DEFAULT_MODEL = "openai/gpt-4o-mini"
        private const val KEY_MODEL = "model"
        private const val KEY_INSTRUCTIONS = "chat_instructions"
        private const val KEY_HISTORICAL_MENTOR = "historical_mentor_id"
    }
}
