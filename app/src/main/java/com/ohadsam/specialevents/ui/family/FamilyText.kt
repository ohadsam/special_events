package com.ohadsam.specialevents.ui.family

import android.content.Context
import com.ohadsam.specialevents.R
import com.ohadsam.specialevents.calendar.CalendarBasis
import com.ohadsam.specialevents.calendar.DualDate
import com.ohadsam.specialevents.calendar.HebrewDate
import com.ohadsam.specialevents.calendar.OriginDate
import com.ohadsam.specialevents.data.prefs.CalendarMode
import com.ohadsam.specialevents.domain.Gender
import com.ohadsam.specialevents.domain.family.Couple
import com.ohadsam.specialevents.domain.family.Relation
import com.ohadsam.specialevents.domain.family.TreePerson
import com.ohadsam.specialevents.ui.common.gregorianShort
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** The words of the family tree: dates of a person, the wedding label, and what one person is to another. */
object FamilyText {
    /** "17.10.1980 · י״ג בתשרי" (the second part only when the calendar mode shows both); null when the year is unknown. */
    fun date(origin: OriginDate?, mode: CalendarMode): String? {
        val o = origin ?: return null
        val year = o.year ?: return null
        return runCatching {
            val dual = if (o.basis == CalendarBasis.HEBREW) DualDate.fromHebrew(HebrewDate(year, o.month, o.day)) else DualDate.fromGregorian(LocalDate.of(year, o.month, o.day))
            when (mode) {
                CalendarMode.GREGORIAN -> gregorianShort(dual.gregorian)
                CalendarMode.HEBREW -> dual.hebrew.format()
                CalendarMode.DUAL -> gregorianShort(dual.gregorian) + " · " + dual.hebrew.format(withYear = false)
            }
        }.getOrNull()
    }

    private fun localDate(o: OriginDate?): LocalDate? {
        val y = o?.year ?: return null
        return runCatching { if (o.basis == CalendarBasis.HEBREW) HebrewDate(y, o.month, o.day).toLocalDate() else LocalDate.of(y, o.month, o.day) }.getOrNull()
    }

    /**
     * Up to three short lines for a box: born (with age), died (with age at death or years since). [compact] keeps a box readable by showing
     * only one calendar when the setting shows both (the full pair is in the person sheet).
     */
    fun lines(context: Context, p: TreePerson, today: LocalDate, mode: CalendarMode, compact: Boolean = true): List<String> {
        val shown = if (compact && mode == CalendarMode.DUAL) CalendarMode.GREGORIAN else mode
        val out = ArrayList<String>()
        val born = localDate(p.birth)
        val died = localDate(p.death)
        date(p.birth, shown)?.let { out += context.getString(R.string.tree_born, it) }
        if (p.death != null) {
            date(p.death, shown)?.let { out += context.getString(R.string.tree_died, it) }
            if (born != null && died != null) out += context.getString(R.string.number_age, ChronoUnit.YEARS.between(born, died).toInt())
            else if (died != null) out += context.getString(R.string.number_yahrzeit, ChronoUnit.YEARS.between(died, today).toInt())
        } else if (born != null) {
            out += context.getString(R.string.number_age, ChronoUnit.YEARS.between(born, today).toInt())
        }
        return out
    }

    /** The label on a couple's line: the year of the wedding. */
    fun weddingShort(c: Couple): String? = c.wedding?.year?.toString()

    /** "Wedding: 03.06.1962 · 64 years of marriage", or null without a date. */
    fun weddingLong(context: Context, c: Couple, today: LocalDate, mode: CalendarMode): String? {
        val text = date(c.wedding, mode) ?: return null
        val years = localDate(c.wedding)?.let { ChronoUnit.YEARS.between(it, today).toInt() }
        return context.getString(R.string.tree_wedding, text) + (years?.let { " · " + context.getString(R.string.number_anniversary, it) }.orEmpty())
    }

    fun relation(context: Context, relation: Relation, gender: Gender?): String = context.getString(relationRes(relation, gender))

    private fun relationRes(relation: Relation, gender: Gender?): Int = when (relation) {
        Relation.PARENT -> when (gender) { Gender.MALE -> R.string.rel_parent_m; Gender.FEMALE -> R.string.rel_parent_f; null -> R.string.rel_parent_n }
        Relation.CHILD -> when (gender) { Gender.MALE -> R.string.rel_child_m; Gender.FEMALE -> R.string.rel_child_f; null -> R.string.rel_child_n }
        Relation.SPOUSE -> when (gender) { Gender.MALE -> R.string.rel_spouse_m; Gender.FEMALE -> R.string.rel_spouse_f; null -> R.string.rel_spouse_n }
        Relation.SIBLING -> when (gender) { Gender.MALE -> R.string.rel_sibling_m; Gender.FEMALE -> R.string.rel_sibling_f; null -> R.string.rel_sibling_n }
        Relation.GRANDPARENT -> when (gender) { Gender.MALE -> R.string.rel_grandparent_m; Gender.FEMALE -> R.string.rel_grandparent_f; null -> R.string.rel_grandparent_n }
        Relation.GRANDCHILD -> when (gender) { Gender.MALE -> R.string.rel_grandchild_m; Gender.FEMALE -> R.string.rel_grandchild_f; null -> R.string.rel_grandchild_n }
        Relation.GREAT_GRANDPARENT -> when (gender) { Gender.MALE -> R.string.rel_great_grandparent_m; Gender.FEMALE -> R.string.rel_great_grandparent_f; null -> R.string.rel_great_grandparent_n }
        Relation.GREAT_GRANDCHILD -> when (gender) { Gender.MALE -> R.string.rel_great_grandchild_m; Gender.FEMALE -> R.string.rel_great_grandchild_f; null -> R.string.rel_great_grandchild_n }
        Relation.UNCLE_AUNT -> when (gender) { Gender.MALE -> R.string.rel_uncle_aunt_m; Gender.FEMALE -> R.string.rel_uncle_aunt_f; null -> R.string.rel_uncle_aunt_n }
        Relation.NIECE_NEPHEW -> when (gender) { Gender.MALE -> R.string.rel_niece_nephew_m; Gender.FEMALE -> R.string.rel_niece_nephew_f; null -> R.string.rel_niece_nephew_n }
        Relation.COUSIN -> when (gender) { Gender.MALE -> R.string.rel_cousin_m; Gender.FEMALE -> R.string.rel_cousin_f; null -> R.string.rel_cousin_n }
        Relation.PARENT_IN_LAW -> when (gender) { Gender.MALE -> R.string.rel_parent_in_law_m; Gender.FEMALE -> R.string.rel_parent_in_law_f; null -> R.string.rel_parent_in_law_n }
        Relation.CHILD_IN_LAW -> when (gender) { Gender.MALE -> R.string.rel_child_in_law_m; Gender.FEMALE -> R.string.rel_child_in_law_f; null -> R.string.rel_child_in_law_n }
        Relation.SIBLING_IN_LAW -> when (gender) { Gender.MALE -> R.string.rel_sibling_in_law_m; Gender.FEMALE -> R.string.rel_sibling_in_law_f; null -> R.string.rel_sibling_in_law_n }
        Relation.OTHER -> when (gender) { Gender.MALE -> R.string.rel_other_m; Gender.FEMALE -> R.string.rel_other_f; null -> R.string.rel_other_n }
        Relation.SELF -> when (gender) { Gender.MALE -> R.string.rel_self_m; Gender.FEMALE -> R.string.rel_self_f; null -> R.string.rel_self_n }
    }
}
