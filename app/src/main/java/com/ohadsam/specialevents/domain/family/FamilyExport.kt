package com.ohadsam.specialevents.domain.family

import com.ohadsam.specialevents.calendar.CalendarBasis
import com.ohadsam.specialevents.calendar.HebrewDate
import com.ohadsam.specialevents.calendar.OriginDate
import com.ohadsam.specialevents.domain.Gender
import java.time.LocalDate
import java.util.Locale

/** The tree as a standalone SVG picture (also the body of the printed page). Pure: the words come in as functions. */
object FamilyTreeSvg {
    private const val TITLE_BAND = 46f
    private const val NAME_MAX = 20
    private const val LINE_MAX = 26
    private const val PHOTO_R = 15f
    private val COLOR = Regex("#[0-9A-Fa-f]{6}")

    /** A tiny memorial candle in the box corner: a body and a flame, drawn so no emoji font is needed. */
    private fun candle(x: Float, y: Float) =
        """<rect x="${f(x)}" y="${f(y + 5)}" width="5" height="9" rx="1" fill="#625B70" stroke="none"/><ellipse cx="${f(x + 2.5f)}" cy="${f(y + 2.5f)}" rx="1.8" ry="3" fill="#FFB300" stroke="none"/>"""

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    private fun cut(s: String, max: Int) = if (s.length <= max) s else s.take(max - 1) + "…"

    /**
     * [lines] are the date lines of a box (up to three), [wedding] the short label on a couple's line, [rtl] flips the picture for
     * right-to-left readers, [highlight] boxes get a thick border. [accent] must be a validated "#RRGGBB".
     */
    fun build(
        layout: TreeLayout,
        lines: (TreePerson) -> List<String>,
        wedding: (Couple) -> String?,
        accent: String,
        rtl: Boolean,
        title: String? = null,
        highlight: Set<Long> = emptySet(),
        /** Border colour per person (validated "#RRGGBB"); people not in the map use [accent]. */
        branchColors: Map<Long, String> = emptyMap(),
        /** Small round photos (`data:image/` URIs) pinned to a box's corner. */
        photos: Map<Long, String> = emptyMap(),
    ): String {
        val l = if (rtl) layout.mirrored() else layout
        val top = if (title != null) TITLE_BAND else 0f
        val w = maxOf(l.width, 1f)
        val h = l.height + top
        val sb = StringBuilder()
        sb.append("""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${f(w)} ${f(h)}" width="${f(w)}" height="${f(h)}" font-family="sans-serif" direction="${if (rtl) "rtl" else "ltr"}">""")
        sb.append("""<rect width="${f(w)}" height="${f(h)}" fill="#FCF9FF"/>""")
        if (title != null) sb.append("""<text x="${f(w / 2)}" y="30" text-anchor="middle" font-size="20" font-weight="bold" fill="$accent">${esc(title)}</text>""")
        sb.append("""<g transform="translate(0 ${f(top)})" fill="none" stroke-linecap="round" stroke-linejoin="round">""")
        for (e in l.edges) {
            val pts = e.points.joinToString(" ") { "${f(it.x)},${f(it.y)}" }
            val stroke = if (e.kind == EdgeKind.SPOUSE) accent else "#80768C"
            val width = if (e.kind == EdgeKind.SPOUSE) "2.4" else "1.6"
            sb.append("""<polyline points="$pts" stroke="$stroke" stroke-width="$width"/>""")
            if (e.kind == EdgeKind.SPOUSE && e.points.size >= 2) {
                val mid = Pt((e.points.first().x + e.points.last().x) / 2f, e.points.first().y)
                val label = e.couple?.let(wedding)
                sb.append("""<text x="${f(mid.x)}" y="${f(mid.y - 6)}" text-anchor="middle" font-size="9" fill="#C2185B" stroke="none">♥${if (label != null) " " + esc(label) else ""}</text>""")
            }
        }
        for (n in l.nodes) {
            val p = n.person
            val dead = p.death != null
            val own = branchColors[p.id]?.takeIf { COLOR.matches(it) } ?: accent
            val border = if (p.id in highlight) "#FFB300" else own
            val bw = if (p.id in highlight) 4 else 1.6
            sb.append("""<rect x="${f(n.x)}" y="${f(n.y)}" width="${f(l.nodeWidth)}" height="${f(l.nodeHeight)}" rx="12" fill="${if (dead) "#F0EAF8" else "#FFFFFF"}" stroke="$border" stroke-width="$bw"/>""")
            val cx = n.x + l.nodeWidth / 2f
            sb.append("""<text x="${f(cx)}" y="${f(n.y + 22)}" text-anchor="middle" font-size="14.5" font-weight="bold" fill="#1B1B1F" stroke="none" style="unicode-bidi:plaintext">${esc(cut(p.name, NAME_MAX))}</text>""")
            if (dead) sb.append(candle(n.x + l.nodeWidth - 14f, n.y + 6f))
            photos[p.id]?.takeIf { it.startsWith("data:image/") }?.let { uri ->
                val r = PHOTO_R
                val px = n.x - r / 2f
                val py = n.y - r / 2f
                sb.append("""<clipPath id="c${p.id}"><circle cx="${f(px + r)}" cy="${f(py + r)}" r="${f(r)}"/></clipPath>""")
                sb.append("""<image href="${esc(uri)}" x="${f(px)}" y="${f(py)}" width="${f(r * 2)}" height="${f(r * 2)}" preserveAspectRatio="xMidYMid slice" clip-path="url(#c${p.id})"/>""")
                sb.append("""<circle cx="${f(px + r)}" cy="${f(py + r)}" r="${f(r)}" fill="none" stroke="$own" stroke-width="1.6"/>""")
            }
            lines(p).take(3).forEachIndexed { i, line ->
                sb.append("""<text x="${f(cx)}" y="${f(n.y + 40 + i * 14)}" text-anchor="middle" font-size="11.5" fill="#625B70" stroke="none" style="unicode-bidi:plaintext">${esc(cut(line, LINE_MAX))}</text>""")
            }
        }
        sb.append("</g></svg>")
        return sb.toString()
    }

