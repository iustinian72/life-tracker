package com.lifetracker.app.engine

import kotlin.math.*

/*
 * One sentence for a whole day, in English or Romanian: "slept 7, 9k steps, 35 lunch, gym an hour, mood 7".
 *
 * No model and no network: a list of patterns, tried from the most particular to the most general. Whatever is understood is
 * shown before anything is saved, and whatever isn't is said too.
 */

/** One thing that was understood. Either a change to the day or a purchase. */
class Piece(val label: String, val value: String, val cat: Cat?, val day: ((DayLog) -> DayLog)? = null, val tx: Tx? = null)
/** [lost] is what nobody could make sense of, in the words it was written with. */
class Heard(val bits: List<Piece>, val lost: List<String>) { fun into(l: DayLog): DayLog = bits.fold(l) { a, b -> b.day?.invoke(a) ?: a }
        val txs: List<Tx> get() = bits.mapNotNull { it.tx } }

private val FOLD = mapOf('ă' to 'a', 'â' to 'a', 'î' to 'i', 'ș' to 's', 'ş' to 's', 'ț' to 't', 'ţ' to 't', 'é' to 'e')
/** Small letters without accents, letter for letter, so places stay the same. */
fun folded(s: String): String = buildString { s.forEach { c -> val l = c.lowercaseChar(); append(FOLD[l] ?: l) } }

private const val N = """(\d+(?:[.,]\d+)?)"""
private const val T = """(\d{1,2})(?:[:.h](\d{2}))?\s*(am|pm)?(?![\d,.]*\d|\s*(?:h|ore|ora|hours?|min|k|km|lei|kg)\b)"""
/** A length: "7:30", "7h30", "7 hours 30 min", "90 min" or a bare number. Five groups. */
private const val D = """(?:(\d{1,2})[:h](\d{2})|(\d+(?:[.,]\d+)?)\s*(hours?|hrs?|h|ore|ora|minutes?|minute|mins?|m)?\b(?:\s*(\d{1,2})\s*(?:minutes?|minute|mins?|m)\b)?)"""
private fun r(s: String) = Regex("""(?<![\p{L}\d])(?:$s)(?![\p{L}\d])""")
private fun num(s: String) = s.replace(',', '.').toDouble()
/** Minutes. A bare number counts as hours up to [bare], and as minutes above. */
private fun mins(g: List<String>, i: Int, bare: Double): Int? = if (g[i].isNotEmpty()) g[i].toInt() * 60 + g[i + 1].toInt() else if (g[i + 2].isEmpty()) null else { val v = num(g[i + 2]); val u = g[i + 3]; ((if (u.startsWith("h") || u.startsWith("or") || u.isEmpty() && v <= bare) v * 60 else v) + (g[i + 4].toIntOrNull() ?: 0)).roundToInt() }
/** Minutes of the day. In the evening "11" means 23:00. */
private fun clock(g: List<String>, i: Int, night: Boolean): Int? { var h = g[i].toIntOrNull() ?: return null; val m = g[i + 1].toIntOrNull() ?: 0; val ap = g[i + 2]; if (h > 24 || m > 59) return null
    if (ap == "pm" && h < 12) h += 12 else if (ap == "am" && h == 12) h = 0 else if (ap.isEmpty() && night) { if (h in 6..11) h += 12 else if (h == 12) h = 0 }; return h % 24 * 60 + m }

