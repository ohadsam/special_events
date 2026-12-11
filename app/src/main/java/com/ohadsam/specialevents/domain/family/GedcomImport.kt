package com.ohadsam.specialevents.domain.family

import com.ohadsam.specialevents.domain.Gender
import java.time.LocalDate

data class GedPerson(val xref: String, val name: String, val gender: Gender?, val birth: LocalDate?, val death: LocalDate?)

data class GedFamily(val husband: String?, val wife: String?, val children: List<String>, val marriage: LocalDate?)

/** [unusableDates] counts dates that were present but not a complete civil date (year only, "before 1950", a Hebrew-calendar date, ...). */
data class GedcomData(val people: List<GedPerson>, val families: List<GedFamily>, val unusableDates: Int)

/** Reads GEDCOM 5.5 text (the genealogy exchange format) leniently: only names, sex, birth/death/marriage dates and who is whose family. Pure. */
object GedcomImport {
    private const val MAX_RECORDS = 20_000
    private const val MAX_NAME = 200
    private val LINE = Regex("^\\s*(\\d+)\\s+(?:(@[^@\\s]+@)\\s+)?(\\S+)(?:\\s(.*))?$")
    private val MONTHS = listOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")
    private val APPROX = setOf("ABT", "EST", "CAL", "ABOUT")

    private class Indi(val xref: String) {
        var name: String? = null
        var sex: Gender? = null
        var birth: LocalDate? = null
        var death: LocalDate? = null
    }

    private class Fam {
        var husband: String? = null
        var wife: String? = null
        val children = ArrayList<String>()
        var marriage: LocalDate? = null
    }

    fun parse(text: String): GedcomData {
        val people = ArrayList<Indi>()
        val families = ArrayList<Fam>()
        var unusable = 0
        var indi: Indi? = null
        var fam: Fam? = null
        var event: String? = null
        for (raw in text.removePrefix("\uFEFF").lineSequence()) {
            val m = LINE.matchEntire(raw.trimEnd()) ?: continue
            val level = m.groupValues[1].toInt()
            val xref = m.groupValues[2]
            val tag = m.groupValues[3].uppercase()
            val value = m.groupValues[4].trim()
            if (level == 0) {
                indi = null
                fam = null
                event = null
                if (people.size + families.size >= MAX_RECORDS) break
                when {
                    tag == "INDI" && xref.isNotEmpty() -> indi = Indi(xref).also { people += it }
                    tag == "FAM" -> fam = Fam().also { families += it }
                }
                continue
            }
            val person = indi
            val family = fam
            if (level == 1) {
                event = tag
                when {
                    person != null && tag == "NAME" && person.name == null -> person.name = cleanName(value)
                    person != null && tag == "SEX" -> person.sex = when (value.uppercase().take(1)) { "M" -> Gender.MALE; "F" -> Gender.FEMALE; else -> null }
                    family != null && tag == "HUSB" -> family.husband = value
                    family != null && tag == "WIFE" -> family.wife = value
                    family != null && tag == "CHIL" -> family.children += value
                }
            } else if (level == 2 && tag == "DATE") {
                val date = parseDate(value)
                if (date == null) unusable++
                when {
                    person != null && event == "BIRT" && person.birth == null -> person.birth = date
                    person != null && event == "DEAT" && person.death == null -> person.death = date
                    family != null && event == "MARR" && family.marriage == null -> family.marriage = date
                }
            }
        }
        return GedcomData(
            people.mapNotNull { p -> p.name?.let { GedPerson(p.xref, it, p.sex, p.birth, p.death) } },
            families.map { GedFamily(it.husband, it.wife, it.children.toList(), it.marriage) },
            unusable,
        )
    }

    /** "Given /Surname/" -> "Given Surname". */
    private fun cleanName(raw: String): String? = raw.replace("/", " ").replace(Regex("\\s+"), " ").trim().take(MAX_NAME).ifEmpty { null }

    /** A complete civil date ("12 MAR 1950", also after ABT / EST / CAL); null for anything vaguer. */
    fun parseDate(raw: String): LocalDate? {
        var tokens = raw.trim().uppercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.firstOrNull()?.startsWith("@#") == true) {
            if (tokens.first() != "@#DGREGORIAN@") return null
            tokens = tokens.drop(1)
        }
        if (tokens.firstOrNull() in APPROX) tokens = tokens.drop(1)
        if (tokens.size != 3) return null
        val day = tokens[0].toIntOrNull() ?: return null
        val month = MONTHS.indexOf(tokens[1].take(3)).takeIf { it >= 0 }?.plus(1) ?: return null
        val year = tokens[2].toIntOrNull() ?: return null
        return runCatching { LocalDate.of(year, month, day) }.getOrNull()
    }
}
