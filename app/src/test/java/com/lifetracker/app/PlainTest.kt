package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test
import java.util.Locale

/** The app writes the same numbers in every country. */
class PlainTest {
    @Test fun numbersLookTheSameEverywhere() {
        val usual = Locale.getDefault()
        try {
            val t = day(2028, 1, 10); val want = run { Locale.setDefault(Locale.US); listOf("%.1f".format(6.5), Fmt.clock(23.5), Fmt.n0(12345.0), Fmt.n1(6.25), Fmt.pct(.5), Fmt.dur(7.5), Fmt.date(t), Fmt.trim(1.25)) }
            for (l in listOf("ar-SA-u-nu-arab", "fa-IR-u-nu-arabext", "hi-IN-u-nu-deva", "tr-TR", "de-DE", "ro-RO", "th-TH-u-ca-buddhist-nu-thai")) {
                Locale.setDefault(Locale.forLanguageTag(l))
                assertEquals(l, want, listOf("%.1f".format(6.5), Fmt.clock(23.5), Fmt.n0(12345.0), Fmt.n1(6.25), Fmt.pct(.5), Fmt.dur(7.5), Fmt.date(t), Fmt.trim(1.25)))
                val a = Demo.make(t, 40); val b = AppData.restore(AppData.backup(a)); assertEquals(l, a.days, b.days); assertEquals(l, a.txs, b.txs)
            }
        } finally { Locale.setDefault(usual) }
    }
    @Test fun aNamedLanguageStillWorks() { assertEquals("1.50", "%.2f".format(Locale.US, 1.5)); assertEquals("1,50", "%.2f".format(Locale.GERMANY, 1.5)); assertEquals("a", "%s".format("a")) }
    @Test fun otherDigitsAreRead() { assertEquals("23:30", plainDigits("٢٣:٣٠")); assertEquals("7.5", plainDigits("٧٫٥")); assertEquals("12 lei", plainDigits("१२ lei")); assertEquals("ăî 7", plainDigits("ăî 7")) }
}
