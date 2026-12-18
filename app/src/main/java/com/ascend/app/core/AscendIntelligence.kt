package com.ascend.app.core

import java.text.Normalizer
import java.util.Locale

enum class MemoryCategory { GOAL, PREFERENCE, PROJECT, DECISION, PROGRESS, FACT, TEMPORARY }
data class MemoryAssessment(val category: MemoryCategory, val confidence: Double, val requiresConfirmation: Boolean, val reason: String)
object MemoryIntelligence {
    private val sensitiveTerms = listOf(
        "haslo", "password", "api key", "api_key", "apikey", "klucz api",
        "token dostepowy", "access token", "klucz prywatny", "private key",
        "pesel", "numer karty", "karta platnicza", "konto bankowe",
        "numer konta", "adres zamieszkania", "adres domowy", "mieszkam przy",
        "numer telefonu", "telefon kontaktowy", "wyniki badan", "diagnoza",
        "choroba", "stan zdrowia", "leki", "terapia"
    )
    private val emailPattern = Regex("[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}", RegexOption.IGNORE_CASE)
    private val longNumberPattern = Regex("(?<!\\d)(?:\\d[ -]?){13,19}(?!\\d)")
    private val pinPattern = Regex("\\bpin\\b", RegexOption.IGNORE_CASE)

    private fun normalize(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase(Locale.ROOT)

    fun containsSensitive(title: String, content: String): Boolean {
        val raw = "$title $content"
        val text = normalize(raw)
        return sensitiveTerms.any(text::contains) ||
            emailPattern.containsMatchIn(raw) ||
            longNumberPattern.containsMatchIn(raw) ||
            pinPattern.containsMatchIn(text)
    }

    fun explicitMemoryRequest(userMessage: String): Boolean {
        val text = normalize(userMessage)
        val markers = listOf(
            "zapamietaj", "zapamietaj to", "pamietaj ze", "pamietaj o tym", "nie zapomnij", "dodaj do pamieci",
            "zapisz w pamieci", "zapisz to w pamieci", "utrwal w pamieci", "chce zebys pamietal",
            "zaktualizuj pamiec", "zmien w pamieci", "popraw wspomnienie"
        )
        return markers.any(text::contains)
    }

    fun assess(title: String, content: String): MemoryAssessment {
        val text = normalize("$title $content")
        if (containsSensitive(title, content)) return MemoryAssessment(
            MemoryCategory.TEMPORARY, 0.0, true,
            "Treść może zawierać sekret, dane kontaktowe lub prywatne informacje. Nie zapisuj jej."
        )
        val category = when {
            listOf("moim celem", "moj cel", "chce osiagnac", "cel:").any(text::contains) -> MemoryCategory.GOAL
            listOf("wole", "preferuje", "lubie", "nie lubie").any(text::contains) -> MemoryCategory.PREFERENCE
            listOf("projekt", "buduje", "rozwijam").any(text::contains) -> MemoryCategory.PROJECT
            listOf("zdecydowalem", "decyzja", "ustalilismy").any(text::contains) -> MemoryCategory.DECISION
            listOf("postep", "ukonczylem", "nauczylem sie").any(text::contains) -> MemoryCategory.PROGRESS
            listOf("jutro", "dzisiaj", "w tym tygodniu", "tymczasowo").any(text::contains) -> MemoryCategory.TEMPORARY
            else -> MemoryCategory.FACT
        }
        val explicit = explicitMemoryRequest("$title $content") ||
            listOf("moim celem", "moj cel", "wole", "preferuje", "ustalilismy").any(text::contains)
        return MemoryAssessment(category, if (explicit) 0.95 else 0.65, !explicit,
            if (explicit) "Informacja wygląda na świadomie wskazaną." else "Wymaga potwierdzenia przed trwałym zapisem.")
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
