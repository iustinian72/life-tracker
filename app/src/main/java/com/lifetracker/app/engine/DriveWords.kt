package com.lifetracker.app.engine

import kotlin.math.*

/*
 * The sentences of the map. English and Romanian are written separately, each the way people say it.
 */

/** How a number is talked about. [more]: "more sleep than usual". [did]: what happened, with an amount and whether it was more. */
private class Talk(val more: Pair<String, String>, val en: (String, Boolean) -> String, val ro: (String, Boolean) -> String)
private fun talk(en: String, ro: String, e: (String, Boolean) -> String, r: (String, Boolean) -> String) = Talk(en to ro, e, r)
private fun more(up: Boolean) = if (up) "more" else "less"
private fun mult(up: Boolean) = if (up) "mai mult" else "mai puțin"

private val TALK: Map<S, Talk> = mapOf(
    S.SLEEP to talk("more sleep than usual", "mai mult somn decât de obicei", { a, u -> "you slept $a ${if (u) "longer" else "less"}" }, { a, u -> "ai dormit cu $a ${mult(u)}" }),
    S.BED to talk("a later bedtime than usual", "o culcare mai târzie decât de obicei", { a, u -> "you went to bed $a ${if (u) "later" else "earlier"}" }, { a, u -> "te-ai culcat cu $a mai ${if (u) "târziu" else "devreme"}" }),
    S.WAKE to talk("a later start than usual", "o trezire mai târzie decât de obicei", { a, u -> "you got up $a ${if (u) "later" else "earlier"}" }, { a, u -> "te-ai trezit cu $a mai ${if (u) "târziu" else "devreme"}" }),
    S.STEPS to talk("more steps than usual", "mai mulți pași decât de obicei", { a, u -> "you walked $a ${if (u) "more" else "fewer"} steps" }, { a, u -> "ai făcut cu $a mai ${if (u) "mulți" else "puțini"} pași" }),
    S.EXER to talk("more exercise than usual", "mai multă mișcare decât de obicei", { a, u -> "you exercised $a ${more(u)}" }, { a, u -> "ai făcut mișcare cu $a ${mult(u)}" }),
    S.RUN to talk("a longer run than usual", "o alergare mai lungă decât de obicei", { a, u -> "your run was $a ${if (u) "longer" else "shorter"}" }, { a, u -> "ai alergat cu $a ${mult(u)}" }),
    S.WEIGHT to talk("a higher weight than usual", "o greutate mai mare decât de obicei", { a, u -> "your weight was $a ${if (u) "higher" else "lower"}" }, { a, u -> "greutatea ta a fost cu $a mai ${if (u) "mare" else "mică"}" }),
    S.KCAL to talk("more calories than usual", "mai multe calorii decât de obicei", { a, u -> "you ate $a ${more(u)}" }, { a, u -> "ai mâncat cu $a ${mult(u)}" }),
    S.CARBS to talk("more carbs than usual", "mai mulți carbohidrați decât de obicei", { a, u -> "you had $a ${more(u)} carbs" }, { a, u -> "ai mâncat cu $a mai ${if (u) "mulți" else "puțini"} carbohidrați" }),
    S.FATS to talk("more fat than usual", "mai multe grăsimi decât de obicei", { a, u -> "you had $a ${more(u)} fat" }, { a, u -> "ai mâncat cu $a mai ${if (u) "multe" else "puține"} grăsimi" }),
    S.PROTEIN to talk("more protein than usual", "mai multe proteine decât de obicei", { a, u -> "you had $a ${more(u)} protein" }, { a, u -> "ai mâncat cu $a mai ${if (u) "multe" else "puține"} proteine" }),
    S.WATER to talk("more water than usual", "mai multă apă decât de obicei", { a, u -> "you drank $a ${more(u)}" }, { a, u -> "ai băut cu $a ${mult(u)}" }),
    S.STUDY to talk("more study than usual", "mai mult studiu decât de obicei", { a, u -> "you studied $a ${more(u)}" }, { a, u -> "ai învățat cu $a ${mult(u)}" }),
    S.FOCUS to talk("better focus than usual", "o concentrare mai bună decât de obicei", { a, u -> "your focus was ${a.trimEnd('%')} ${if (a == "1%") "point" else "points"} ${if (u) "higher" else "lower"}" }, { a, u -> "concentrarea ta a fost cu ${a.trimEnd('%')} ${if (a == "1%") "punct" else "puncte"} mai ${if (u) "bună" else "slabă"}" }),
    S.PROD to talk("a better productivity rating than usual", "o productivitate mai bună decât de obicei", { a, u -> "your productivity was $a ${if (u) "higher" else "lower"}" }, { a, u -> "productivitatea ta a fost cu $a mai ${if (u) "mare" else "mică"}" }),
    S.MOOD to talk("a better mood than usual", "o stare mai bună decât de obicei", { a, u -> "your mood was $a ${if (u) "higher" else "lower"}" }, { a, u -> "starea ta a fost cu $a mai ${if (u) "bună" else "slabă"}" }),
    S.SOCIAL to talk("higher sociability than usual", "o sociabilitate mai mare decât de obicei", { a, u -> "your sociability was $a ${if (u) "higher" else "lower"}" }, { a, u -> "sociabilitatea ta a fost cu $a mai ${if (u) "mare" else "mică"}" }),
    S.PC to talk("more PC time than usual", "mai mult timp pe PC decât de obicei", { a, u -> "you spent $a ${more(u)} on the PC" }, { a, u -> "ai stat pe PC cu $a ${mult(u)}" }),
    S.PHONE to talk("more phone time than usual", "mai mult timp pe telefon decât de obicei", { a, u -> "you spent $a ${more(u)} on the phone" }, { a, u -> "ai stat pe telefon cu $a ${mult(u)}" }),
    S.SCREEN to talk("more screen time than usual", "mai mult timp pe ecran decât de obicei", { a, u -> "you spent $a ${more(u)} on screens" }, { a, u -> "ai stat pe ecrane cu $a ${mult(u)}" }),
    S.COUNTER to talk("a higher counter than usual", "un contor mai mare decât de obicei", { a, u -> "your counter was $a ${if (u) "higher" else "lower"}" }, { a, u -> "contorul tău a fost cu $a mai ${if (u) "mare" else "mic"}" }),
    S.SPENT to talk("more spending than usual", "cheltuieli mai mari decât de obicei", { a, u -> "you spent $a ${more(u)}" }, { a, u -> "ai cheltuit cu $a ${mult(u)}" }),
    S.IMPULSE to talk("more impulse buys than usual", "mai multe cumpărături din impuls decât de obicei", { a, u -> "you spent $a ${more(u)} on impulse" }, { a, u -> "ai cheltuit din impuls cu $a ${mult(u)}" }),
    S.INCOME to talk("more income than usual", "venituri mai mari decât de obicei", { a, u -> "you received $a ${more(u)}" }, { a, u -> "ai primit cu $a ${mult(u)}" }),
    S.SAVED to talk("more money saved than usual", "mai mulți bani puși deoparte decât de obicei", { a, u -> "you put aside $a ${more(u)}" }, { a, u -> "ai pus deoparte cu $a ${mult(u)}" }),
)
private fun Thing.q() = "\u201C$name\u201D"
/** What the days of the one side have more of. */
private fun Thing.moreOf(): Pair<String, String> = if (yes && stat == null) q() to q() else if (stat == S.PARTNER) "partner time" to "timp în cuplu" else if (rare && stat == S.INCOME) "income" to "venituri" else if (rare && stat == S.SAVED) "money put aside" to "bani puși deoparte" else if (sort == Sort.MONEY) (if (rare) "spending on ${q()}" to "cheltuieli la ${q()}" else "more spending on ${q()} than usual" to "cheltuieli mai mari decât de obicei la ${q()}")
    else if (stat != null) TALK[stat]?.more ?: ("more ${q()} than usual" to "mai mult ${q()} decât de obicei") else if (rare) q() to q() else "${q()} above your usual" to "valori mai mari la ${q()} decât de obicei"
