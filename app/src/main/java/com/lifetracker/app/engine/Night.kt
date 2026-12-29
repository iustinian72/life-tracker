package com.lifetracker.app.engine

import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId

/*
 * How long a night really was. The clock on the wall is wrong about it twice a year: in Romania, going to bed at 23:00 and
 * getting up at 7:00 is 7 hours on the last Sunday of March and 9 on the last Sunday of October.
 */
object Night {
    /** The place whose clocks count. Tests set their own. */
    @Volatile var zone: ZoneId? = null
    private fun here(): ZoneId = zone ?: ZoneId.systemDefault()

    /** Hours between bed and wake for the night that ended on [day], in minutes after midnight. */
    fun slept(day: Int, bed: Int, wake: Int): Double = Math.floorMod(wake - bed, 1440) / 60.0 + shift(day, bed, wake)

    /** What the clocks added or took: -1 in March, 1 in October, 0 on every other night. */
    fun shift(day: Int, bed: Int, wake: Int): Double {
        val z = here(); val r = z.rules; if (r.isFixedOffset) return 0.0
        val d = day.date(); val before = d.minusDays(1).atTime(12, 0); val after = d.atTime(12, 0)
        if (r.getOffset(before) == r.getOffset(after)) return 0.0
        val from = (if (bed > wake) d.minusDays(1) else d).atTime(LocalTime.of(bed / 60 % 24, bed % 60)); val to = d.atTime(LocalTime.of(wake / 60 % 24, wake % 60))
        val real = Duration.between(from.atZone(z), to.atZone(z)).toMinutes() / 60.0
        return real - Duration.between(from, to).toMinutes() / 60.0
    }
}
