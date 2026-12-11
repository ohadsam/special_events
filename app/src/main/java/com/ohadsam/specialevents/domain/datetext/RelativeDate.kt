package com.ohadsam.specialevents.domain.datetext

import java.time.LocalDate

/**
 * Dates written relative to today: "אתמול", "שלשום", "לפני שבועיים", "לפני 3 חודשים", "yesterday", "2 weeks ago", "a year ago". Pure.
 * Returns null when the text holds no such phrase; the caller then reads it as an ordinary date.
 */
internal object RelativeDate {
    private enum class Unit { DAY, WEEK, MONTH, YEAR }

    private val HEBREW_WORDS: Map<String, Pair<Int, Unit>> = mapOf(
        "יום" to (1 to Unit.DAY), "יומיים" to (2 to Unit.DAY), "שבוע" to (1 to Unit.WEEK), "שבועיים" to (2 to Unit.WEEK),
        "חודש" to (1 to Unit.MONTH), "חודשיים" to (2 to Unit.MONTH), "שנה" to (1 to Unit.YEAR), "שנתיים" to (2 to Unit.YEAR),
    )
    private val HEBREW_UNITS = mapOf("ימים" to Unit.DAY, "שבועות" to Unit.WEEK, "חודשים" to Unit.MONTH, "שנים" to Unit.YEAR)
    private val ENGLISH_UNITS = mapOf("day" to Unit.DAY, "week" to Unit.WEEK, "month" to Unit.MONTH, "year" to Unit.YEAR)

    private val HEBREW_COUNTED = Regex("לפני (\\d{1,3}) (ימים|שבועות|חודשים|שנים)(?!\\p{L})")
    private val HEBREW_WORD = Regex("לפני (יומיים|שבועיים|חודשיים|שנתיים|יום|שבוע|חודש|שנה)(?!\\p{L})")
    private val ENGLISH_COUNTED = Regex("(?<!\\p{L})(\\d{1,3}|an?) (day|week|month|year)s? ago(?!\\p{L})")
    private val ENGLISH_LAST = Regex("(?<!\\p{L})last (week|month|year)(?!\\p{L})")

    fun read(text: String, today: LocalDate): LocalDate? {
        val t = text.trim()
        return when {
            Regex("(?<!\\p{L})(?:אתמול|yesterday)(?!\\p{L})").containsMatchIn(t) -> today.minusDays(1)
            Regex("(?<!\\p{L})שלשום(?!\\p{L})").containsMatchIn(t) -> today.minusDays(2)
            Regex("(?<!\\p{L})(?:היום|today)(?!\\p{L})").containsMatchIn(t) -> today
            else -> HEBREW_COUNTED.find(t)?.let { m -> back(today, m.groupValues[1].toInt(), HEBREW_UNITS.getValue(m.groupValues[2])) }
                ?: HEBREW_WORD.find(t)?.let { m -> HEBREW_WORDS.getValue(m.groupValues[1]).let { (n, u) -> back(today, n, u) } }
                ?: ENGLISH_COUNTED.find(t)?.let { m -> back(today, m.groupValues[1].toIntOrNull() ?: 1, ENGLISH_UNITS.getValue(m.groupValues[2])) }
                ?: ENGLISH_LAST.find(t)?.let { m -> back(today, 1, ENGLISH_UNITS.getValue(m.groupValues[1])) }
        }
    }

    private fun back(today: LocalDate, n: Int, unit: Unit): LocalDate = when (unit) {
        Unit.DAY -> today.minusDays(n.toLong())
        Unit.WEEK -> today.minusWeeks(n.toLong())
        Unit.MONTH -> today.minusMonths(n.toLong())
        Unit.YEAR -> today.minusYears(n.toLong())
    }
}
