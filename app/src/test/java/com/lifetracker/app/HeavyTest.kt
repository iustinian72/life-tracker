package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Test

/** How long the things take that pages ask for while they are drawn. Only the sample has a limit, because it once froze slow phones. A phone is about ten times slower than the computer this runs on. */
class HeavyTest {
    @Test fun whatPagesAskFor() { val t = day(2027, 5, 5); val a = Demo.make(t, 200); fun ms(n: String, f: (Snap) -> Any?) { var best = Double.MAX_VALUE; var first = 0.0; repeat(4) { k -> val s = Snap(a, t); s.w.open; s.ins.topLaws; val at = System.nanoTime(); f(s); val x = (System.nanoTime() - at) / 1e6; if (k == 0) first = x; best = minOf(best, x) }; println("HEAVY %-22s best %7.1f ms, first %7.1f".format(n, best, first)) }
        for (n in listOf(200, 400)) { val at = System.nanoTime(); Demo.make(t, n); val took = (System.nanoTime() - at) / 1_000_000; println("HEAVY sample of $n days $took ms"); org.junit.Assert.assertTrue("the sample takes $took ms, a phone would stand still", took < 2500) }; ms("snap itself") { Snap(a, t).also { s -> s.w.open; s.ins.topLaws } }; ms("levels") { it.levels.points }; ms("levels, all of it") { it.levels.let { l -> l.steady; l.balance; l.formNow; l.daysTo() } }; ms("wins") { wins(it) }; ms("deeds, nearly") { nearly(Deeds(it), 3) }; ms("campaigns") { s -> a.conquests().map { Campaign(s, it).ground } }; ms("debrief") { s -> a.conquests().map { Campaign(s, it).debrief() } }; ms("look") { lookOf(it) }
        ms("titles") { titles(it) }; ms("feats, how far") { s -> val d = Deeds(s); FEATS.sumOf { it.have(d) } }; ms("one name") { character(it) }; ms("twelve names") { characters(it) }; ms("next step") { nextStep(it) }; ms("letter") { weekLetter(it, t - 6) }; ms("chases") { chases(it.e) }; ms("stops") { stops(a, t) }; ms("boosts") { boosts(a, t) }; ms("month recap") { Recap.month(it, day(2027, 4, 1)) }; ms("side") { sideOf(it, "0".repeat(16), "") }; ms("say") { it.say.headline }; ms("plan") { it.plan.flow }; ms("lab reports") { s -> a.trials.map { s.e.labReport(it) } } }
}
