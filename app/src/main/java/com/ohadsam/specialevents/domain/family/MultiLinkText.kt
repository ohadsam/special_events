package com.ohadsam.specialevents.domain.family

import com.ohadsam.specialevents.domain.TextSearch

/** Several written ties understood at once: [resolved] are ready to save, [unclear] are the pieces of text that matched nobody (or more than one). */
data class LinkBatch(val resolved: List<LinkResolved>, val unclear: List<String>)

/**
 * Several ties in one line, separated by commas: "אמא של דנה, דני, יוסי" means mother of Dana, of Danny and of Yossi. A piece with no relation
 * word borrows the last one written before it, so the relation is typed once. Builds on [LinkText] for each single piece. Pure.
 */
object MultiLinkText {
    private val SEPARATORS = charArrayOf(',', '،', ';', '\n')
    private const val ASCII_LIMIT = 128

    private data class Piece(val original: String, val sentence: String)

    private fun pieces(text: String): List<Piece> {
        var word: String? = null
        var joiner = ""
        return text.split(*SEPARATORS).map { it.trim() }.filter { it.isNotEmpty() }.map { piece ->
            val intent = LinkText.parse(piece)
            if (intent != null) {
                word = intent.word
                joiner = if (intent.word.all { it.code < ASCII_LIMIT }) "of" else "של"
                Piece(piece, piece)
            } else {
                Piece(piece, word?.let { "$it $joiner $piece" } ?: piece)
            }
        }
    }

    fun resolve(text: String, candidates: List<LinkCandidate>): LinkBatch {
        val resolved = ArrayList<LinkResolved>()
        val unclear = ArrayList<String>()
        pieces(text).forEach { p ->
            val r = LinkText.resolve(p.sentence, candidates)
            if (r == null) unclear += p.original else resolved += r
        }
        return LinkBatch(resolved.distinctBy { it.role to it.candidate.id }, unclear)
    }

    /**
     * What to offer for the piece being typed, each as the whole new text (earlier pieces kept). After a finished piece a bare name is
     * offered (it borrows the relation), and the relation words are offered too in case the next tie is of another kind.
     */
    fun completions(text: String, candidates: List<LinkCandidate>): List<String> {
        val cut = text.lastIndexOfAny(SEPARATORS)
        val head = if (cut >= 0) text.substring(0, cut + 1).trimEnd() + " " else ""
        val tail = text.substring(cut + 1).trim()
        val done = resolve(if (cut >= 0) text.substring(0, cut) else "", candidates).resolved.map { it.candidate.id }.toSet()
        val fresh = candidates.filter { it.id !in done }
        val inherits = cut >= 0 && pieces(text.substring(0, cut)).isNotEmpty() && LinkText.parse(tail) == null
        val names = if (inherits) bareNames(tail, fresh) else emptyList()
        val sentences = LinkText.completions(tail, if (inherits) emptyList() else fresh)
        return (names + sentences).filter { it.trim() != tail }.distinct().map { head + it }
    }

    private fun bareNames(part: String, candidates: List<LinkCandidate>): List<String> {
        val p = TextSearch.normalize(part)
        if (p.isEmpty()) return emptyList()
        return candidates.filter { c -> TextSearch.normalize(c.name).let { n -> n.startsWith(p) || n.split(" ").any { it.startsWith(p) } } }.take(MAX_NAMES).map { it.name }
    }

    private const val MAX_NAMES = 6
}
