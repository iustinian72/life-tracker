package com.lifetracker.app

import com.lifetracker.app.engine.*
import com.lifetracker.app.sync.Vault
import org.junit.Assert.*
import org.junit.Test

/** A copy counts only when it can be opened again and nothing is missing. */
class GoodCopyTest {
    private val t = day(2028, 3, 1)
    private val a = Demo.make(t)
    private fun fails(f: () -> Unit) { try { f() } catch (_: Exception) { return }; fail("was accepted") }

    @Test fun aGoodCopyPasses() { val s = AppData.backup(a); val p = GoodCopy.read(s, a, 5L); assertEquals(a.txs.size, p.txs); assertTrue(p.days > 100); assertEquals(p.text(), GoodCopy.of(p.text())!!.text()); assertNull(GoodCopy.of("")); assertNull(GoodCopy.of(null)); assertNull(GoodCopy.of("1|2")) }
    @Test fun halfAFileDoesNot() { val s = AppData.backup(a); fails { GoodCopy.read(s.take(s.length / 2), a, 0L) }; fails { GoodCopy.read("", a, 0L) }; fails { GoodCopy.read(AppData.backup(a.copy(txs = a.txs.drop(1))), a, 0L) }; fails { GoodCopy.read(AppData.backup(a.copy(days = a.days - a.days.keys.first { !a.days.getValue(it).isEmpty })), a, 0L) } }
    @Test fun lockedOnesToo() { val v = Vault.of("correct horse", rounds = 1000); val s = v.lock(AppData.backup(a)); assertEquals(a.txs.size, GoodCopy.read(v.reopen(s), a, 0L).txs); fails { v.reopen(s.dropLast(40)) }; fails { v.reopen(s.replaceFirst("\"data\":\"", "\"data\":\"AAAA")) }; fails { Vault.of("wrong horse", rounds = 1000).reopen(s) }; assertEquals(AppData.backup(a), Vault.unlock(s, "correct horse")) }
    @Test fun saysWhen() { val now = System.currentTimeMillis(); val today = java.time.LocalDate.now().ep(); assertTrue(proofLine(GoodCopy(now, 1, 1), today).let { it.startsWith("Last copy today") && it.endsWith("1 day and 1 money entry.") }); assertTrue(proofLine(GoodCopy(now, 9, 0), today + 1).startsWith("Last copy yesterday")); assertTrue(proofLine(GoodCopy(now, 9, 0), today + 5).let { it.startsWith("Last copy on") && "9 days and 0 money entries" in it }) }
}
