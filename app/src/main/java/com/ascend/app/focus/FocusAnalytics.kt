package com.ascend.app.focus

import com.ascend.app.data.FocusSession
import java.time.Instant
import java.time.ZoneId

data class FocusSummary(
    val totalSeconds: Long,
    val todaySeconds: Long,
    val sessionCount: Int,
    val activeDays: Int,
    val averageSessionSeconds: Long
)

/** Summarizes the last seven local calendar days and filters invalid/future records. */
object FocusAnalytics {
    fun summarize(
        sessions: List<FocusSession>,
        nowMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): FocusSummary {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val weekStart = today.minusDays(6).atStartOfDay(zone).toInstant().toEpochMilli()
        val valid = sessions.filter { session ->
            session.durationSeconds in 1..14_400 &&
                session.startedAt in weekStart..nowMillis
        }
        val total = valid.sumOf { it.durationSeconds.toLong() }
        val todayTotal = valid
            .filter { Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate() == today }
            .sumOf { it.durationSeconds.toLong() }
        val days = valid
            .map { Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate() }
            .distinct()
            .size
        return FocusSummary(
            totalSeconds = total,
            todaySeconds = todayTotal,
            sessionCount = valid.size,
            activeDays = days,
            averageSessionSeconds = if (valid.isEmpty()) 0L else total / valid.size
        )
    }
}
