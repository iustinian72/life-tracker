package com.lifetracker.app.engine

/*
 * The money people count in. The code says "lei" everywhere, and so do the dictionaries. The very last step before a text is shown puts the chosen
 * currency there. That way no sum can be forgotten. Nothing is ever converted: a sum stays the number that was typed.
 */

/** [per]: about how many make one leu, as a round number. It only sets how far sliders go and how much an achievement asks for. [words]: how banks and people write it, besides the code. */
class Coin(val code: String, val label: String, val sign: String, val per: Double, /** One of it, in the middle of an English sentence. */ val one: String, private val words: String = "", private val before: Boolean = false, /** Countries whose phones suggest it. */ val lands: String = "") {
    /** Letters need an end, a sign like € doesn't. */ private val names = (listOf(code.lowercase()) + words.split("|")).filter { it.isNotEmpty() }
    private val letters = names.filter { it.all(Char::isLetter) }.joinToString("|"); private val signs = names.filter { n -> !n.all(Char::isLetter) }.joinToString("|") { Regex.escape(it) }
    /** After a number: "12 euro", "12€". */ val after = if (signs.isEmpty()) "(?:(?:$letters)(?!\\p{L}))" else "(?:(?:$letters)(?!\\p{L})|$signs)"
    /** Before one: "EUR 12", "€12". */ val front = if (signs.isEmpty()) "(?:(?<!\\p{L})(?:$letters))" else "(?:(?<!\\p{L})(?:$letters)|$signs)"
    /** Alone, as in the currency column of a statement. */ val alone = Regex("^\\s*$after\\s*$", RegexOption.IGNORE_CASE)
    val spoken: Set<String> = names.filter { it.all(Char::isLetter) }.toSet()
    fun put(n: String, romanian: Boolean): String { val s = n.takeWhile { it in "+-–−" }; val v = n.drop(s.length); return if (before && !romanian) "$s$sign$v" else "$s$v\u00A0$sign" } }