    private fun f(v: Float): String = String.format(Locale.US, "%.1f", v).removeSuffix(".0")
}

/** GEDCOM 5.5.1, the genealogy exchange format: opens in family-tree programs and websites. Pure. */
object Gedcom {
    private val MONTHS = listOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")

    fun build(graph: FamilyGraph, appName: String, today: LocalDate): String {
        val ids = graph.people.keys.sorted()
        val indi = ids.withIndex().associate { (i, id) -> id to "@I${i + 1}@" }
        class Fam(val husband: Long?, val wife: Long?, val wedding: OriginDate?, val children: MutableList<Long> = ArrayList())
        val fams = LinkedHashMap<Set<Long>, Fam>()
        fun famOf(parents: List<Long>, wedding: OriginDate? = null): Fam = fams.getOrPut(parents.toSet()) {
            val sorted = parents.sortedBy { if (graph.people[it]?.gender == Gender.FEMALE) 1 else 0 }
            val h = sorted.firstOrNull { graph.people[it]?.gender != Gender.FEMALE }
            val w = sorted.firstOrNull { it != h }
            Fam(h, w, wedding)
        }
        graph.couples.forEach { famOf(listOf(it.a, it.b), it.wedding) }
        for ((child, parents) in graph.parentsOf) if (child in indi && parents.isNotEmpty()) famOf(parents).children.add(child)
        val famId = fams.keys.withIndex().associate { (i, k) -> k to "@F${i + 1}@" }
        val out = ArrayList<String>()
        out += listOf("0 HEAD", "1 SOUR $appName", "1 GEDC", "2 VERS 5.5.1", "2 FORM LINEAGE-LINKED", "1 CHAR UTF-8", "1 DATE ${gedDate(today)}")
        for (id in ids) {
            val p = graph.people.getValue(id)
            val parts = p.name.trim().split(Regex("\\s+"))
            val given = if (parts.size > 1) parts.dropLast(1).joinToString(" ") else parts.first()
            val surname = if (parts.size > 1) parts.last() else ""
            out += "0 ${indi.getValue(id)} INDI"
            out += "1 NAME $given /$surname/"
            when (p.gender) {
                Gender.MALE -> out += "1 SEX M"
                Gender.FEMALE -> out += "1 SEX F"
                null -> Unit
            }
            p.birth?.let { b -> out += "1 BIRT"; gedOrigin(b)?.let { out += "2 DATE $it" } }
            p.death?.let { d -> if (gedOrigin(d) != null) { out += "1 DEAT"; out += "2 DATE ${gedOrigin(d)}" } else out += "1 DEAT Y" }
            fams.entries.filter { (k, f) -> id in k && (f.husband == id || f.wife == id) }.forEach { (k, _) -> out += "1 FAMS ${famId.getValue(k)}" }
            fams.entries.filter { (_, f) -> id in f.children }.forEach { (k, _) -> out += "1 FAMC ${famId.getValue(k)}" }
        }
        for ((key, fam) in fams) {
            out += "0 ${famId.getValue(key)} FAM"
            fam.husband?.let { out += "1 HUSB ${indi.getValue(it)}" }
            fam.wife?.let { out += "1 WIFE ${indi.getValue(it)}" }
            fam.wedding?.let { w -> gedOrigin(w)?.let { out += "1 MARR"; out += "2 DATE $it" } }
            fam.children.forEach { out += "1 CHIL ${indi.getValue(it)}" }
        }
        out += "0 TRLR"
        return out.joinToString("\n") + "\n"
    }

    private fun gedDate(d: LocalDate) = "${d.dayOfMonth} ${MONTHS[d.monthValue - 1]} ${d.year}"

    /** A full date as GEDCOM wants it (a Hebrew date is converted to the civil date); null when the year is unknown. */
    private fun gedOrigin(o: OriginDate): String? {
        val year = o.year ?: return null
        return runCatching {
            if (o.basis == CalendarBasis.HEBREW) gedDate(HebrewDate(year, o.month, o.day).toLocalDate()) else gedDate(LocalDate.of(year, o.month, o.day))
        }.getOrNull()
    }
}
