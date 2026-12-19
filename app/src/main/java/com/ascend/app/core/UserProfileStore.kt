package com.ascend.app.core

import android.content.Context
import java.time.LocalDate
import java.time.Period

/**
 * User-controlled profile stored in app-private preferences.
 * The full date of birth stays local; AI request context receives age only.
 */
class UserProfileStore(context: Context) {
    private val preferences = context.getSharedPreferences("ascend_user_profile", Context.MODE_PRIVATE)

    init {
        if (!preferences.getBoolean(KEY_INITIALIZED, false)) {
            val editor = preferences.edit().putBoolean(KEY_INITIALIZED, true)
            if (preferences.getString(KEY_PROFILE, null).isNullOrBlank()) editor.putString(KEY_PROFILE, STARTER_PROFILE)
            editor.apply()
        }
    }

    fun profile(): String = preferences.getString(KEY_PROFILE, "").orEmpty()

    /** Context intentionally excludes the exact date of birth. */
    fun aiContext(today: LocalDate = LocalDate.now()): String = buildString {
        val saved = profile().trim()
        append(if (saved.isBlank()) "Profil nie został jeszcze uzupełniony." else saved)
        append("\n\n")
        val birthday = dateOfBirth()
        if (birthday == null) {
            append("Wiek: 13 lat (wiek podany wcześniej przez użytkownika; data urodzenia nie została jeszcze podana).")
        } else {
            append("Aktualny wiek: ${ageOn(birthday, today)} lat. Wiek jest obliczany automatycznie; pełna data urodzenia pozostaje lokalna i nie jest dołączana do zapytań AI.")
        }
    }