object Coins {
    val LEU = Coin("RON", "Romanian leu", "lei", 1.0, "leu", "lei|leu", lands = "RO")
    val ALL = listOf(LEU,
        Coin("EUR", "Euro", "€", .2, "euro", "€|euro|euros", true, "AT BE BG CY DE EE ES FI FR GR HR IE IT LT LU LV MT NL PT SI SK ME XK MC AD SM VA"), Coin("USD", "US dollar", "$", .2, "dollar", "$|dollar|dollars|dolari|dolar", true, "US EC SV PR"), Coin("GBP", "British pound", "£", .2, "pound", "£|pound|pounds|lire|lira", true, "GB IM JE GG"),
        Coin("CHF", "Swiss franc", "CHF", .2, "franc", "fr|franc|francs|franci", lands = "CH LI"), Coin("MDL", "Moldovan leu", "MDL", 5.0, "leu", "lei|leu", lands = "MD"), Coin("PLN", "Polish złoty", "zł", 1.0, "złoty", "zł|zl|zloty|złoty|złotych", lands = "PL"), Coin("HUF", "Hungarian forint", "Ft", 100.0, "forint", "ft|forint|forints|forinti", lands = "HU"),
        Coin("CZK", "Czech koruna", "Kč", 5.0, "koruna", "kč|kc|koruna|korun|coroane", lands = "CZ"), Coin("SEK", "Swedish krona", "kr", 2.0, "krona", "kr|krona|kronor|coroane", lands = "SE"), Coin("NOK", "Norwegian krone", "kr", 2.0, "krone", "kr|krone|kroner|coroane", lands = "NO"), Coin("DKK", "Danish krone", "kr", 2.0, "krone", "kr|krone|kroner|coroane", lands = "DK GL FO"), Coin("ISK", "Icelandic króna", "kr", 50.0, "króna", "kr|króna|krona", lands = "IS"),
        Coin("RSD", "Serbian dinar", "RSD", 20.0, "dinar", "din|dinar|dinari|dinara", lands = "RS"), Coin("BAM", "Bosnian mark", "KM", .5, "mark", "marka|maraka", lands = "BA"), Coin("MKD", "Macedonian denar", "ден", 10.0, "denar", "ден|denar|denari", lands = "MK"), Coin("ALL", "Albanian lek", "L", 20.0, "lek", "lek|lekë", lands = "AL"), Coin("UAH", "Ukrainian hryvnia", "₴", 10.0, "hryvnia", "₴|грн|hryvnia|grivne", lands = "UA"),
        Coin("TRY", "Turkish lira", "₺", 10.0, "lira", "₺|tl|lira|lire", true, "TR"), Coin("GEL", "Georgian lari", "₾", .5, "lari", "₾|lari", lands = "GE"), Coin("CAD", "Canadian dollar", "$", .2, "dollar", "$|dollar|dollars|dolari", true, "CA"), Coin("AUD", "Australian dollar", "$", .5, "dollar", "$|dollar|dollars|dolari", true, "AU"), Coin("NZD", "New Zealand dollar", "$", .5, "dollar", "$|dollar|dollars|dolari", true, "NZ"),
        Coin("JPY", "Japanese yen", "¥", 50.0, "yen", "¥|円|yen|yeni", true, "JP"), Coin("CNY", "Chinese yuan", "¥", 2.0, "yuan", "¥|元|yuan|rmb", true, "CN"), Coin("KRW", "South Korean won", "₩", 500.0, "won", "₩|원|won", true, "KR"), Coin("INR", "Indian rupee", "₹", 20.0, "rupee", "₹|rs|rupee|rupees|rupii", true, "IN"), Coin("SGD", "Singapore dollar", "$", .5, "dollar", "$|dollar|dollars|dolari", true, "SG"), Coin("HKD", "Hong Kong dollar", "$", 2.0, "dollar", "$|dollar|dollars|dolari", true, "HK"),
        Coin("AED", "UAE dirham", "AED", 1.0, "dirham", "dh|dirham|dirhams|dirhami", lands = "AE"), Coin("ILS", "Israeli shekel", "₪", 1.0, "shekel", "₪|nis|shekel|shekels|șekeli", true, "IL"), Coin("ZAR", "South African rand", "R", 5.0, "rand", "rand|ranzi", true, "ZA"), Coin("BRL", "Brazilian real", "R$", 1.0, "real", "r$|real|reais|reali", true, "BR"), Coin("MXN", "Mexican peso", "$", 5.0, "peso", "$|peso|pesos", true, "MX"),
        Coin("PHP", "Philippine peso", "₱", 10.0, "peso", "₱|peso|pesos", true, "PH"), Coin("THB", "Thai baht", "฿", 10.0, "baht", "฿|baht|bahți", true, "TH"))
    fun of(code: String?): Coin = ALL.firstOrNull { it.code == code } ?: LEU
    /** What a phone from [land] most likely counts in, or null when we don't have it. */ fun from(land: String): Coin? = land.uppercase().takeIf { it.length == 2 }?.let { l -> ALL.firstOrNull { l in it.lands.split(" ") } }
    @Volatile var now: Coin = LEU; private set
    /** True when it changed, so the pages know that they have to be drawn again. */ fun use(code: String?): Boolean { val c = of(code); if (c === now) return false; now = c; return true }

    /** A sum somebody thought of in lei, as a round one in the chosen currency: how far a slider goes, what an achievement asks for. */
    fun about(lei: Double): Double = lei * now.per
    fun about(vararg lei: Double): List<Double> = lei.map { about(it) }

    private val NAMES by lazy { ALL.map { it.label }.toSet() }
    /** Texts with a sum that is a rule of the app and not somebody's own money. */
    private val RULES = setOf("Check in and find 200 lei nobody can explain", "Change your mind about wishes worth 1,000 lei", "Spend 500 lei in one day", "Income of 2,000 lei in a day", "Spend 4,000 lei in one day", "Put 10 lei aside")
    private val RULE = Regex("""^Purchases (?:of 200 lei or more|under 50 lei)\b""")
    private val NUM = """[+\-–−]?\d[\d.,]*(?:\s?[kM](?!\p{L}))?"""; private val PAIR = Regex("""($NUM)( (?:of|din|to|până la|against|față de) )($NUM)(?: de)?[ \u00A0]lei(?!\p{L})"""); private val SUM = Regex("""($NUM)(?: de)?[ \u00A0]lei(?!\p{L})""")
    private val ALONE = Regex("""(?<!\p{L})[Ll]ei(?!\p{L})"""); private val ONE = Regex("""(?<!\p{L})(?:one|un) leu(?!\p{L})"""); private val LAST = Regex("""(?<!\p{L})[Ll]eu(?!\p{L})""")
    private val HUNDRED = Regex("""(?<![\d.,])100(?= (?:de )?lei)"""); private val FIRST = Regex("""\d[\d.,]*(?= (?:de )?lei)""")

