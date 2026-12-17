package com.ascend.app

import com.ascend.app.data.FocusSession
import com.ascend.app.focus.FocusAnalytics
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class FocusAnalyticsTest {
    private val zone = ZoneId.of("Europe/Warsaw")
    private val now = LocalDate.of(2026, 12, 17)
        .atTime(20, 0)
        .atZone(zone)
        .toInstant()
        .toEpochMilli()

    @Test
    fun summarizesSevenLocalCalendarDaysAndToday() {
        val today = LocalDate.of(2026, 12, 17).atTime(8, 0).atZone(zone).toInstant().toEpochMilli()
        val yesterday = LocalDate.of(2026, 12, 16).atTime(8, 0).atZone(zone).toInstant().toEpochMilli()
        val old = LocalDate.of(2026, 12, 10).atTime(8, 0).atZone(zone).toInstant().toEpochMilli()
        val sessions = listOf(
            FocusSession(1, "Nauka", 1_500, today),
            FocusSession(2, "Czytanie", 900, yesterday),
            FocusSession(3, "Stara sesja", 600, old)
        )

        val summary = FocusAnalytics.summarize(sessions, now, zone)

        assertEquals(2_400L, summary.totalSeconds)
        assertEquals(1_500L, summary.todaySeconds)
        assertEquals(2, summary.sessionCount)
        assertEquals(2, summary.activeDays)
        assertEquals(1_200L, summary.averageSessionSeconds)
    }

    @Test
    fun ignoresFutureEmptyAndImplausiblyLongSessions() {
        val future = now + 60_000
        val sessions = listOf(
            FocusSession(1, "Przyszłość", 1_200, future),
            FocusSession(2, "Pusta", 0, now - 60_000),
            FocusSession(3, "Nieprawidłowa", 20_000, now - 120_000)
        )

        val summary = FocusAnalytics.summarize(sessions, now, zone)

        assertEquals(0L, summary.totalSeconds)
        assertEquals(0, summary.sessionCount)
        assertEquals(0, summary.activeDays)
    }

    @Test
    fun emptyHistoryProducesZeroMetrics() {
        val summary = FocusAnalytics.summarize(emptyList(), now, zone)

        assertEquals(0L, summary.totalSeconds)
        assertEquals(0L, summary.todaySeconds)
        assertEquals(0, summary.sessionCount)
        assertEquals(0, summary.activeDays)
        assertEquals(0L, summary.averageSessionSeconds)
    }
}