    fun dateOfBirth(): LocalDate? =
        preferences.getString(KEY_DATE_OF_BIRTH, null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    fun currentAge(today: LocalDate = LocalDate.now()): Int =
        dateOfBirth()?.let { ageOn(it, today) } ?: 13

    fun hasDateOfBirth(): Boolean = dateOfBirth() != null

    /** Opens a short-lived profile interview only after the user deliberately starts it. */
    fun startInterview() {
        preferences.edit().putLong(KEY_INTERVIEW_UNTIL, System.currentTimeMillis() + INTERVIEW_WINDOW_MS).apply()
    }

    fun interviewActive(now: Long = System.currentTimeMillis()): Boolean =
        preferences.getLong(KEY_INTERVIEW_UNTIL, 0L) > now

    fun endInterview() {
        preferences.edit().remove(KEY_INTERVIEW_UNTIL).apply()
    }

    fun saveDateOfBirth(value: LocalDate) {
        require(!value.isAfter(LocalDate.now())) { "Data urodzenia nie może przypadać w przyszłości." }
        require(value.isAfter(LocalDate.now().minusYears(120))) { "Podana data urodzenia jest nieprawidłowa." }
        preferences.edit().putString(KEY_DATE_OF_BIRTH, value.toString()).apply()
    }

    fun clearDateOfBirth() {
        preferences.edit().remove(KEY_DATE_OF_BIRTH).apply()
    }

    fun saveProfile(value: String) {
        preferences.edit().putString(KEY_PROFILE, value.trim().take(MAX_PROFILE_LENGTH)).apply()
    }

    /**
     * Adds the user's unedited answer from an explicitly started profile interview.
     * Only low-risk profile categories and non-sensitive text are accepted.
     */
    fun addInterviewFact(category: String, rawAnswer: String): Boolean {
        require(interviewActive()) { "Profil można uzupełniać przez rozmowę tylko w aktywnym wywiadzie rozpoczętym przez użytkownika." }
        require(category in ALLOWED_FACT_CATEGORIES) { "Nieznana kategoria informacji profilu." }
        val clean = rawAnswer.trim().take(MAX_FACT_LENGTH)
        require(ProfileFactPolicy.isAllowed(clean)) { "Ta informacja jest zbyt prywatna, aby zapisywać ją w profilu." }
        val label = CATEGORY_LABELS.getValue(category)
        val current = profile().trim()
        val entry = "- $label: $clean"
        if (current.contains(entry, ignoreCase = true)) return false
        val updated = listOf(current, entry).filter { it.isNotBlank() }.joinToString("\n")
        require(updated.length <= MAX_PROFILE_LENGTH) { "Profil jest pełny. Edytuj go w menu Profilu przed dodaniem kolejnych informacji." }
        preferences.edit()
            .putString(KEY_PROFILE, updated)
            .putLong(KEY_INTERVIEW_UNTIL, System.currentTimeMillis() + INTERVIEW_WINDOW_MS)
            .apply()
        return true
    }

    fun clearProfile() {
        preferences.edit()
            .remove(KEY_PROFILE)
            .remove(KEY_DATE_OF_BIRTH)
            .remove(KEY_INTERVIEW_UNTIL)
            .putBoolean(KEY_INITIALIZED, true)
            .apply()
    }

    companion object {
        const val MAX_PROFILE_LENGTH = 5_000
        const val MAX_FACT_LENGTH = 500
        val ALLOWED_FACT_CATEGORIES = setOf("education", "interests", "goals", "preferences", "strengths", "challenges")

        private const val KEY_PROFILE = "profile_text"
        private const val KEY_DATE_OF_BIRTH = "date_of_birth"
        private const val KEY_INITIALIZED = "profile_initialized"
        private const val KEY_INTERVIEW_UNTIL = "profile_interview_until"
        private const val INTERVIEW_WINDOW_MS = 45L * 60L * 1000L

        private val CATEGORY_LABELS = mapOf(
            "education" to "Nauka",
            "interests" to "Zainteresowania",
            "goals" to "Cele",
            "preferences" to "Preferencje",
            "strengths" to "Mocne strony",
            "challenges" to "Obszary do poprawy"
        )

        private const val STARTER_PROFILE = """
Podstawowy profil utworzony z informacji wcześniej podanych przez użytkownika. Można go swobodnie edytować.

Edukacja i najbliższe cele:
- Użytkownik uczy się w 7 klasie szkoły podstawowej.
- Chce poprawiać oceny i przygotować się do dostania się do liceum.
- Wcześniej wskazanym kontekstem lokalnym był Pleszew. Korzystaj z tej informacji tylko wtedy, gdy lokalizacja jest rzeczywiście potrzebna, np. przy edukacji lub lokalnych możliwościach.

Zainteresowania:
- Historia, geopolityka, geografia polityczna, ekonomia i mechanizmy rynkowe.
- Rozwój języka polskiego i angielskiego, retoryka, wystąpienia i psychologia przywództwa.
- Rozwijanie wiedzy, sprawności fizycznej i samodzielnego myślenia.

Długoterminowe ambicje:
- Użytkownik rozważa przyszłą działalność w polityce lub biznesie.
- Chce w przyszłości wzmacniać pozycję gospodarczą Polski i osiągnąć niezależność finansową.
- Inspirują go historia państwowości i przywództwo historyczne; oczekuje jednak krytycznej analizy, a nie bezrefleksyjnego kultu postaci.

Wartości i sposób pracy:
- Ważne są odpowiedzialność, dotrzymywanie słowa, pomaganie innym i służba wspólnocie.
- Najbardziej przydatne są konkretne wyjaśnienia, praktyczne zadania, sprawdzanie wiedzy i jasne następne kroki.
- Warto wspierać systematyczność bez zawstydzania i bez nierealistycznych harmonogramów.

Obszary, nad którymi użytkownik chce pracować:
- Ograniczanie bezmyślnego korzystania z telefonu, gier i krótkich filmów.
- Ograniczanie odkładania zadań i nadmiernego planowania bez przechodzenia do działania.
- Budowanie spokojnej samokontroli i regularnych nawyków.
"""
    }

    private fun ageOn(birthday: LocalDate, today: LocalDate): Int = Period.between(birthday, today).years
}

object ProfileFactPolicy {
    private val blockedWords = listOf(
        "adres domowy", "mój adres", "numer telefonu", "nr telefonu", "pesel",
        "hasło", "password", "api key", "token", "dane karty", "religia",
        "wyznanie", "poglądy polityczne", "partia polityczna", "diagnoza", "choroba"
    )

    fun isAllowed(value: String): Boolean {
        if (value.isBlank() || value.length > UserProfileStore.MAX_FACT_LENGTH) return false
        val normalized = value.lowercase()
        if (blockedWords.any(normalized::contains)) return false
        if (Regex("(?i)\\b(?:lek|leki|leczenie)\\b").containsMatchIn(value)) return false
        if (value.contains("@")) return false
        if (Regex("\\b\\d{9,}\\b").containsMatchIn(value)) return false
        if (Regex("(?i)\\b(?:ulica|ul\\.)\\s+[\\p{L}0-9]").containsMatchIn(value)) return false
        if (ProfileDateParser.parseExplicit(value) != null) return false
        return true
    }
}
