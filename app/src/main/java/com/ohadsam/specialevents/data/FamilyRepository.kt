package com.ohadsam.specialevents.data

import com.ohadsam.specialevents.data.db.AppDatabase
import com.ohadsam.specialevents.data.db.PersonLinkEntity
import com.ohadsam.specialevents.domain.family.LinkKind
import com.ohadsam.specialevents.domain.family.PersonLink
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** The ties of the family tree (who is whose parent, couples, birthday + memorial of one person). */
class FamilyRepository(db: AppDatabase) {
    private val dao = db.familyDao()

    val links: Flow<List<PersonLink>> = dao.observeLinks().map { rows -> rows.mapNotNull(::toDomain) }

    suspend fun snapshot(): List<PersonLink> = links.first()

    suspend fun add(link: PersonLink) {
        val l = link.normalized()
        if (l.fromId == l.toId) return
        dao.insert(PersonLinkEntity(l.fromId, l.toId, l.kind.name, l.viaId))
    }

    suspend fun addAll(links: List<PersonLink>) = dao.insertAll(links.map { it.normalized() }.filter { it.fromId != it.toId }.map { PersonLinkEntity(it.fromId, it.toId, it.kind.name, it.viaId) })

    suspend fun remove(link: PersonLink) {
        val l = link.normalized()
        dao.delete(l.fromId, l.toId, l.kind.name)
    }

    private fun toDomain(e: PersonLinkEntity): PersonLink? = LinkKind.entries.firstOrNull { it.name == e.kind }?.let { PersonLink(e.fromId, e.toId, it, e.viaId) }
}
