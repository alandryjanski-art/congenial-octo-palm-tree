package com.ascend.app.focus

import android.content.Context

/** Stores an unfinished timer locally so it survives navigation and app restarts. */
class FocusTimerStore(context: Context) {
    private val preferences = context.getSharedPreferences("ascend_focus_timer", Context.MODE_PRIVATE)

    fun load(nowMillis: Long = System.currentTimeMillis()): FocusTimerState {
        val minutes = preferences.getInt(KEY_MINUTES, 25).coerceIn(5, 90)
        val startedAt = preferences.getLong(KEY_STARTED_AT, 0L)
        if (startedAt <= 0L) return FocusTimerState(selectedMinutes = minutes)

        return FocusTimerState(
            selectedMinutes = minutes,
            remainingSeconds = preferences.getInt(KEY_REMAINING, minutes * 60).coerceIn(0, minutes * 60),
            elapsedSeconds = preferences.getInt(KEY_ELAPSED, 0).coerceIn(0, minutes * 60),
            startedAt = startedAt,
            running = preferences.getBoolean(KEY_RUNNING, false),
            label = preferences.getString(KEY_LABEL, "Nauka")?.take(80) ?: "Nauka",
            lastUpdatedAt = preferences.getLong(KEY_UPDATED_AT, nowMillis)
        ).advanceTo(nowMillis)
    }

    fun save(state: FocusTimerState) {
        val editor = preferences.edit().putInt(KEY_MINUTES, state.selectedMinutes.coerceIn(5, 90))
        if (state.startedAt <= 0L) {
            editor.remove(KEY_REMAINING)
                .remove(KEY_ELAPSED)
                .remove(KEY_STARTED_AT)
                .remove(KEY_RUNNING)
                .remove(KEY_LABEL)
                .remove(KEY_UPDATED_AT)
                .apply()
            return
        }
        editor.putInt(KEY_REMAINING, state.remainingSeconds.coerceIn(0, state.selectedMinutes * 60))
            .putInt(KEY_ELAPSED, state.elapsedSeconds.coerceIn(0, state.selectedMinutes * 60))
            .putLong(KEY_STARTED_AT, state.startedAt)
            .putBoolean(KEY_RUNNING, state.running)
            .putString(KEY_LABEL, state.label.take(80))
            .putLong(KEY_UPDATED_AT, state.lastUpdatedAt.takeIf { it > 0L } ?: System.currentTimeMillis())
            .apply()
    }

    private companion object {
        const val KEY_MINUTES = "duration_minutes"
        const val KEY_REMAINING = "remaining_seconds"
        const val KEY_ELAPSED = "elapsed_seconds"
        const val KEY_STARTED_AT = "started_at"
        const val KEY_RUNNING = "running"
        const val KEY_LABEL = "label"
        const val KEY_UPDATED_AT = "last_updated_at"
    }
}
