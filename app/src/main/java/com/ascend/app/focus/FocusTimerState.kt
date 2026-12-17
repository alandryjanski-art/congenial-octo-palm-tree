package com.ascend.app.focus

data class FocusTimerState(
    val selectedMinutes: Int = 25,
    val remainingSeconds: Int = 25 * 60,
    val elapsedSeconds: Int = 0,
    val startedAt: Long = 0L,
    val running: Boolean = false,
    val label: String = "Nauka",
    val lastUpdatedAt: Long = 0L
) {
    fun advanceTo(nowMillis: Long): FocusTimerState {
        if (!running || startedAt <= 0L || lastUpdatedAt <= 0L) return this
        val elapsedMillis = (nowMillis - lastUpdatedAt).coerceAtLeast(0L)
        val wholeSeconds = (elapsedMillis / 1_000L)
            .coerceAtMost(remainingSeconds.coerceAtLeast(0).toLong())
            .toInt()
        if (wholeSeconds == 0) return this
        return copy(
            remainingSeconds = (remainingSeconds - wholeSeconds).coerceAtLeast(0),
            elapsedSeconds = (elapsedSeconds + wholeSeconds).coerceAtMost(selectedMinutes.coerceIn(5, 90) * 60),
            lastUpdatedAt = nowMillis
        )
    }
}