private val NUMBERS = listOf("one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5, "six" to 6, "seven" to 7, "eight" to 8, "nine" to 9, "ten" to 10, "unu" to 1, "una" to 1, "doi" to 2, "doua" to 2, "două" to 2, "trei" to 3, "patru" to 4, "cinci" to 5, "sase" to 6, "șase" to 6, "sapte" to 7, "șapte" to 7, "opt" to 8, "noua" to 9, "nouă" to 9, "zece" to 10)
/** Numbers written as words, and halves. */
private fun digits(s: String): String { fun w(p: String) = Regex("""(?<![\p{L}\d])(?:$p)(?![\p{L}\d])""", RegexOption.IGNORE_CASE)
        var t = s
    t = w("half an hour|o? ?jum[aă]tate de or[aă]").replace(t, "30 min"); t = w("(?:a )?quarter of an hour|un sfert de or[aă]").replace(t, "15 min"); t = w("an hour and a half|o or[aă] [sșş]i jum[aă]tate").replace(t, "90 min"); t = w("an hour|o or[aă]").replace(t, "1 h")
    NUMBERS.forEach { (n, v) -> t = w(n).replace(t, "$v") }; return Regex("""(\d+)(?: and a half| [sșş]i jum[aă]tate)(?!\p{L})""", RegexOption.IGNORE_CASE).replace(t) { "${it.groupValues[1]}.5" } }

private const val NO = """(?:no|not|didn't|didnt|did not|without|skipped|nu|fara|n-am|nu am)"""
/** Words people use for a sport, to the name in the list. */
private val SPORT_WORDS = mapOf("swam" to "Swimming", "swim" to "Swimming", "inot" to "Swimming", "bike" to "Cycling", "biked" to "Cycling", "cycled" to "Cycling", "bicicleta" to "Cycling", "fotbal" to "Football", "baschet" to "Basketball", "volei" to "Volleyball", "handbal" to "Handball", "tenis" to "Tennis", "ping pong" to "Table tennis", "box" to "Boxing", "hike" to "Hiking", "hiked" to "Hiking", "drumetie" to "Hiking", "ski" to "Skiing", "schi" to "Skiing", "dans" to "Dancing", "danced" to "Dancing", "stretch" to "Stretching", "stretched" to "Stretching", "climbed" to "Climbing", "escalada" to "Climbing", "patinaj" to "Ice skating")
private const val GYM = """gym|sala|worked out|work out|workout|working out|antrenament|m-am antrenat|training|trained|exercise|exercised|sport"""
private val SPARE = setOf("lei", "leu", "ron", "for", "on", "pe", "la", "pentru", "de", "am", "dat", "cheltuit", "platit", "luat", "cumparat", "spent", "paid", "bought", "cost", "a", "the", "i", "of", "in", "at", "din", "cu", "with", "my", "some", "un", "o", "today", "azi", "then", "apoi", "had", "got")

/** Everything in [text] about [day]. Only what [a] follows is looked for. */
fun understand(said: String, a: AppData, day: Int): Heard { val text = Coins.plain(said)
    val bits = ArrayList<Piece>(); val lost = ArrayList<String>(); val seen = HashSet<String>(); fun on(c: Cat) = c in a.cats
        val was = a.days[day] ?: DayLog(); var lastTx = -1
    fun put(key: String, b: Piece) { if (seen.add(key)) bits += b }
    val whole = digits(text.replace('’', '\'')); val parts = whole.split(Regex("""[;\n]+|,(?!\d)|(?<!\d),|\.(?!\d)|(?<=\p{L})[.](?=\s|$)|\s+(?:and|si|și|şi|then|apoi|plus|&)\s+(?!\d{1,2}\s*(?:min|m)\b)""", RegexOption.IGNORE_CASE)).map { it.trim() }.filter { it.isNotEmpty() }
    for (orig in parts) { var x = folded(orig); val start = bits.size
        /** Takes the match out, so nothing is counted twice. */ fun cut(m: MatchResult) { x = x.replaceRange(m.range, " ".repeat(m.value.length)) }
        fun hit(p: String, f: (List<String>) -> Boolean) { val re = r(p); var from = 0; while (true) { val m = re.find(x, from) ?: return; if (f(m.groupValues)) cut(m) else from = m.range.last + 1; if (from >= x.length) return } }
        fun rate(key: String, words: String, label: String, cat: Cat, set: (DayLog, Double) -> DayLog) { if (!on(cat)) return; hit("""(?:$words)(?:\s+(?:is|was|of|de|a fost|la))?\s*:?\s*$N(?:\s*(?:/|din|out of)\s*10)?""") { g -> val v = num(g[1]); if (v < 1 || v > 10) false else { put(key, Piece(label, Fmt.trim(v), cat, { set(it, v) })); true } } }
        fun len(key: String, words: String, label: String, cat: Cat, bare: Double, set: (DayLog, Int) -> DayLog) { if (!on(cat)) return; fun ok(v: Int?): Boolean { if (v == null || v < 0 || v > 1439) return false; put(key, Piece(label, Fmt.dur(v / 60.0), cat, { set(it, v) })); return true }
            hit("""(?:$words)(?:\s+(?:for|about|cam|circa|timp de|time))?\s*:?\s*$D""") { g -> ok(mins(g, 1, bare)) }; hit("""$D\s*(?:of |on |de |la |pe )?(?:my |the )?(?:$words)""") { g -> ok(mins(g, 1, bare)) } }

        // ---- the night
        if (on(Cat.HEALTH)) { val sleep = """slept|sleep|asleep|dormit|somn|am dormit"""
            fun night(b: Int, w: Int) { put("sleep", Piece("Sleep", "${Fmt.dur(Math.floorMod(w - b, 1440) / 60.0)}, ${Fmt.clock(b / 60.0)} to ${Fmt.clock(w / 60.0)}", Cat.HEALTH, { it.copy(bed = b, wake = w) })) }
            hit("""(?:$sleep)\s*(?:from|de la|intre|between)?\s*$T\s*(?:to|until|till|pana la|la|-|–)\s*$T""") { g -> val b = clock(g, 1, true); val w = clock(g, 4, false); if (b == null || w == null) false else { night(b, w); true } }
            hit("""(?:went to bed|in bed|to bed|bedtime|bed|fell asleep|m-am culcat|culcat|culcare|adormit)\s*(?:at|la|ora|la ora|around|pe la)?\s*$T""") { g -> clock(g, 1, true)?.let { b -> put("bed", Piece("Bedtime", Fmt.clock(b / 60.0), Cat.HEALTH, { it.copy(bed = b) })); true } ?: false }
            hit("""(?:woke up|woke|wake up|wake|got up|up|m-am trezit|trezit|trezire|sculat)\s*(?:at|la|ora|la ora|around|pe la)?\s*$T""") { g -> clock(g, 1, false)?.let { w -> put("wake", Piece("Wake time", Fmt.clock(w / 60.0), Cat.HEALTH, { it.copy(wake = w) })); true } ?: false }
            fun dur(v: Int?): Boolean { if (v == null || v !in 60..960) return false; val w = was.wake ?: usualNight(a, day).second; night(Math.floorMod(w - v, 1440), w); return true }
            hit("""(?:$sleep)(?:\s+(?:for|about|cam|circa|doar|only))?\s*$D""") { g -> dur(mins(g, 1, 16.0)) }; hit("""$D\s*(?:of |de )?(?:$sleep)""") { g -> dur(mins(g, 1, 16.0)) }
            // ---- movement
            fun steps(n: String, k: String): Boolean { val v = num(n) * (if (k.isNotEmpty()) 1000 else 1); if (v !in 0.0..100000.0) return false; put("steps", Piece("Steps", Fmt.n0(v), Cat.HEALTH, { it.copy(steps = v) })); return true }
            hit("""$N\s*(k|mii(?: de)?)?\s*(?:de )?(?:steps|pasi)""") { g -> steps(g[1], g[2]) }; hit("""(?:steps|pasi|walked)\s*:?\s*$N\s*(k|mii)?""") { g -> steps(g[1], g[2]) }
            fun ran(km: Double?, min: Int?): Boolean { if (km != null && km !in .1..200.0 || km == null && min == null) return false; put("run", Piece("Run", listOfNotNull(km?.let { "${Fmt.trim(it)} km" }, min?.let { Fmt.dur(it / 60.0) }).joinToString(", "), Cat.HEALTH, { it.copy(run = true, runKm = km ?: it.runKm, runMin = min?.toDouble() ?: it.runMin) })); return true }
            val run = """ran|run|running|jogged|alergat|alergare|am alergat"""
            hit("""(?:$run)\s*$N\s*km(?:\s*(?:in|for|timp de)\s*$D)?""") { g -> ran(num(g[1]), mins(g, 2, 3.0)) }; hit("""$N\s*km\s*(?:$run)?(?:\s*(?:in|timp de)\s*$D)?""") { g -> ran(num(g[1]), mins(g, 2, 3.0)) }; hit("""(?:$run)\s*(?:for |timp de )?$D""") { g -> ran(null, mins(g, 1, 3.0)) }
            // ---- workouts: your own names first, then every sport, then "gym"
            fun train(name: String, v: Int?) { put("w:$name", Piece(name.ifEmpty { "Workout" }, v?.let { Fmt.dur(it / 60.0) } ?: "Done", Cat.HEALTH, { l -> l.copy(workout = true, workoutType = if (name.isEmpty() || name in l.workouts) l.workoutType else (l.workouts + name).joinToString(" + "), workoutMin = if (v == null) l.workoutMin else (if ("w:$name" == seen.firstOrNull { it.startsWith("w:") }) 0 else l.workoutMin ?: 0) + v) })) }
            fun sport(word: String, name: String) { if (r(word).find(x) == null) return; if (r("""$NO(?: \p{L}+)?\s+(?:$word)""").find(x)?.also(::cut) != null) return; hit("""(?:$word)(?:\s+(?:for|timp de|about))?\s*$D""") { g -> mins(g, 1, 4.0)?.takeIf { it in 1..1439 }?.let { train(name, it); true } ?: false }; hit("""$D\s*(?:of |de |la )?(?:$word)""") { g -> mins(g, 1, 4.0)?.takeIf { it in 1..1439 }?.let { train(name, it); true } ?: false }; hit(word) { train(name, null); true } }
            (a.workoutTypes + ALL_SPORTS).distinct().sortedByDescending { it.length }.forEach { n -> sport(Regex.escape(folded(n)), n); if (Lang.on) folded(tr(n)).let { t -> if (t != folded(n)) sport(Regex.escape(t), n) } }; SPORT_WORDS.forEach { (w, n) -> sport(w, n) }
            // "gym" alone names no kind, unless there is only one you ever do
            sport(GYM, (day - 60 until day).mapNotNull { a.days[it] }.flatMap { it.workouts }.filter { it.startsWith("Gym") }.toSet().singleOrNull() ?: "")
            hit("""(?:weight|weigh|weighed|greutate|cantaresc)(?:\s+(?:is|was|of|de))?\s*:?\s*$N(?:\s*(?:kg|kilos|kile))?""") { g -> num(g[1]).let { v -> if (v !in 25.0..350.0) false else { put("weight", Piece("Weight", "${Fmt.trim(v)} kg", Cat.HEALTH, { it.copy(weight = v) })); true } } }
        }
        // ---- food and water
        if (on(Cat.NUTR)) { fun wet(n: String, u: String): Boolean { val v = num(n) * when { u == "ml" -> 1.0; u.startsWith("l") -> 1000.0; u.isEmpty() -> if (num(n) <= 10) 1000.0 else 1.0; else -> a.cup.toDouble() }; if (v !in 0.0..10000.0) return false; put("water", Piece("Water", if (v >= 1000) "${Fmt.trim(v / 1000)} l" else "${Fmt.n0(v)} ml", Cat.NUTR, { it.copy(water = v) })); return true }
            val u = """(ml|liters?|litres?|litri|litru|l|glasses|glass|cups?|pahare?|cani)"""; hit("""$N\s*$u\s*(?:of |de )?(?:water|apa)""") { g -> wet(g[1], g[2]) }; hit("""(?:water|apa|drank|baut)\s*:?\s*$N\s*$u?""") { g -> wet(g[1], g[2]) }
            fun gram(key: String, words: String, label: String, unit: String, top: Double, set: (DayLog, Double) -> DayLog) { fun ok(v: Double): Boolean { if (v !in 0.0..top) return false; put(key, Piece(label, Fmt.n0(v) + unit, Cat.NUTR, { set(it, v) })); return true }; hit("""$N\s*(?:g|grams?|grame)?\s*(?:of |de )?(?:$words)""") { g -> ok(num(g[1])) }; hit("""(?:$words)\s*:?\s*$N\s*(?:g|grams?|grame)?""") { g -> ok(num(g[1])) } }
            gram("kcal", "kcal|calories|calorii", "Calories", "", 15000.0) { l, v -> l.copy(kcal = v) }; gram("protein", "proteins?|proteine", "Protein", " g", 1000.0) { l, v -> l.copy(protein = v) }; gram("carbs", "carbs|carbohydrates|carbohidrati", "Carbs", " g", 2000.0) { l, v -> l.copy(carbs = v) }; gram("fats", "fats?|grasimi", "Fats", " g", 1000.0) { l, v -> l.copy(fats = v) } }
        // ---- ratings
        rate("mood", "mood|felt|feeling|stare|starea|dispozitie|m-am simtit", "Mood", Cat.MOOD) { l, v -> l.copy(mood = v) }; rate("social", "social|sociability|sociabilitate", "Sociability", Cat.MOOD) { l, v -> l.copy(social = v) }
        if (on(Cat.PROD)) hit("""(?:focus|focused|concentrare|atentie)(?:\s+(?:is|was|of|de|a fost|la))?\s*:?\s*$N\s*(%|procente|percent)?(?:\s*(?:/|din|out of)\s*10)?(?:(?<=%)(?=\s|$))?""") { g -> /* kept as a percentage; "focus 8" is eight out of ten */ val v = num(g[1]).let { if (g[2].isEmpty() && it <= 10) it * 10 else it }; if (v !in 1.0..100.0) false else { put("focus", Piece("Focus", "${Fmt.n0(v)}%", Cat.PROD, { it.copy(focus = v) })); true } }; rate("prod", "productivity|productive|productivitate|productiv", "Productivity", Cat.PROD) { l, v -> l.copy(prod = v) }
        // ---- hours
        len("study", "studied|study|studying|homework|invatat|am invatat|studiu|teme|studiat", "Study", Cat.PROD, 14.0) { l, v -> l.copy(outside = v) }; len("school", "school|classes|scoala|ore de curs|cursuri|facultate", "School", Cat.PROD, 14.0) { l, v -> l.copy(school = v) }
        len("phone", "phone|telefon|telefonul", "Phone", Cat.SCREEN, 16.0) { l, v -> l.copy(phone = v) }; len("pc", "pc|computer|laptop|calculator|calculatorul", "PC", Cat.SCREEN, 16.0) { l, v -> l.copy(pc = v) }
        // ---- your own habits and trackers, by the names you gave them
        if (on(Cat.HABITS)) for (h in a.habitSlots(day).sortedByDescending { a.habitName(it, day).length }) { val n = folded(a.habitName(h, day)).trim(); if (n.length < 3) continue; if (r("""$NO(?: \p{L}+)?\s+${Regex.escape(n)}""").find(x)?.also(::cut) != null) continue; hit(Regex.escape(n)) { put("h$h", Piece(a.habitName(h, day), "Done", Cat.HABITS, { it.copy(habits = it.habits + h) })); true } }
        for (k in a.live.sortedByDescending { it.name.length }) { val n = Regex.escape(folded(k.name).trim()); if (k.name.length < 2) continue; fun ok(v: Double): Boolean { if (v < 0 || v > k.max) return false; put("o${k.id}", Piece(k.name, k.say(v), null, { it.track(k.id, v) })); return true }
            if (k.kind == "time") { hit("""$n\s*:?\s*$D""") { g -> mins(g, 1, 12.0)?.let { ok(it.toDouble()) } ?: false }; hit("""$D\s*(?:of |de )?$n""") { g -> mins(g, 1, 12.0)?.let { ok(it.toDouble()) } ?: false } } else { hit("""$n\s*:?\s*$N""") { g -> ok(num(g[1])) }; hit("""$N\s*(?:x |of |de |${Regex.escape(folded(k.unit).ifEmpty { "x" })} )?(?:de )?${n}s?""") { g -> ok(num(g[1])) }; if (k.kind == "count" || k.kind == "yes") hit(n) { ok(1.0) } } }
        // ---- what is left with a number in it is money
        val words = Regex("""[\p{L}\p{N}'’.,%-]+""").findAll(x).toList(); val amount = Regex("""(?<![\p{L}\d])$N(?=\s|$|lei|ron)""").find(x); val left = words.filter { w -> w.value.any(Char::isLetter) && w.value.trim('.', ',') !in SPARE && !Regex("""\d+(?:[.,]\d+)?(?:lei|ron)""").matches(w.value) }
        val note = if (left.isEmpty()) "" else orig.substring(left.first().range.first, min(orig.length, left.last().range.last + 1)).replace(Regex("""\s*\d+(?:[.,]\d{1,2})?\s*(?:lei|ron)?\s*$""", RegexOption.IGNORE_CASE), "").trim()
        val paid = Regex("""\b(?:lei|ron|spent|paid|bought|cheltuit|platit|cumparat|dat)\b|\d(?:lei|ron)""").containsMatchIn(x)
        if (amount != null && on(Cat.FIN) && num(amount.groupValues[1]).let { it > 0 && it < 1e6 } && (note.isNotEmpty() || paid)) { val v = num(amount.groupValues[1]); val c = catFor(a, note); lastTx = bits.size; bits += Piece(note.ifEmpty { "Purchase" }.replaceFirstChar { it.uppercase() }, "${Fmt.trim(v)} lei, ${tr(c)}", Cat.FIN, tx = Tx(date = day, amount = v, category = c, note = note)) }
        else if (left.isNotEmpty() || amount != null) { val t = bits.getOrNull(lastTx)?.tx // "35 lunch and coffee": the second word belongs to the same purchase
            if (amount == null && t != null && lastTx == bits.size - 1 && start == bits.size && left.size <= 3) { val n = "${t.note}, $note"; bits[lastTx] = Piece(n.replaceFirstChar { it.uppercase() }, bits[lastTx].value, Cat.FIN, tx = t.copy(note = n)) } else if (start == bits.size || amount != null) lost += orig } }
    return Heard(bits, lost) }

/** The category a purchase most likely belongs to: the one you gave the same words before, else one that sounds like them. */
fun catFor(a: AppData, note: String): String { val n = note.trim().lowercase(); a.txs.asReversed().firstOrNull { it.type == "Expense" && it.note.trim().lowercase() == n && it.category.isNotBlank() }?.let { return it.category }
    return a.categories.firstOrNull { c -> n.split(' ').any { w -> w.length > 3 && c.lowercase().split(' ').any { it.startsWith(w) } } } ?: guessCat(note, a).let { g -> if (g != "Other" && g != a.categories.lastOrNull()) g else a.categories.firstOrNull { c -> HINT[c]?.split(' ')?.any { it in folded(n).split(' ', ',') } == true } ?: g } }
private val HINT = mapOf("Food & groceries" to "food groceries milk bread supermarket lidl kaufland mega profi auchan carrefour penny paine lapte alimente mancare piata legume fructe", "Eating out" to "breakfast lunch dinner coffee pizza burger restaurant snack kebab mic dejun pranz cina cafea shaorma covrig", "Transport" to "bus metro taxi uber bolt train fuel ticket autobuz metrou tren benzina motorina bilet", "Fun & going out" to "cinema movie concert game party bar film petrecere joc bere", "Clothes" to "shirt shoes jeans jacket tricou pantofi blugi geaca haine", "Health & sport" to "pharmacy doctor gym farmacie medicament sala dentist", "Tech" to "cable charger phone cablu incarcator telefon casti", "Gifts" to "gift present cadou flori", "School" to "book notebook pen carte caiet pix rechizite")
