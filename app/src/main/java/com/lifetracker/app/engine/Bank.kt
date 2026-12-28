package com.lifetracker.app.engine

import kotlin.math.*

/** One line of a bank statement, ready to be checked. */
data class BankRow(val date: Int, val amount: Double, val text: String, val tx: Tx, /** Already in the log. */ val known: Boolean)
class BankFile(val rows: List<BankRow>, /** Lines in another currency. */ val foreign: Int, /** Lines before tracking began or after today. */ val outside: Int, /** Lines that never went through. */ val pending: Int)

private val MONTHS = listOf("ian|jan", "feb", "mar", "apr", "mai|may", "iun|jun", "iul|jul", "aug", "sep", "oct", "noi|nov", "dec").map { it.split("|") }
/** The ways banks write a day. */
internal fun bankDate(s0: String): Int? { val s = s0.trim().lowercase(); fun mk(y: Int, m: Int, d: Int) = runCatching { day(if (y < 100) 2000 + y else y, m, d) }.getOrNull()
    Regex("""^(\d{4})[-./](\d{1,2})[-./](\d{1,2})""").find(s)?.let { val (y, m, d) = it.destructured; return mk(y.toInt(), m.toInt(), d.toInt()) }; Regex("""^(\d{1,2})[-./](\d{1,2})[-./](\d{4}|\d{2})(?!\d)""").find(s)?.let { val (d, m, y) = it.destructured; return mk(y.toInt(), m.toInt(), d.toInt()) }
    Regex("""^(\d{1,2})[ .-]+(\p{L}{3,})[ .-]+(\d{4})""").find(s)?.let { val (d, m, y) = it.destructured; val k = MONTHS.indexOfFirst { l -> l.any { m.startsWith(it) } }; if (k >= 0) return mk(y.toInt(), k + 1, d.toInt()) }; return null }
/** "1.234,56", "1,234.56" and "-12.5" alike. */
internal fun bankSum(s0: String): Double? { var s = s0.replace(Regex("""[^\d,.\-+−]"""), "").replace('−', '-'); if (s.none { it.isDigit() }) return null; val c = s.lastIndexOf(','); val p = s.lastIndexOf('.')
    s = if (c >= 0 && p >= 0) (if (c > p) s.replace(".", "").replace(',', '.') else s.replace(",", "")) else if (c >= 0) (if (s.count { it == ',' } > 1 || s.length - c == 4 && s.trimStart('-', '+').indexOf(',') in 1..3) s.replace(",", "") else s.replace(',', '.')) else if (s.count { it == '.' } > 1) s.replace(".", "") else s; return s.toDoubleOrNull() }

/** Shops and services people in Romania meet most, by category. */
private val SHOPS = listOf("Food & groceries" to "lidl|kaufland|carrefour|mega ?image|profi|penny|auchan|la doi pasi|supermarket|market|selgros|metro cash|brutari|bakery|freshful|bringo", "Eating out" to "glovo|tazz|bolt ?food|wolt|mcdonald|kfc|burger|pizza|restaurant|starbucks|5 ?to ?go|cafe|coffee|cofetari|patiseri|shaorma|kebab|bistro|\\bbar\\b|\\bpub\\b|subway|luca|mado", "Transport" to "uber|bolt|stb|metrorex|cfr|petrom|omv|\\bmol\\b|rompetrol|lukoil|socar|parking|parcare|flixbus|wizz|ryanair|tarom|blablacar|lime|24pay|ratb",
    "Subscriptions" to "netflix|spotify|hbo|disney|youtube|google one|google storage|icloud|apple\\.com|itunes|openai|chatgpt|anthropic|claude|xbox|playstation|patreon|adobe|microsoft|digi|orange|vodafone|telekom|world ?class|gym", "Fun & going out" to "cinema|ticket|iabilet|eventim|entertix|teatru|theatre|steam|bowling|club|museum|muzeu|festival|untold", "Clothes" to "zara|h&m|\\bhm\\b|pull ?& ?bear|bershka|stradivarius|reserved|new yorker|nike|adidas|c&a|about ?you|fashion ?days|zalando|shein|vinted|deichmann|ccc|humanic|sinsay|pepco",
    "Health & sport" to "farmaci|pharmacy|catena|sensiblu|help ?net|dona\\b|dr\\.? ?max|medlife|regina maria|synevo|clinic|dent|decathlon|hervis|sport", "Tech" to "emag|altex|media ?galaxy|flanco|pcgarage|pc garage|evomag|cel\\.ro|apple store|istyle|quickmobile", "School" to "librari|carturesti|cărtureşti|cărturești|elefant|libris|humanitas|diverta|papetari|universit|facultat|udemy|coursera", "Gifts" to "florari|flower|floraria|gift|cadou").map { it.first to Regex(it.second) }
private val ATM = Regex("""\batm\b|retragere|numerar|cash ?withdraw|cash at|bancomat""")
/** The other side of a payment, on the lines below it. */
private val WHO = Regex("""(?:terminal|comerciant|beneficiar|ordonator|merchant)\s*:\s*([^\n]+)""", RegexOption.IGNORE_CASE)
/** Money that only moves to your own savings. */
private val OWN = Regex("""round ?-?up|(?:to|from) (?:pocket|vault|savings)|pocket withdrawal|spare change""")
/** Where a payment belongs. What you did with the same shop before counts more than any list. */
fun guessCat(text: String, a: AppData, mine: Map<String, String> = learned(a)): String { val t = text.trim().lowercase(); mine[t]?.let { return it }; mine.entries.filter { it.key.length >= 4 && it.key in t }.maxByOrNull { it.key.length }?.let { return it.value }
    return SHOPS.firstOrNull { (c, r) -> c in a.categories && r.containsMatchIn(t) }?.first ?: a.categories.firstOrNull { it == "Other" } ?: a.categories.last() }
