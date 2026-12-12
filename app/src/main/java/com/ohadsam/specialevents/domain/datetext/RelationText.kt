package com.ohadsam.specialevents.domain.datetext

import com.ohadsam.specialevents.domain.Gender

/** A family relation written inside a sentence, e.g. "אמא של דנה" or "Dana's mother": [label] is how it is kept ("אמא של דנה"). */
data class RelationHit(val relation: String, val ofName: String, val gender: Gender?) {
    val label: String get() = "$relation ${if (isEnglish) "of" else "של"} $ofName"
    private val isEnglish: Boolean get() = relation.all { it.code < ASCII_LIMIT }

    private companion object {
        const val ASCII_LIMIT = 128
    }
}

/**
 * Finds "<relation> של <name>" (Hebrew) and "<name>'s <relation>" / "<relation> of <name>" (English) in free text, so a sentence like
 * "אמא של דנה נולדה ב-17.10.1960" fills the relation of the date. The phrase is cut out of [remainder]: a name such as "מאי" must not be read
 * as the month May. Pure.
 */
internal object RelationText {
    class Read(val hit: RelationHit?, val remainder: String)

    private val HEBREW_FEMALE = listOf("אמא", "אימא", "אמה", "אמו", "אחות", "סבתא", "בת דודה", "בת", "נכדה", "אשתו", "אשת", "דודה", "גיסה", "כלה", "חמותו", "חמות", "בת זוג")
    private val HEBREW_MALE = listOf("אבא", "אבי", "אב", "אח", "סבא", "בן דוד", "בן", "נכד", "בעלה", "בעל", "דוד", "גיס", "חתן", "חמיו", "חם", "בן זוג")
    private val ENGLISH_FEMALE = listOf("mother", "mom", "mum", "sister", "grandmother", "grandma", "daughter", "granddaughter", "wife", "aunt", "cousin")
    private val ENGLISH_MALE = listOf("father", "dad", "brother", "grandfather", "grandpa", "son", "grandson", "husband", "uncle")

    private fun alternation(words: List<String>) = words.sortedByDescending { it.length }.joinToString("|") { Regex.escape(it) }

    /** One word: the first name is what the relation label needs, and a longer capture would swallow the start of the sentence. */
    private const val NAME = "([\\p{L}'\u05F3-]+)"
    private val HEBREW = Regex("(?<!\\p{L})(${alternation(HEBREW_FEMALE + HEBREW_MALE)}) של $NAME")
    private val ENGLISH_OF = Regex("(?<!\\p{L})(${alternation(ENGLISH_FEMALE + ENGLISH_MALE)}) of $NAME")
    private val ENGLISH_POSSESSIVE = Regex("(?<!\\p{L})(\\p{L}+)'s (${alternation(ENGLISH_FEMALE + ENGLISH_MALE)})(?!\\p{L})")

    fun read(text: String): Read {
        HEBREW.find(text)?.let { m -> return found(text, m, m.groupValues[1], m.groupValues[2], m.groupValues[1] in HEBREW_FEMALE) }
        ENGLISH_POSSESSIVE.find(text)?.let { m ->
            return found(text, m, m.groupValues[2], m.groupValues[1].replaceFirstChar { it.uppercase() }, m.groupValues[2] in ENGLISH_FEMALE)
        }
        ENGLISH_OF.find(text)?.let { m ->
            return found(text, m, m.groupValues[1], m.groupValues[2].replaceFirstChar { it.uppercase() }, m.groupValues[1] in ENGLISH_FEMALE)
        }
        return Read(null, text)
    }

    private fun found(text: String, m: MatchResult, relation: String, name: String, female: Boolean): Read =
        Read(RelationHit(relation, name, if (female) Gender.FEMALE else Gender.MALE), text.replaceRange(m.range, " ").replace(Regex("\\s+"), " ").trim())
}
