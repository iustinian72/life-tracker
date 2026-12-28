package com.lifetracker.app.engine

import java.time.*

/** Orthodox Easter, the one celebrated in Romania. Valid from 1900 to 2099. */
fun easter(y: Int): Int { val d = (19 * (y % 19) + 15) % 30; val e = (2 * (y % 4) + 4 * (y % 7) - d + 34) % 7; val m = (d + e + 114) / 31; return LocalDate.of(y, m, (d + e + 114) % 31 + 1).plusDays(13).ep() }
/** Which special theme fits a day. */
fun seasonOf(d: Int): String { val t = d.date(); val e = easter(t.year); val md = t.monthValue * 100 + t.dayOfMonth; return when { md >= 1230 || md <= 103 -> "New Year"; md in 210..215 -> "Valentine"; md in 301..308 -> "Martisor"; md in 618..630 -> "Midsummer"; md in 1024..1031 -> "Halloween"; md in 1110..1130 -> "November"; t.monthValue == 12 || t.monthValue == 1 && t.dayOfMonth <= 7 -> "Christmas"; d in e - 9..e + 2 -> "Easter"; t.monthValue <= 2 -> "Winter"; t.monthValue <= 5 -> "Spring"; t.monthValue <= 8 -> "Summer"; else -> "Fall" } }

/** An unbroken run of days: the index of its first day and how long it lasted. */
class Run(val from: Int, val days: Int, /** Its last day. Later than from + days when a break sits in between. */ val to: Int = from + days - 1)
/** All runs of a streak, longest first. */
fun runs(a: IntArray): List<Run> = a.indices.filter { a[it] > 0 && (it == a.lastIndex || a[it + 1] == 0) }.map { var f = it; while (f > 0 && a[f - 1] > 0) f--; Run(f, a[it], it) }.sortedByDescending { it.days }
val STEPS_UP = listOf(3, 7, 14, 30, 50, 66, 100, 150, 200, 250, 300, 365, 500, 730, 1000)
fun nextStep(n: Int) = STEPS_UP.firstOrNull { it > n } ?: ((n / 500 + 1) * 500)
fun lastStep(n: Int) = STEPS_UP.lastOrNull { it <= n } ?: 0
