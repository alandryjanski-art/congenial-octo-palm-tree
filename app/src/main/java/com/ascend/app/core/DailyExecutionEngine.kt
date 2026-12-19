package com.ascend.app.core

import com.ascend.app.data.GoalItem
import com.ascend.app.data.MilestoneItem
import com.ascend.app.data.TaskItem
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Builds a factual daily briefing from existing local records. It never writes or invents tasks. */
object DailyExecutionEngine {
    fun buildBriefing(
        tasks: List<TaskItem>,
        goals: List<GoalItem>,
        milestones: List<MilestoneItem>,
        dueCardCount: Int,
        activeReminderCount: Int,
        today: LocalDate = LocalDate.now()
    ): String {
        val dateLabel = today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale("pl", "PL")))
        val openTasks = tasks.filter { !it.status.equals("done", ignoreCase = true) }
        val sorted = openTasks.sortedWith(
            compareBy<TaskItem> { task ->
                val due = parseDueDate(task.dueAt)
                when {
                    due != null && due.isBefore(today) -> 0
                    due == today -> 1
                    task.priority == "high" -> 2
                    due != null -> 3
                    else -> 4
                }
            }.thenBy { parseDueDate(it.dueAt) ?: LocalDate.MAX }
                .thenBy { priorityRank(it.priority) }
                .thenBy { it.id }
        )
        val selected = sorted.take(3)
        val overdue = openTasks.filter { parseDueDate(it.dueAt)?.isBefore(today) == true }
            .sortedBy { parseDueDate(it.dueAt) ?: LocalDate.MAX }

        return buildString {
            appendLine("CODZIENNY BRIEFING ASCEND")
            appendLine("Data: $dateLabel")
            appendLine()
            appendLine("NAJWAŻNIEJSZE RZECZY")
            if (selected.isEmpty()) {
                appendLine("Nie ma zapisanych otwartych zadań. Nie dopisano żadnych fikcyjnych obowiązków.")
                appendLine("Dobry pierwszy krok: wybierz jedną rzecz, która dziś naprawdę ma znaczenie.")
            } else {
                selected.forEachIndexed { index, task ->
                    val due = parseDueDate(task.dueAt)?.toString() ?: task.dueAt.ifBlank { "bez terminu" }
                    val priority = when (task.priority) { "high" -> "wysoki"; "low" -> "niski"; else -> "normalny" }
                    val tag = when {
                        parseDueDate(task.dueAt)?.isBefore(today) == true -> "ZALEGŁE"
                        parseDueDate(task.dueAt) == today -> "NA DZIŚ"
                        else -> priority.uppercase(Locale("pl", "PL"))
                    }
                    appendLine("${index + 1}. [$tag] ${task.title} | termin: $due | priorytet: $priority | ID: ${task.id}")
                }
            }
            appendLine()
            appendLine("KONTROLA TERMINÓW")
            appendLine("Zaległe zadania: ${overdue.size}")
            appendLine("Otwarte zadania z terminem na dziś: ${openTasks.count { parseDueDate(it.dueAt) == today }}")
            appendLine("Fiszki do powtórki: ${dueCardCount.coerceAtLeast(0)}")
            appendLine("Aktywne przypomnienia: ${activeReminderCount.coerceAtLeast(0)}")
            appendLine()
            appendLine("CELE I NASTĘPNE ETAPY")
            val activeGoals = goals.filter { it.status == "active" }.take(5)
            if (activeGoals.isEmpty()) {
                appendLine("Brak zapisanych aktywnych celów.")
            } else {
                activeGoals.forEach { goal ->
                    val next = milestones.firstOrNull { it.goalId == goal.id && it.status != "done" }
                    appendLine("- ${goal.title}: ${next?.title ?: "brak otwartego etapu w zapisanych danych"}")
                }
            }
            appendLine()
            appendLine("ZASADA: briefing pokazuje stan lokalnych danych. Nie oznacza zadań jako wykonane i nie tworzy nowych.")
        }
    }

    fun parseDueDate(raw: String): LocalDate? {
        val candidate = raw.trim().take(10)
        if (!Regex("\\d{4}-\\d{2}-\\d{2}").matches(candidate)) return null
        return runCatching { LocalDate.parse(candidate) }.getOrNull()
    }

    private fun priorityRank(value: String): Int = when (value) {
        "high" -> 0
        "normal" -> 1
        "low" -> 2
        else -> 1
    }
}
