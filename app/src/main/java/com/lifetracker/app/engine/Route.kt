package com.lifetracker.app.engine

/** One thing on the way. [day]: when the ship first came by, or null while it is still ahead. */
class Sight(val km: Double, val text: String, val day: Int?)
/** Everything between home and where this flight goes, the nearest first. */
fun route(g: Campaign): List<Sight> { val all = g.c.goal.km; val h = g.history; return marksOf(g.c.goal).filter { it.km <= all + 1e-6 }.map { w -> val i = h.indexOfFirst { it * all >= w.km - 1e-6 }; Sight(w.km, w.text, if (i < 0) null else g.c.start + i) } }
/** What you have seen on all your flights together: how many, and of how many, for each place one can fly to. */
fun sights(sn: Snap): Map<Goal, Pair<Int, Int>> { val seen = HashMap<Goal, HashSet<Double>>(); sn.conquests.forEach { c -> route(sn.flight(c)).filter { it.day != null }.forEach { seen.getOrPut(c.goal) { HashSet() } += it.km } }; return Goal.entries.associateWith { g -> (seen[g]?.size ?: 0) to marksOf(g).count { it.km <= g.km + 1e-6 } } }
