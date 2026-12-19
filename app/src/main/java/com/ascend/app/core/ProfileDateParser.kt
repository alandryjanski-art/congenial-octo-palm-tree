package com.ascend.app.core

import java.time.LocalDate
import java.util.Locale

/** Parses only explicit calendar dates written by the user, including common Polish formats. */
object ProfileDateParser {
    private val polishMonths = mapOf(
        "stycznia" to 1, "lutego" to 2, "marca" to 3, "kwietnia" to 4,
        "maja" to 5, "czerwca" to 6, "lipca" to 7, "sierpnia" to 8,
        "września" to 9, "wrzesnia" to 9, "października" to 10, "pazdziernika" to 10,
        "listopada" to 11, "grudnia" to 12
    )
    private val monthPattern = polishMonths.keys.sortedByDescending { it.length }.joinToString("|")

    fun parseExplicit(text: String): LocalDate? {
        val iso = Regex("(?<!\\d)(\\d{4})[-/.](\\d{1,2})[-/.](\\d{1,2})(?!\\d)").find(text)
        if (iso != null) {
            return safeDate(iso.groupValues[1].toInt(), iso.groupValues[2].toInt(), iso.groupValues[3].toInt())
        }

        val numeric = Regex("(?<!\\d)(\\d{1,2})[./-](\\d{1,2})[./-](\\d{4})(?!\\d)").find(text)
        if (numeric != null) {
            return safeDate(numeric.groupValues[3].toInt(), numeric.groupValues[2].toInt(), numeric.groupValues[1].toInt())
        }

        val polish = Regex("(?iu)(?<!\\d)(\\d{1,2})\\s+($monthPattern)\\s+(\\d{4})(?!\\d)")
            .find(text.lowercase(Locale("pl", "PL")))
        if (polish != null) {
            val month = polishMonths[polish.groupValues[2]] ?: return null
            return safeDate(polish.groupValues[3].toInt(), month, polish.groupValues[1].toInt())
        }
        return null
    }

    /** Redacts a saved birthday from later model-history context. */
    fun redactBirthdayMessage(text: String, savedBirthday: LocalDate?): String {
        if (savedBirthday == null) return text
        val day = savedBirthday.dayOfMonth
        val month = savedBirthday.monthValue
        val year = savedBirthday.year
        val monthWord = polishMonths.entries.firstOrNull { it.value == month }?.key.orEmpty()
        val variants = listOf(
            savedBirthday.toString(),
            "$day.$month.$year",
            "%02d.%02d.%04d".format(Locale.ROOT, day, month, year),
            "$day/$month/$year",
            "%02d/%02d/%04d".format(Locale.ROOT, day, month, year),
            "$day-$month-$year",
            "$day $monthWord $year"
        ).filter { it.isNotBlank() }
        val present = variants.any { text.contains(it, ignoreCase = true) } || parseExplicit(text) == savedBirthday
        return if (present) {
            "[Użytkownik podał datę urodzenia; pełna data została zapisana lokalnie i pominięta w kolejnych kontekstach AI.]"
        } else text
    }

    private fun safeDate(year: Int, month: Int, day: Int): LocalDate? =
        runCatching { LocalDate.of(year, month, day) }.getOrNull()
}
