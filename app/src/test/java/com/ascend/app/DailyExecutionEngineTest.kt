package com.ascend.app

import com.ascend.app.core.DailyExecutionEngine
import com.ascend.app.data.GoalItem
import com.ascend.app.data.MilestoneItem
import com.ascend.app.data.TaskItem
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class DailyExecutionEngineTest {
    private val today = LocalDate.of(2026, 12, 19)

    @Test fun briefingSelectsAtMostThreeRealOpenPriorities() {
        val tasks = listOf(
            TaskItem(1, null, "Zaległe zadanie", "", "2026-12-18", "high", "open"),
            TaskItem(2, null, "Na dziś", "", "2026-12-19", "normal", "open"),
            TaskItem(3, null, "Wysoki priorytet", "", "", "high", "open"),
            TaskItem(4, null, "Dodatkowe", "", "", "normal", "open"),
            TaskItem(5, null, "Już zrobione", "", "2026-12-19", "high", "done")
        )
        val result = DailyExecutionEngine.buildBriefing(tasks, emptyList(), emptyList(), 2, 1, today)
        assertEquals(3, Regex("ID:").findAll(result).count())
        assertTrue(result.contains("Zaległe zadanie"))
        assertTrue(result.contains("Na dziś"))
        assertFalse(result.contains("Już zrobione"))
        assertFalse(result.contains("Dodatkowe"))
    }

    @Test fun emptyWorkspaceDoesNotInventTasksOrGoals() {
        val result = DailyExecutionEngine.buildBriefing(emptyList(), emptyList(), emptyList(), 0, 0, today)
        assertTrue(result.contains("Nie ma zapisanych otwartych zadań"))
        assertTrue(result.contains("Brak zapisanych aktywnych celów"))
        assertFalse(result.contains("ID:"))
    }

    @Test fun briefingShowsNextOpenMilestoneFromStoredGoal() {
        val goal = GoalItem(7, "Dostać się do liceum", "Cel", "active", 100)
        val milestones = listOf(
            MilestoneItem(1, 7, "Wybrać szkoły", "done"),
            MilestoneItem(2, 7, "Poprawić oceny", "open")
        )
        val result = DailyExecutionEngine.buildBriefing(emptyList(), listOf(goal), milestones, 1, 0, today)
        assertTrue(result.contains("Dostać się do liceum: Poprawić oceny"))
    }

    @Test fun dueDateParserAcceptsIsoDateAndRejectsAmbiguousText() {
        assertEquals(today, DailyExecutionEngine.parseDueDate("2026-12-19"))
        assertEquals(today, DailyExecutionEngine.parseDueDate("2026-12-19 18:00"))
        assertNull(DailyExecutionEngine.parseDueDate("jutro"))
    }
}
