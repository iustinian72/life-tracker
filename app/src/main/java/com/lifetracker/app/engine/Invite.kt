package com.lifetracker.app.engine

import java.util.Base64

/** A mission somebody else can fly too: which one, how far, how hard and how long. Nothing about the person who sent it is in there. */
data class Invite(val plot: String, val goal: Goal, val grade: Grade, val days: Int) { val plan get() = driveOf(plot)
    /** Short enough to read out loud: LTM1 and a few letters. */ val code: String get() = SIGN + Base64.getUrlEncoder().withoutPadding().encodeToString("$plot.${goal.ordinal}.${grade.n}.$days".encodeToByteArray())
    val link: String get() = "https://lifetracker.dev/fly/#$code"
    companion object { private const val SIGN = "LTM1"
        fun of(c: Conquest) = Invite(c.plot, c.goal, c.grade, c.days)
        /** Finds a mission in whatever was pasted: the code, the link, or the whole message. Null when there is none. */
        fun read(text: String): Invite? { val i = text.indexOf(SIGN); if (i < 0) return null; val s = text.drop(i + SIGN.length).takeWhile { it.isLetterOrDigit() || it == '-' || it == '_' }.take(80)
            return runCatching { val p = Base64.getUrlDecoder().decode(s).decodeToString().split("."); val g = Goal.entries[p[1].toInt()]; val d = DRIVES.first { it.id == p[0] && it.id != "free" }; Invite(d.id, g, Grade.of(p[2].toInt().coerceIn(1, 3)), p[3].toInt().let { n -> g.lens.minBy { kotlin.math.abs(it - n) } }) }.getOrNull() } } }
