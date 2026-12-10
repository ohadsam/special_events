package com.ohadsam.specialevents.domain.family

import com.ohadsam.specialevents.calendar.OriginDate
import com.ohadsam.specialevents.domain.Gender

/**
 * How two events of the app are tied together in the family tree. [PARENT]: `fromId` is a parent of `toId`. [SPOUSE]: the two are a
 * couple ([viaId] may name the anniversary event that holds the wedding date). [SAME]: a birthday event and a memorial (yahrzeit)
 * event of one person, so the tree shows both dates on one box.
 */
enum class LinkKind { PARENT, SPOUSE, SAME }

data class PersonLink(val fromId: Long, val toId: Long, val kind: LinkKind, val viaId: Long? = null) {
    /** Couples and "same person" are unordered: they are stored with the smaller id first so a pair exists once. */
    fun normalized(): PersonLink = if (kind != LinkKind.PARENT && fromId > toId) copy(fromId = toId, toId = fromId) else this
}

/** One box of the tree: a person, possibly made of two events (birthday + memorial). [id] is the lowest event id of the person. */
data class TreePerson(
    val id: Long,
    val eventIds: List<Long>,
    val name: String,
    val gender: Gender?,
    val birth: OriginDate?,
    val death: OriginDate?,
    /** The event opened when the box is tapped (the birthday if there is one). */
    val openEventId: Long,
)

/** A couple, with the wedding date when an anniversary event was named. */
data class Couple(val a: Long, val b: Long, val wedding: OriginDate?, val weddingEventId: Long?)

/** What one person is to another (the label is picked by the UI, with the gender of the second person). */
enum class Relation {
    SELF, PARENT, CHILD, SPOUSE, SIBLING, GRANDPARENT, GRANDCHILD, UNCLE_AUNT, NIECE_NEPHEW, COUSIN,
    PARENT_IN_LAW, CHILD_IN_LAW, SIBLING_IN_LAW, GREAT_GRANDPARENT, GREAT_GRANDCHILD, OTHER,
}
