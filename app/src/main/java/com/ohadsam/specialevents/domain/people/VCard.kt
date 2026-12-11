package com.ohadsam.specialevents.domain.people

import com.ohadsam.specialevents.calendar.CalendarBasis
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

    private fun birthday(c: PersonCard): String? = c.events.firstOrNull { it.type == EventType.BIRTHDAY && it.origin.basis == CalendarBasis.GREGORIAN && it.origin.year != null }?.let { e ->
        runCatching { LocalDate.of(e.origin.year!!, e.origin.month, e.origin.day).toString() }.getOrNull()
    }

    private fun escape(s: String) = s.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace("\r\n", "\n").replace("\n", "\\n")
}
