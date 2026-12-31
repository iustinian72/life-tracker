package com.lifetracker.app.engine

/**
 * A copy that was opened again right after it was written, the way a restore opens it.
 * A backup nobody has ever opened is only a hope. [at] in milliseconds, [days] and [txs]: what would come back.
 */
class GoodCopy(val at: Long, val days: Int, val txs: Int) {
    /** To keep in the app's own settings. */ fun text() = "$at|$days|$txs"

    companion object {
        fun of(s: String?): GoodCopy? = s?.split("|")?.mapNotNull(String::toLongOrNull)?.takeIf { it.size == 3 }?.let { GoodCopy(it[0], it[1].toInt(), it[2].toInt()) }
        private fun full(a: AppData) = a.days.count { !it.value.isEmpty }

        /** [back] is what was read from the place the copy lies in, already without its password. Throws when anything of [a] is missing in it. */
        fun read(back: String, a: AppData, now: Long): GoodCopy { val got = openBackup(back)
            if (got.bad.isNotEmpty() || full(got.data) != full(a) || got.data.txs.size != a.txs.size || got.data.goals != a.goals || got.data.trackers.size != a.trackers.size || got.data.subs.size != a.subs.size) throw BackupProblem("The copy is not complete")
            return GoodCopy(now, full(a), a.txs.size) }
    }
}

/** When the last copy was opened again to check it, and what it would bring back. */
fun proofLine(p: GoodCopy, today: Int): String { val t = java.time.Instant.ofEpochMilli(p.at).atZone(java.time.ZoneId.systemDefault()); val d = t.toLocalDate().ep(); val at = "%d:%02d".format(java.util.Locale.ROOT, t.hour, t.minute); val whole = "It would bring back ${p.days} ${if (p.days == 1) "day" else "days"} and ${p.txs} money ${if (p.txs == 1) "entry" else "entries"}."
    return (if (d >= today) "Last copy today at $at, opened again and checked." else if (d == today - 1) "Last copy yesterday at $at, opened again and checked." else "Last copy on ${Fmt.date(d)}, opened again and checked.") + " " + whole }
