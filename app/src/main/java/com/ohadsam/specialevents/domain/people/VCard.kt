package com.ohadsam.specialevents.domain.people

import com.ohadsam.specialevents.calendar.CalendarBasis
import com.ohadsam.specialevents.calendar.OriginDate
import com.ohadsam.specialevents.domain.EventType
import com.ohadsam.specialevents.domain.SpecialEvent
import java.time.LocalDate

/** vCard 3.0, the contact format every address book reads. The person's dates travel as BDAY (a known Gregorian birthday) and as lines of the note. */
object VCard {
    /** [describe] words one date for the note ("יום נישואין: 3.6.1962"); the caller owns the language. */
    fun build(cards: List<PersonCard>, describe: (SpecialEvent) -> String): String = buildString {
        cards.forEach { c ->
            append("BEGIN:VCARD\r\nVERSION:3.0\r\n")
            val parts = c.name.trim().split(Regex("\\s+"), limit = 2)
            append("N:").append(escape(parts.getOrElse(1) { "" })).append(';').append(escape(parts[0])).append(";;;\r\n")
            append("FN:").append(escape(c.name)).append("\r\n")
            c.phone?.let { append("TEL;TYPE=CELL:").append(escape(it)).append("\r\n") }
            c.email?.let { append("EMAIL;TYPE=INTERNET:").append(escape(it)).append("\r\n") }
            birthday(c)?.let { append("BDAY:").append(it).append("\r\n") }
            val note = (listOfNotNull(c.person.notes) + c.events.map(describe)).joinToString("\n")
            if (note.isNotEmpty()) append("NOTE:").append(escape(note)).append("\r\n")
            append("END:VCARD\r\n")
        }
    }

    /** One contact read from a .vcf file. [birthday] may lack its year. */
    data class Entry(val name: String, val phone: String?, val email: String?, val birthday: OriginDate?, val note: String?)

    /** Reads vCard 2.1/3.0/4.0 text leniently: unreadable cards are skipped. At most [MAX_ENTRIES] cards. */
    fun parse(text: String): List<Entry> {
        val lines = ArrayList<String>()
        for (raw in text.split("\r\n", "\n", "\r")) {
            if ((raw.startsWith(" ") || raw.startsWith("\t")) && lines.isNotEmpty()) lines[lines.lastIndex] = lines.last() + raw.substring(1) else lines += raw
        }
        val out = ArrayList<Entry>()
        var props: MutableMap<String, String>? = null
        for (line in lines) {
            val upper = line.trim().uppercase()
            if (upper == "BEGIN:VCARD") {
                props = HashMap()
            } else if (upper == "END:VCARD") {
                props?.let { entryOf(it) }?.let { out += it }
                props = null
                if (out.size >= MAX_ENTRIES) break
            } else if (props != null) {
                val colon = line.indexOf(':')
                if (colon > 0) {
                    val key = line.substring(0, colon).substringBefore(';').trim().uppercase()
                    props.putIfAbsent(key, unescape(line.substring(colon + 1)))
                }
            }
        }
        return out
    }

    private fun entryOf(p: Map<String, String>): Entry? {
        val structured = p["N"]?.split(";")?.let { parts -> listOf(parts.getOrNull(1), parts.getOrNull(0)).filterNot { it.isNullOrBlank() }.joinToString(" ") }
        val name = (p["FN"]?.takeIf { it.isNotBlank() } ?: structured)?.trim()?.take(MAX_NAME)?.takeIf { it.isNotEmpty() } ?: return null
        return Entry(name, p["TEL"]?.trim()?.take(MAX_NAME)?.ifEmpty { null }, p["EMAIL"]?.trim()?.take(MAX_NAME)?.ifEmpty { null }, p["BDAY"]?.let(::parseBirthday), p["NOTE"]?.trim()?.take(MAX_NOTE)?.ifEmpty { null })
    }

    /** "1980-03-01", "19800301", "--03-01" and "--0301" (no year). */
    internal fun parseBirthday(raw: String): OriginDate? {
        val digits = raw.trim().substringBefore('T').filter { it.isDigit() }
        val (year, month, day) = when {
            raw.trim().startsWith("--") && digits.length == 4 -> Triple(null, digits.substring(0, 2).toInt(), digits.substring(2).toInt())
            digits.length == 8 -> Triple(digits.substring(0, 4).toInt(), digits.substring(4, 6).toInt(), digits.substring(6).toInt())
            else -> return null
        }
        if (runCatching { LocalDate.of(year ?: LEAP_YEAR, month, day) }.isFailure) return null
        return OriginDate(CalendarBasis.GREGORIAN, year, month, day)
    }

    private fun unescape(s: String) = s.replace("\\n", "\n").replace("\\N", "\n").replace("\\,", ",").replace("\\;", ";").replace("\\\\", "\\")

    private const val MAX_ENTRIES = 2000
    private const val MAX_NAME = 200
    private const val MAX_NOTE = 5000
    private const val LEAP_YEAR = 2000

    private fun birthday(c: PersonCard): String? = c.events.firstOrNull { it.type == EventType.BIRTHDAY && it.origin.basis == CalendarBasis.GREGORIAN && it.origin.year != null }?.let { e ->
        runCatching { LocalDate.of(e.origin.year!!, e.origin.month, e.origin.day).toString() }.getOrNull()
    }

    private fun escape(s: String) = s.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace("\r\n", "\n").replace("\n", "\\n")
}
