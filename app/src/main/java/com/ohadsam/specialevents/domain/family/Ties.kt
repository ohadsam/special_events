package com.ohadsam.specialevents.domain.family

import com.ohadsam.specialevents.domain.SpecialEvent

/** One family tie as seen from a person: [mineIsFrom] = their date is the parent (PARENT) or the first of the pair. */
data class Tie(val kind: LinkKind, val otherName: String, val mineIsFrom: Boolean)

object Ties {
    /** The ties of the person whose dates are [mine], without the "same person" links and without ties between their own dates. */
    fun of(mine: Set<Long>, events: List<SpecialEvent>, links: List<PersonLink>): List<Tie> {
        val byId = events.associateBy { it.id }
        return links.filter { it.kind != LinkKind.SAME && (it.fromId in mine || it.toId in mine) && !(it.fromId in mine && it.toId in mine) }.mapNotNull { l ->
            val fromMe = l.fromId in mine
            val other = byId[if (fromMe) l.toId else l.fromId] ?: return@mapNotNull null
            Tie(l.kind, other.personName?.takeIf { it.isNotBlank() } ?: other.title, fromMe)
        }
    }
}
