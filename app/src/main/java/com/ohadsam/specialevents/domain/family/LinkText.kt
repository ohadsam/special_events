package com.ohadsam.specialevents.domain.family

import com.ohadsam.specialevents.domain.TextSearch

/** What the person at hand is to the person named in the sentence: "אמא של דנה" = [PARENT_OF] דנה. */
enum class LinkRole { PARENT_OF, CHILD_OF, SPOUSE_OF }

/** A relation word, a name part (possibly partial) and what they mean. */
data class LinkIntent(val role: LinkRole, val word: String, val namePart: String)

/** Someone a link can point at: [id] is an event id of that person. */
data class LinkCandidate(val id: Long, val name: String)

/** The sentence understood completely: [candidate] is the one person the name part stands for. */
data class LinkResolved(val role: LinkRole, val word: String, val candidate: LinkCandidate) {
    /** The link between [personId] (the card at hand) and the candidate. */
    fun linkFor(personId: Long, weddingId: Long? = null): PersonLink = when (role) {
        LinkRole.PARENT_OF -> PersonLink(personId, candidate.id, LinkKind.PARENT)
        LinkRole.CHILD_OF -> PersonLink(candidate.id, personId, LinkKind.PARENT)
        LinkRole.SPOUSE_OF -> PersonLink(personId, candidate.id, LinkKind.SPOUSE, weddingId)
    }
}

/**
 * A family tie written as plain text, in Hebrew or English: "אמא של דנה", "בן זוג של יוסי", "father of Avi". [completions] offers what to
 * type next (relation words first, then the names that fit) and [resolve] turns a finished sentence into one person. Pure.
 */
object LinkText {
    private val WORDS: List<Pair<String, LinkRole>> = listOf(
        "אמא" to LinkRole.PARENT_OF, "אימא" to LinkRole.PARENT_OF, "אמה" to LinkRole.PARENT_OF, "אבא" to LinkRole.PARENT_OF, "אב" to LinkRole.PARENT_OF,
        "הורה" to LinkRole.PARENT_OF,
        "בן" to LinkRole.CHILD_OF, "בת" to LinkRole.CHILD_OF, "ילד" to LinkRole.CHILD_OF, "ילדה" to LinkRole.CHILD_OF,
        "בן זוג" to LinkRole.SPOUSE_OF, "בת זוג" to LinkRole.SPOUSE_OF, "בעל" to LinkRole.SPOUSE_OF, "אישה" to LinkRole.SPOUSE_OF, "אשה" to LinkRole.SPOUSE_OF,
        "mother" to LinkRole.PARENT_OF, "mom" to LinkRole.PARENT_OF, "father" to LinkRole.PARENT_OF, "dad" to LinkRole.PARENT_OF, "parent" to LinkRole.PARENT_OF,
        "son" to LinkRole.CHILD_OF, "daughter" to LinkRole.CHILD_OF, "child" to LinkRole.CHILD_OF,
        "wife" to LinkRole.SPOUSE_OF, "husband" to LinkRole.SPOUSE_OF, "spouse" to LinkRole.SPOUSE_OF, "partner" to LinkRole.SPOUSE_OF,
    )

    /** The words offered when nothing is typed yet: one or two per role, so the list stays short. */
    private val OFFERED = listOf("אמא", "אבא", "בן", "בת", "בן זוג", "בת זוג", "mother", "father", "son", "daughter", "wife", "husband")
    private const val MAX_COMPLETIONS = 6
    private val SEPARATOR = Regex("^(.+?)\\s+(?:של|of)(?:\\s+(.*))?$")

    private fun norm(s: String) = TextSearch.normalize(s)

    private fun roleOf(word: String): LinkRole? = WORDS.firstOrNull { it.first == norm(word) }?.second

    fun parse(text: String): LinkIntent? {
        val m = SEPARATOR.find(norm(text)) ?: return null
        val word = m.groupValues[1]
        val role = roleOf(word) ?: return null
        return LinkIntent(role, word, m.groupValues[2].trim())
    }

    /** Sentences to offer for [text]: "אמ" → "אמא של ", "אמא של ד" → "אמא של דנה", "אמא של דנה לוי" ... */
    fun completions(text: String, candidates: List<LinkCandidate>): List<String> {
        val t = norm(text)
        val intent = parse(text)
        if (intent == null) {
            if (t.contains(" של") || t.contains(" of")) return emptyList()
            // the common words come first, the rarer ones ("אמה") after them
            val pool = if (t.isEmpty()) OFFERED else (OFFERED + WORDS.map { it.first }).distinct().filter { it.startsWith(t) }
            return pool.take(MAX_COMPLETIONS).map { if (it.all { c -> c.code < ASCII_LIMIT }) "$it of " else "$it של " }
        }
        val joiner = if (intent.word.all { it.code < ASCII_LIMIT }) "of" else "של"
        val part = intent.namePart
        val fits = candidates.filter { part.isEmpty() || norm(it.name).split(" ").any { w -> w.startsWith(part) } || norm(it.name).startsWith(part) }
            .sortedBy { if (norm(it.name).startsWith(part)) 0 else 1 }
        return fits.take(MAX_COMPLETIONS).map { "${intent.word} $joiner ${it.name}" }
    }

    /** One person only: an exact name wins, otherwise a name part that fits a single candidate. Null = unclear or unknown. */
    fun resolve(text: String, candidates: List<LinkCandidate>): LinkResolved? {
        val intent = parse(text) ?: return null
        val part = intent.namePart
        if (part.isEmpty()) return null
        val exact = candidates.filter { norm(it.name) == part }
        val found = exact.singleOrNull() ?: if (exact.isEmpty()) {
            candidates.filter { c -> norm(c.name).let { n -> n.startsWith(part) || n.split(" ").first() == part } }.singleOrNull()
        } else {
            null
        }
        return found?.let { LinkResolved(intent.role, intent.word, it) }
    }

    private const val ASCII_LIMIT = 128
}