fun learned(a: AppData): Map<String, String> = a.txs.filter { it.type == "Expense" && it.note.isNotBlank() && it.category in a.categories }.groupBy { it.note.trim().lowercase() }.mapValues { (_, l) -> l.groupingBy { it.category }.eachCount().maxBy { it.value }.key }

/** Reads the CSV statement of a bank. The columns are found by their names, in English or Romanian. Throws with a plain reason when it can't. */
fun bankFile(text: String, a: AppData, today: Int): BankFile { val all = csv(text).filter { r -> r.any { it.isNotBlank() } }; fun has(s: String, r: String) = Regex(r).containsMatchIn(s.trim().lowercase())
    val date = "date|^data|completed|valut"; val sum = "amount|^sum[aă]|valoare|^total"; val out = "debit|paid out|money out|plat[aă]|ie[sșş]iri"; val inn = "credit|paid in|money in|[iî]ncas|intr[aă]ri"
    val h = all.take(40).indexOfFirst { r -> r.any { has(it, date) } && (r.any { has(it, sum) } || r.any { has(it, out) } && r.any { has(it, inn) }) }; require(h >= 0) { "No dates and amounts found. Export the statement as CSV and try again." }
    val head = all[h]; fun col(vararg r: String) = r.firstNotNullOfOrNull { x -> head.indexOfFirst { has(it, x) }.takeIf { it >= 0 } }
    val cd = col("started", "^data tranzac", "transaction date", "booking", "^date$|^data$", date)!!; val cs = col(sum); val co = col(out); val ci = col(inn); val ct = col("descri", "detal", "merchant|comerciant", "payee|benefic|name|nume", "explic|narrat|reference"); val cc = col("currency|^valut[aă]$|moned"); val cx = col("^state|^status|^stare"); val cf = col("^fee|comision")
    var foreign = 0; var outside = 0; var pending = 0; val mine = learned(a); val free = a.txs.toMutableList(); val seen = HashMap<String, Int>(); val rows = ArrayList<BankRow>(); val need = Plan.NEEDS
    // ING and others put the shop on lines of their own, under the payment they belong to
    val recs = ArrayList<Pair<List<String>, StringBuilder>>(); for (r in all.drop(h + 1)) { val x = ct?.let { r.getOrNull(it) }.orEmpty().trim(); if (r.getOrNull(cd)?.let(::bankDate) != null) recs += r to StringBuilder() else if (x.isNotEmpty() && x != head[ct!!].trim() && recs.isNotEmpty() && recs.last().second.length < 600) recs.last().second.append('\n').append(x) }
    for ((r, more) in recs) { val d = bankDate(r[cd]) ?: continue
        if (cx != null && r.getOrNull(cx).orEmpty().isNotBlank() && !has(r[cx], "complet|final|book|execut|procesat|decontat")) { pending++; continue }
        if (cc != null && r.getOrNull(cc).orEmpty().isNotBlank() && !has(r[cc], "ron|lei")) { foreign++; continue }
        val fee = cf?.let { r.getOrNull(it) }?.let(::bankSum) ?: 0.0
        val v = (if (co != null && ci != null && co != ci) { val o = r.getOrNull(co)?.let(::bankSum); val i = r.getOrNull(ci)?.let(::bankSum); if (o != null && o != 0.0) -abs(o) else i?.let(::abs) } else cs?.let { r.getOrNull(it) }?.let(::bankSum))?.minus(abs(fee)) ?: continue; if (abs(v) < .005) continue
        if (d > today || d < max(a.start, LOCK)) { outside++; continue }
        val main = ct?.let { r.getOrNull(it) }.orEmpty().replace(Regex("\\s+"), " ").trim(); val whole = (main + more).lowercase(); val t = (WHO.find(more)?.groupValues?.get(1)?.replace(Regex("\\s+"), " ")?.trim(' ', ',')?.takeIf { it.isNotEmpty() } ?: main).take(60); val base = "$d|${(v * 100).roundToLong()}|${t.lowercase()}"; val n = seen.merge(base, 1, Int::plus)!!; val id = "bnk-" + (base + n).fold(1125899906842597L) { x, c -> 31 * x + c.code }.toString(36).trimStart('-')
        val cat = guessCat(t, a, mine); val pot = a.pots.firstOrNull()?.name ?: "Savings"; val tx = if (OWN.containsMatchIn(whole)) Tx(id, d, if (v < 0) "Saving" else "Withdraw", abs(v), "Card", pot = pot, note = t) else if (ATM.containsMatchIn(whole) && v < 0) Tx(id, d, "Transfer", -v, "Card", note = t) else if (v < 0) Tx(id, d, "Expense", -v, "Card", cat, kind = if (cat in need) "Need" else "", note = t) else Tx(id, d, "Income", v, "Card", source = a.sources.firstOrNull { it == "Other" } ?: a.sources.last(), note = t)
        // the same money may already be there, typed by hand or by a subscription, a day or two apart
        val same = free.firstOrNull { it.id == id } ?: free.filter { it.type == tx.type && abs(it.amount - tx.amount) < .01 && abs(it.date - d) <= 2 }.minByOrNull { abs(it.date - d) }; if (same != null) free.remove(same); rows += BankRow(d, v, t, tx, same != null) }
    require(rows.isNotEmpty() || outside + foreign + pending > 0) { "The columns are there, but no payments under them." }; return BankFile(rows.sortedByDescending { it.date }, foreign, outside, pending) }
