package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Test
import java.io.File

/** Writes sample data and the engine's results so tools/compare can check them against the workbook in Excel. */
class ExportTest {
    @Test fun export() {
        val dir = System.getProperty("ltExport") ?: return
        val start = day(2027, 1, 1); val today = start + 165; val a = Demo.make(today, start = start).let { it.copy(nums = it.nums + ("counter" to 1.0)) } /* the workbook always counts it */; val s = Snap(a, today)
        File(dir, "data.json").writeText(AppData.backup(a))
        val o = StringBuilder()
        fun w(k: String, v: Any?) { o.append(k).append('\t').append(if (v is Double && v.isNaN()) "" else v ?: "").append('\n') }
        for (i in 0 until s.e.n) { S.entries.forEach { w("day.$i.${it.name}", s.e[it][i]) }; M.entries.forEach { w("met.$i.${it.name}", s.e[it][i]) }; Streak.entries.forEach { w("st.$i.${it.name}", s.e[it][i]) }
            w("use.$i", if (s.e.use[i]) 1 else 0); w("ls7.$i", s.e.ls7[i]); w("base30.$i", s.e.base30[i]); w("rec.$i", s.e.recDays[i]); w("typo.$i", s.e.typo[i]) }
        s.ins.trends.forEach { t -> val k = "tr.${t.s.name}"; w("$k.7", t.d7); w("$k.30", t.d30); w("$k.all", t.all); w("$k.best", t.best); w("$k.mom", t.momentum); w("$k.cons", t.consistency); w("$k.n", t.days); w("$k.chg", t.change) }
        Insights.GRID.forEachIndexed { i, a1 -> Insights.GRID.forEachIndexed { j, b -> w("grid.${a1.name}.${b.name}", s.ins.grid[i][j]) } }
        s.fc.all.values.forEach { f -> val k = "fc.${f.s.name}"; w("$k.value", f.value); w("$k.lo", f.lo); w("$k.hi", f.hi); w("$k.model", f.model); w("$k.conf", f.conf); w("$k.red", f.pRed); w("$k.analog", f.analog); w("$k.rmse", f.rmse)
            w("$k.mso", f.monthSoFar); w("$k.mend", f.monthEnd); w("$k.yend", f.yearEnd); w("$k.level", f.level); w("$k.reach", f.reach); f.steps.forEachIndexed { i, v -> w("$k.step$i", v) } }
        s.w.alerts.forEach { w("al.${it.no}", if (it.on) "ON" else "") ; w("ad.${it.no}", it.detail) }
        val m = s.money; w("m.income", m.now.income); w("m.spent", m.now.spent); w("m.saved", m.now.saved); w("m.rate", m.now.savingsRate); w("m.imp", m.now.impulseShare); w("m.work", m.now.workDays); w("m.safe", m.safeToSpend); w("m.usual", m.usualDaily); w("m.end", m.monthEnd); w("m.lo", m.monthLo); w("m.hi", m.monthHi)
        w("m.cash", m.cash); w("m.card", m.card); w("m.pots", m.inPots); w("m.net", m.net)
        m.radar.forEachIndexed { i, r -> w("radar.$i.on", r.on); w("radar.$i.off", r.off) }
        m.laws.forEachIndexed { i, l -> w("mlaw.$i", l.text) }; m.purchaseLaws.forEachIndexed { i, l -> w("plaw.$i", l.text) }
        s.ins.sameDay.take(20).forEachIndexed { i, l -> w("law.$i", l.text); w("lawr.$i", l.strength) }; s.ins.nextDay.take(10).forEachIndexed { i, l -> w("nlaw.$i", l.text); w("nlawr.$i", l.strength) }
        s.ins.habitLaws.forEachIndexed { i, l -> w("hlaw.$i", l.text) }; s.ins.winning.forEachIndexed { i, l -> w("win.$i", l.text) }; s.ins.danger.forEachIndexed { i, l -> w("dan.$i", l.text) }
        s.ins.anchors.forEachIndexed { i, l -> w("anc.$i", l.text) }; s.ins.habitPairs.forEachIndexed { i, l -> w("pair.$i", l.text) }; s.ins.sweetSpots.forEachIndexed { i, l -> w("spot.$i", l.text) }
        s.ins.recipe?.forEach { w("rec.${it.s.name}.b", it.best); w("rec.${it.s.name}.u", it.usual); w("rec.${it.s.name}.w", it.worst) }
        s.w.events.sortedBy { it.ev.id }.forEach { v -> val k = "ev.${v.ev.id}"; w("$k.st", v.status); w("$k.b", v.before); w("$k.d", v.during); w("$k.a", v.after); w("$k.bounce", v.bounce); w("$k.usual", v.usual); w("$k.base", v.base); w("$k.eff", v.effect); w("$k.v", v.verdict) }
        s.w.goalsMet.forEach { w("gm.${it.first}", it.third) }
        File(dir, "app.tsv").writeText(o.toString())
    }
}
