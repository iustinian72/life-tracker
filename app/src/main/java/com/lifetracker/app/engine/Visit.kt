package com.lifetracker.app.engine

import kotlin.math.*

/** One line of the page: what it usually was, day by day, next to the same number of days before. */
class VisitRow(val key: String, val label: String, /** Named by the person, so never translated. */ val own: Boolean, val usual: String, val range: String, val before: String, val counted: Int, /** One value a day, blank where nothing was written down. */ val v: DoubleArray, val lo: Double, val hi: Double)

/**
 * A page to take to a doctor or therapist: what was written down over the last weeks, without scores, colours that judge, money or notes.
 * It says how many days each number stands on, because gaps matter there.
 */
class Visit(val sn: Snap, val days: Int, /** Left out by the person. */ off: Set<String> = emptySet(), /** What they want to ask, in their own words. */ val ask: List<String> = emptyList()) {
    private val e = sn.e; private val to = e.li; private val from = max(0, to - days + 1)
    val first = e.date(from); val last = e.date(to); val span = to - from + 1
    val logged = (from..to).count { e.logged[it] }
    private fun row(key: String, label: String, own: Boolean, a: DoubleArray, say: (Double) -> String, floor: Double? = null, top: Double? = null, /** Yes or no: counted in days. */ yes: Boolean = false): VisitRow? { val v = DoubleArray(span) { a[from + it] }; val l = v.filter { it.ok }; if (l.size < 3) return null
        val b = (max(0, from - days) until from).map { a[it] }.filter { it.ok }; val lo = pctl(l, .1); val hi = pctl(l, .9); val y = say(hi); val unit = y.substringAfterLast(' ', ""); val x = say(lo).let { if (unit in ONCE) it.removeSuffix(" $unit") else it }
        fun days(q: List<Double>) = "${q.count { it > 0 }} of ${q.size} days"
        return VisitRow(key, label, own, if (yes) days(l) else say(l.average()), if (yes) "" else if (x == y || say(lo) == y) y else "$x to $y", if (b.size < 3) "" else if (yes) days(b) else say(b.average()), l.size, v, floor ?: min(l.min(), lo), top ?: max(l.max(), hi)) }
    private val all: List<VisitRow> by lazy { buildList {
        for (s in STATS) if (s.cat in e.cats && sn.data.shows(s)) row(s.name, s.label, false, e[s], { v -> when (s) { S.MOOD, S.SOCIAL -> Fmt.n1(v); S.STEPS -> Fmt.n0(v); S.WATER -> "${Fmt.n0(v)} ml"; else -> Fmt.stat(s, v) } }, if (s == S.MOOD || s == S.SOCIAL) 1.0 else if (s == S.STEPS || s == S.EXER) 0.0 else null, if (s == S.MOOD || s == S.SOCIAL) 10.0 else null)?.let(::add)
        for (t in sn.data.live) row("own:${t.id}", t.name, true, e.own(t), t::say, if (t.kind == "scale") 1.0 else 0.0, if (t.kind == "scale") 10.0 else if (t.kind == "yes") 1.0 else null, t.kind == "yes")?.let(::add) } }
    /** Everything there is enough of, to choose from. */ val choice: List<Pair<String, VisitRow>> get() = all.map { it.key to it }
    val rows: List<VisitRow> by lazy { all.filter { it.key !in off } }
    /** Plain counts a doctor asks for. */
    val facts: List<String> by lazy { buildList {
        fun n(s: S, f: (Double) -> Boolean) = (from..to).count { e[s][it].ok && f(e[s][it]) }
        fun of(s: S) = (from..to).count { e[s][it].ok }
        val on = rows.map { it.key }.toSet()
        if (S.SLEEP.name in on) add("Nights under 6 hours: ${n(S.SLEEP) { it < 6 }} of ${of(S.SLEEP)}"); if (S.MOOD.name in on) add("Days with a mood of 3 or lower: ${n(S.MOOD) { it <= 3 }} of ${of(S.MOOD)}")
        if (S.EXER.name in on || S.STEPS.name in on) add("Days with a workout: ${(from..to).count { e.trained[it] }} of $logged") } }
    /** Illness, travel and other stretches that change what is normal. */
    val events: List<Pair<Event, String>> by lazy { sn.data.events.filter { it.start <= last && (it.end ?: Int.MAX_VALUE) >= first }.sortedBy { it.start }.takeLast(5).map { it to if (it.end == null) "since ${Fmt.dm(it.start)}" else if (it.end == it.start) Fmt.dm(it.start) else "${Fmt.dm(it.start)} to ${Fmt.dm(it.end)}" } }
    val enough get() = rows.isNotEmpty()

    companion object { private val ONCE = setOf("ml", "kcal", "kg", "g", "km"); val STATS = listOf(S.SLEEP, S.BED, S.WAKE, S.MOOD, S.SOCIAL, S.STEPS, S.EXER, S.WEIGHT, S.WATER, S.KCAL, S.PHONE, S.COUNTER); val SPANS = listOf(14, 30, 90) }
}

/** One picture as a PDF page of A4. Written by hand, because it is only a few lines and needs no library. [jpeg] is [w] by [h] pixels. */
fun pdfPage(jpeg: ByteArray, w: Int, h: Int, title: String): ByteArray { val out = java.io.ByteArrayOutputStream(); val at = ArrayList<Int>()
    fun put(s: String) = out.write(s.toByteArray(Charsets.ISO_8859_1))
    fun part(s: String) { at += out.size(); put("${at.size} 0 obj\n$s\nendobj\n") }
    val name = "FEFF" + title.map { "%04X".format(it.code) }.joinToString(""); val draw = "q 595.28 0 0 841.89 0 0 cm /P Do Q"
    put("%PDF-1.4\n%\u00E2\u00E3\u00CF\u00D3\n"); part("<< /Type /Catalog /Pages 2 0 R >>"); part("<< /Type /Pages /Kids [3 0 R] /Count 1 >>"); part("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595.28 841.89] /Resources << /XObject << /P 4 0 R >> >> /Contents 5 0 R >>")
    at += out.size(); put("4 0 obj\n<< /Type /XObject /Subtype /Image /Width $w /Height $h /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${jpeg.size} >>\nstream\n"); out.write(jpeg); put("\nendstream\nendobj\n")
    part("<< /Length ${draw.length} >>\nstream\n$draw\nendstream"); part("<< /Title <$name> /Producer (Life Tracker) >>"); val x = out.size(); put("xref\n0 ${at.size + 1}\n0000000000 65535 f \n"); at.forEach { put("%010d 00000 n \n".format(it)) }; put("trailer\n<< /Size ${at.size + 1} /Root 1 0 R /Info 6 0 R >>\nstartxref\n$x\n%%EOF\n"); return out.toByteArray() }