/** What happened to the other thing. */
private fun Thing.did(d: Double): Pair<String, String> { val a = amount(d); val u = d >= 0; val n = Fmt.n0(abs(d) * 100)
    val t = TALK[stat]; if (t != null) return t.en(a, u) to t.ro(a, u)
    if (yes) { val (x, y) = if (stat == S.PARTNER) "partner time" to "timpul în cuplu" else q() to q(); return if (n == "1") "$x happened on 1 more day in 100".let { if (u) it else "$x happened on 1 day less in 100" } to "$y a apărut cu o zi ${mult(u)} la fiecare 100" else "$x happened on $n ${if (u) "more" else "fewer"} days in 100" to "$y a apărut cu $n zile ${mult(u)} la fiecare 100" }
    if (sort == Sort.MONEY) return "you spent $a ${more(u)} on ${q()}" to "ai cheltuit cu $a ${mult(u)} la ${q()}"
    return "${q()} was $a ${if (u) "higher" else "lower"}" to "la ${q()} ai avut cu $a ${mult(u)}" }

/** The sentence of a line between days, of a rule or of an experiment. */
internal fun lineText(l: Tie): String { val (me, mr) = l.from.moreOf()
    if (l.basis == Basis.RULE) return l.rule!!.text
    val (e, r) = l.to.did(l.diff)
    if (l.basis == Basis.TESTED) return if (l.lag == 1) two("The day after \u201C${l.from.name}\u201D, $e.", "A doua zi după \u201C${l.from.name}\u201D, $r.").let { t -> if (l.to.night) two("The night after \u201C${l.from.name}\u201D, $e.", "În noaptea de după \u201C${l.from.name}\u201D, $r.") else t } else two("On days with \u201C${l.from.name}\u201D, $e.", "În zilele cu \u201C${l.from.name}\u201D, $r.")
    return if (l.sum) two("On nights with $me, $e.", "În nopțile cu $mr, $r.") else if (l.lag == 0) (if (l.from.night && !l.to.night) two("After $me, $e.", "După $mr, $r.") else two("On days with $me, $e.", "În zilele cu $mr, $r."))
        else if (l.to.night) two("The night after $me, $e.", "În noaptea de după $mr, $r.") else two("The day after $me, $e.", "A doua zi după $mr, $r.") }

/** The sentence of a flight or an event. */
internal fun sinceText(l: Tie, c: Conquest?, today: Int): String { val (e, r) = l.to.did(l.diff); val n = "\u201C${l.from.name}\u201D"
    return if (c == null) two("On days of $n, $e than in the weeks around it.", "În zilele cu $n, $r decât în săptămânile din jur.") else if (c.over == null || c.over >= today) two("Since $n began, $e than in the 30 days before.", "De când a început $n, $r decât în cele 30 de zile dinainte.") else two("During $n, $e than in the 30 days before.", "În timpul misiunii $n, $r decât în cele 30 de zile dinainte.") }
