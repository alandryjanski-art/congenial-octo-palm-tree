package com.ascend.app.core

import java.util.Locale

enum class MemoryCategory { GOAL, PREFERENCE, PROJECT, DECISION, PROGRESS, FACT, TEMPORARY }
data class MemoryAssessment(val category: MemoryCategory, val confidence: Double, val requiresConfirmation: Boolean, val reason: String)
object MemoryIntelligence {
    private val sensitive = listOf("hasło", "password", "api key", "apikey", "adres zamieszkania", "pesel", "numer karty", "konto bankowe")
    fun assess(title: String, content: String): MemoryAssessment {
        val text = "$title $content".lowercase(Locale.ROOT)
        if (sensitive.any(text::contains)) return MemoryAssessment(MemoryCategory.TEMPORARY, 0.0, true, "Treść może zawierać sekret lub dane prywatne. Nie zapisuj jej automatycznie.")
        val category = when {
            listOf("moim celem", "mój cel", "chcę osiągnąć", "cel:").any(text::contains) -> MemoryCategory.GOAL
            listOf("wolę", "preferuję", "lubię", "nie lubię").any(text::contains) -> MemoryCategory.PREFERENCE
            listOf("projekt", "buduję", "rozwijam").any(text::contains) -> MemoryCategory.PROJECT
            listOf("zdecydowałem", "decyzja", "ustaliliśmy").any(text::contains) -> MemoryCategory.DECISION
            listOf("postęp", "ukończyłem", "nauczyłem się").any(text::contains) -> MemoryCategory.PROGRESS
            listOf("jutro", "dzisiaj", "w tym tygodniu", "tymczasowo").any(text::contains) -> MemoryCategory.TEMPORARY
            else -> MemoryCategory.FACT
        }
        val explicit = listOf("zapamiętaj", "zapisz", "moim celem", "wolę", "preferuję", "ustaliliśmy").any(text::contains)
        return MemoryAssessment(category, if (explicit) 0.95 else 0.65, !explicit, if (explicit) "Informacja wygląda na świadomie wskazaną." else "Wymaga potwierdzenia przed trwałym zapisem.")
    }
}

data class PlannedStep(val title: String, val outcome: String, val order: Int)
object GoalPlanner {
    fun breakdown(goal: String): List<PlannedStep> {
        require(goal.isNotBlank()) { "Cel nie może być pusty." }
        val clean = goal.trim().take(180)
        return listOf(
            PlannedStep("Zdefiniuj rezultat", "Jednoznaczny opis ukończenia: $clean", 1),
            PlannedStep("Ustal punkt startowy", "Zbierz aktualny stan, ograniczenia i zasoby.", 2),
            PlannedStep("Podziel pracę na etapy", "Wybierz 3–5 mierzalnych kamieni milowych.", 3),
            PlannedStep("Wykonaj pierwszy krok", "Zrealizuj konkretną czynność i zapisz wynik.", 4),
            PlannedStep("Sprawdź postęp", "Porównaj wynik z celem i zaktualizuj działania.", 5)
        )
    }
}

data class StudyCard(val question: String, val answer: String)
object LearningEngine {
    fun cardsFromText(text: String): List<StudyCard> = text.lines().map { it.trim() }.filter { it.length >= 8 }.mapNotNull { line ->
        val separator = listOf(" - ", " – ", ": ", " = ").firstOrNull(line::contains) ?: return@mapNotNull null
        val parts = line.split(separator, limit = 2)
        if (parts[0].isBlank() || parts[1].isBlank()) null else StudyCard(parts[0].take(180), parts[1].take(500))
    }.take(40)
    fun grade(correct: Boolean, previousStreak: Int): Int = if (correct) (previousStreak + 1).coerceAtMost(12) else 0
}

data class AgentTask(val role: String, val objective: String)
object AgentCoordinator {
    fun delegate(task: String, complexity: Int): List<AgentTask> {
        val level = complexity.coerceIn(1, 10)
        if (level <= 3) return listOf(AgentTask("general", task))
        val roles = mutableListOf(AgentTask("planner", "Rozbij zadanie na etapy i określ kryteria: $task"))
        if (level >= 5) roles += AgentTask("specialist", "Wykonaj główną pracę merytoryczną: $task")
        if (level >= 7) roles += AgentTask("reviewer", "Sprawdź poprawność, luki i ryzyka: $task")
        return roles
    }
}

data class QualityReport(val score: Int, val warnings: List<String>)
object ResponseQuality {
    fun inspect(answer: String, hasSources: Boolean): QualityReport {
        val warnings = mutableListOf<String>()
        if (answer.isBlank()) warnings += "Brak treści odpowiedzi."
        if (answer.length > 18_000) warnings += "Odpowiedź jest bardzo długa."
        if (Regex("https?://").containsMatchIn(answer) && !hasSources) warnings += "Linki bez zarejestrowanych źródeł."
        if (listOf("na pewno", "gwarantuję", "bez wątpienia").any(answer.lowercase()::contains)) warnings += "Sprawdź, czy pewność jest uzasadniona."
        return QualityReport((100 - warnings.size * 18).coerceAtLeast(0), warnings)
    }
}
object ModelCostGuard {
    fun allowed(estimatedTokens: Int, dailyBudget: Int, usedToday: Int): Boolean =
        estimatedTokens > 0 && dailyBudget > 0 && usedToday >= 0 && estimatedTokens <= (dailyBudget - usedToday).coerceAtLeast(0)
}
object KnowledgeMatcher {
    fun overlap(left: String, right: String): Double {
        fun terms(value: String) = value.lowercase(Locale.ROOT).split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length >= 3 }.toSet()
        val a = terms(left); val b = terms(right)
        if (a.isEmpty() || b.isEmpty()) return 0.0
        return a.intersect(b).size.toDouble() / a.union(b).size.toDouble()
    }
}