    private const val N = """(\d{1,3}(?:[ .,\u00A0]\d{3})+(?:[.,]\d{1,2})?(?!\d)|\d+(?:[.,]\d{1,2})?)"""
    private var read: Triple<Coin, Regex, Regex>? = null
    private fun forms(): Triple<Coin, Regex, Regex> { val c = now; return read?.takeIf { it.first === c } ?: Triple(c, Regex("$N\\s?${c.after}", RegexOption.IGNORE_CASE), Regex("${c.front}\\s?$N", RegexOption.IGNORE_CASE)).also { read = it } }
    private val LEI = Regex("""(?<!\p{L})(?:lei|ron)(?!\p{L})""", RegexOption.IGNORE_CASE)
    /** The other way round, for texts that come in: "€12.50" and "12,50 EUR" become "12.50 lei", which is what everything that reads sums understands. [strict]: a sum in real lei is another currency then, and doesn't count. */
    fun plain(s: String, strict: Boolean = false): String { val c = now; if (c === LEU) return s; val (_, a, f) = forms(); val t = if (strict && "lei" !in c.spoken) LEI.replace(s, "·") else s; val x = a.replace(t) { it.groupValues[1] + " lei" }; return if (x != t) x else f.replace(t) { it.groupValues[1] + " lei" } }
    /** Whether the currency column of a statement means ours. */ fun ours(s: String) = s.trim().lowercase().let { Regex(now.after).containsMatchIn(it) || now.spoken.any { w -> it.startsWith(w) && w.length > 2 } }
    /** Whether the head of a column names another currency, as in "Amount (EUR)". */ fun others(s: String) = Regex("""(?<!\p{L})(eur|euro|usd|gbp|chf|huf|ron|lei|pln|czk|sek|nok|dkk|mdl|uah|rsd|jpy)(?!\p{L})""").findAll(s.lowercase()).let { l -> l.any() && l.none { it.value in now.spoken } }

    /** The last step before a text is shown. [asked] is the text as the code wrote it, [s] what the dictionary made of it. */
    fun show(s: String, asked: String = s, romanian: Boolean = Lang.on): String { val c = now; if (c === LEU || !s.contains("lei", true) && "eu" !in s || asked in NAMES) return s // the leu keeps its own name in the list
        var t = s; if (c.per != 1.0 && (asked in RULES || RULE.containsMatchIn(asked))) t = FIRST.replaceFirst(t, FIRST.find(asked)?.value?.replace(",", "")?.toDoubleOrNull()?.let { Fmt.trim(about(it)) }?.let { if (romanian) it.map { x -> if (x == ',') '.' else if (x == '.') ',' else x }.joinToString("") else it } ?: return s)
        if (c.per != 1.0 && "er 100 lei" in asked) t = HUNDRED.replace(t, Fmt.n0(about(100.0)))
        t = ONE.replace(t) { c.put("1", romanian) }; /* "569 of 2,030 lei": both are money */ t = PAIR.replace(t) { val g = it.groupValues; c.put(g[1], romanian) + g[2] + c.put(g[3], romanian) }; t = SUM.replace(t) { c.put(it.groupValues[1], romanian) }; t = ALONE.replace(t) { c.sign }
        // Romanian has a word for it that fits every currency: "până la ultimul ban"
        return LAST.replace(t) { m -> val w = if (romanian) "ban" else c.one; if (m.value[0] == 'L') w.replaceFirstChar(Char::uppercase) else w } }
}
