package com.lifetracker.app.engine

import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import kotlin.math.*

/*
 * What phone time is made of. Worked out on the phone from Android's own log, kept in one file there, and never synced or put into a backup.
 */

enum class AppKind(val label: String) { SOCIAL("Social media"), VIDEO("Video"), GAMES("Games"), CHAT("Messages and calls"), WEB("Browsing and news"), MUSIC("Music and podcasts"), WORK("Study and work"), OTHER("Everything else") }

/** Beginnings of package names, by what the app is for. A longer beginning wins over a shorter one. */
private val KNOWN: List<Pair<String, AppKind>> = listOf(
    AppKind.CHAT to "com.whatsapp org.telegram org.thunderdog.challegram org.thoughtcrime.securesms com.facebook.orca com.facebook.mlite com.discord com.viber com.skype com.tencent.mm com.google.android.apps.messaging com.google.android.apps.tachyon com.google.android.dialer com.google.android.contacts com.samsung.android.messaging com.samsung.android.dialer com.samsung.android.incallui com.android.dialer com.android.mms com.android.incallui com.android.phone com.android.contacts jp.naver.line com.kakao.talk com.imo.android com.groupme kik.android com.google.android.talk com.truecaller ch.threema com.wire org.briarproject im.vector",
    AppKind.SOCIAL to "com.instagram com.zhiliaoapp.musically com.ss.android.ugc com.facebook.katana com.facebook.lite com.snapchat com.twitter com.reddit com.pinterest com.bereal com.linkedin com.tumblr com.vkontakte org.joinmastodon xyz.blueskyweb com.instagram.barcelona com.tinder com.bumble com.badoo co.hinge com.okcupid com.quora com.locket com.ftw_and_co.happn com.clubhouse com.nextdoor",
    AppKind.VIDEO to "com.google.android.youtube com.google.android.apps.youtube.kids com.netflix com.hbo com.wbd com.disney com.amazon.avod tv.twitch com.kick com.crunchyroll org.videolan com.plexapp com.mxtech ro.antenaplay ro.protv com.voyo com.max com.skyshowtime tv.pluto com.apple.atve com.bbc.iplayer tv.vimeo com.vimeo com.dailymotion com.stremio org.xbmc.kodi com.google.android.videos org.schabi.newpipe com.mubi com.rakuten",
    AppKind.MUSIC to "com.google.android.apps.youtube.music com.spotify deezer.android com.soundcloud com.aspiro.tidal com.apple.android.music com.amazon.mp3 com.google.android.apps.podcasts fm.castbox au.com.shiftyjelly.pocketcasts com.shazam com.bandcamp com.audible com.storytel com.sec.android.app.music com.miui.player tunein.player com.bandlab com.musixmatch fm.last com.smule com.anghami com.zing ro.kissfm ro.europafm",
    AppKind.GAMES to "com.supercell com.roblox com.mojang com.king com.activision com.mihoyo com.hoyoverse com.epicgames com.chess org.lichess com.nianticlabs com.ea com.gameloft com.rovio com.kiloo com.sybo com.outfit7 com.playrix com.zynga com.tencent.ig com.pubg com.dts.freefire com.innersloth com.nintendo com.fingersoft com.halfbrick com.miniclip com.moonactive com.dreamgames com.nytimes.crossword com.firsttouchgames com.riotgames com.ubisoft com.voodoo io.voodoo com.ketchapp com.tapblaze com.robtopx jp.konami com.igg com.scopely com.bigfishgames com.peoplefun com.easybrain com.google.android.play.games com.valvesoftware com.microsoft.xboxone com.playstation com.garena com.blizzard com.dena com.bandainamcoent com.squareenix com.netease com.lilithgame com.plarium com.azurgames com.crazylabs",
    AppKind.WORK to "com.google.android.apps.classroom com.google.android.apps.docs com.google.android.keep com.google.android.calendar com.google.android.gm com.google.android.apps.meetings com.google.android.apps.translate com.google.android.apps.tasks com.google.android.calculator com.samsung.android.app.notes com.samsung.android.calendar com.microsoft.office com.microsoft.teams com.microsoft.skydrive com.microsoft.todos com.microsoft.math com.adobe.reader com.adobe.scan us.zoom notion.id com.ichi2.anki com.duolingo com.microblink.photomath org.khanacademy com.quizlet no.mobitroll.kahoot co.brainly com.wolfram org.geogebra com.desmos com.moodle ro.edus com.github com.slack com.trello com.todoist com.ticktick com.evernote md.obsidian com.forestapp com.lifetracker com.openai com.anthropic com.google.android.apps.bard com.google.android.apps.labs.language ai.perplexity com.deepseek com.microsoft.copilot com.memrise com.babbel com.busuu org.coursera com.udemy org.edx com.symbolab com.studysmarter com.camscanner com.intsig com.canva com.xmind com.grammarly com.mimo com.sololearn com.brilliant org.brilliant com.dropbox com.box com.quizizz com.socrative com.nearpod com.edmodo",
    AppKind.WEB to "com.android.chrome com.chrome org.mozilla com.opera com.brave com.duckduckgo com.microsoft.emmx com.sec.android.app.sbrowser com.android.browser com.google.android.googlequicksearchbox com.google.android.apps.magazines com.vivaldi com.kiwibrowser com.ucmobile mark.via org.torproject flipboard.app org.wikipedia com.medium com.nytimes.android com.guardian bbc.mobile.news com.cnn com.digi24 ro.digi24 ro.hotnews ro.stirileprotv ro.g4media ro.adevarul ro.libertatea ro.gsp com.ninegag com.feedly com.bloomberg com.sofascore com.flashscore eu.livesport",
    AppKind.OTHER to "com.booking com.lastpass com.google.android.apps.maps com.waze com.google.android.apps.photos com.google.android.apps.walletnfcrel com.android.settings com.android.vending com.sec.android.gallery3d com.android.camera com.google.android.GoogleCamera com.sec.android.app.camera com.revolut ro.ing ro.btrl com.google.android.apps.fitness com.google.android.deskclock").flatMap { (k, l) -> l.lowercase().split(' ').map { it to k } }.sortedByDescending { it.first.length }

/** Whole words in a package name that give an app away when nobody listed it. */
private val WORDS: List<Pair<AppKind, Set<String>>> = listOf(AppKind.CHAT to "messenger messages messaging sms chat dialer incallui".split(' ').toSet(), AppKind.MUSIC to "music radio podcast podcasts audiobook audiobooks mp3".split(' ').toSet(), AppKind.VIDEO to "video videos tv movies cinema player anime".split(' ').toSet(), AppKind.GAMES to "game games gaming puzzle sudoku solitaire crossword wordle arcade".split(' ').toSet(), AppKind.WORK to "docs notes office calendar mail email study school learn learning education dictionary calculator pdf tasks todo flashcards homework".split(' ').toSet(), AppKind.WEB to "browser news wikipedia".split(' ').toSet())

/** A first guess from the app's name and what it says about itself in Android. Every one can be changed. [declared]: Android's own category number, or -1. */
fun appKind(app: String, declared: Int = -1): AppKind { val a = app.lowercase()
    KNOWN.firstOrNull { (k, _) -> a == k || a.startsWith(k) && a[k.length] in "._" }?.let { return it.second }
    // what the maker says comes before what its name sounds like
    when (declared) { 0 -> return AppKind.GAMES; 1 -> return AppKind.MUSIC; 2 -> return AppKind.VIDEO; 4 -> return AppKind.SOCIAL; 5 -> return AppKind.WEB; 7 -> return AppKind.WORK }
    val w = a.split('.', '_', '-').drop(1); return WORDS.firstOrNull { (_, l) -> w.any { it in l } }?.first ?: AppKind.OTHER }

/** One day of the phone, all times in seconds. [use]: for each app, the seconds in each of the 24 hours. [longest]: the longest stretch without putting it down, from minute [longestAt]. */
class PhoneUse(val use: Map<String, IntArray>, val opens: Map<String, Int>, val unlocks: Int, val longest: Int, val longestAt: Int) {
    val apps: Map<String, Int> by lazy { use.mapValues { it.value.sum() } }
    val total get() = apps.values.sum()
    val hours: IntArray by lazy { IntArray(24) { h -> use.values.sumOf { it[h] } } }
    /** From 22:00 to 5:00. */
    val night get() = hours[22] + hours[23] + (0..4).sumOf { hours[it] }
    fun without(skip: Set<String>) = if (skip.none { it in use }) this else PhoneUse(use - skip, opens - skip, unlocks, longest, longestAt)
    /** Only the hours that have something, as hour and seconds one after the other. */
    fun json(): JSONObject = JSONObject().put("a", JSONObject().also { o -> use.forEach { (k, v) -> o.put(k, JSONArray(v.indices.filter { v[it] > 0 }.flatMap { listOf(it, v[it]) })) } }).put("o", JSONObject(opens)).put("u", unlocks).put("l", longest).put("t", longestAt)
    companion object {
        fun of(o: JSONObject): PhoneUse {
            val a = o.optJSONObject("a") ?: JSONObject(); val op = o.optJSONObject("o") ?: JSONObject()
            return PhoneUse(a.keys().asSequence().associateWith { k -> val l = a.getJSONArray(k); IntArray(24).also { h -> for (i in 0 until l.length() - 1 step 2) l.getInt(i).let { x -> if (x in 0..23) h[x] = l.getInt(i + 1) } } }, op.keys().asSequence().associateWith { op.getInt(it) }, o.optInt("u"), o.optInt("l"), o.optInt("t"))
        }
    }
}

/** Days from the log of [Use], with [unlock] as the moments the phone was unlocked. Two apps in a row within three seconds count as one stretch. */
fun phoneDays(log: List<Use>, unlock: List<Long>, now: Long, zone: ZoneId, skip: Set<String> = emptySet()): Map<Int, PhoneUse> {
    class Day { val use = HashMap<String, LongArray>(); val opens = HashMap<String, Int>(); var unlocks = 0; var longest = 0L; var at = 0 }
    val days = HashMap<Int, Day>(); fun dayOf(t: Long) = Instant.ofEpochMilli(t).atZone(zone)
    fun add(app: String, from: Long, to: Long) {
        var a = from
        while (a < to) {
            val z = dayOf(a); val b = min(to, z.plusHours(1).withMinute(0).withSecond(0).withNano(0).toInstant().toEpochMilli().coerceAtLeast(a + 1)); val d = days.getOrPut(z.toLocalDate().ep()) { Day() }
            d.use.getOrPut(app) { LongArray(24) }[z.hour] += b - a; a = b
        }
    }
    var app: String? = null; var screen = ""; var since = 0L; var lastApp = ""; var lastEnd = 0L; var run = 0L; var runEnd = 0L
    fun close(end: Long) {
        val x = app ?: return; app = null; if (x in skip || end <= since) return
        add(x, since, end); val z = dayOf(since); val d = days.getOrPut(z.toLocalDate().ep()) { Day() }
        if (x != lastApp || since - lastEnd > 30_000) d.opens.merge(x, 1, Int::plus)
        if (since - runEnd > 3_000) run = since
        runEnd = end; lastApp = x; lastEnd = end
        val s = dayOf(run); val o = days.getOrPut(s.toLocalDate().ep()) { Day() }; if (end - run > o.longest) { o.longest = end - run; o.at = s.hour * 60 + s.minute }
    }
    log.sortedBy { it.at }.forEach { u -> when (u.kind) { 1 -> { close(u.at); app = u.app; screen = u.screen; since = u.at }; 2 -> if (app == u.app && screen == u.screen) close(u.at); else -> { close(u.at); runEnd = 0 } } }
    close(now); unlock.forEach { days.getOrPut(dayOf(it).toLocalDate().ep()) { Day() }.unlocks++ }
    return days.mapValues { (_, d) -> PhoneUse(d.use.mapValues { (_, h) -> IntArray(24) { (h[it] / 1000).toInt() } }.filterValues { it.sum() > 0 }, d.opens, d.unlocks, (d.longest / 1000).toInt(), d.at) }
}

/** Several days put together: averages for each day that has data. */
class PhoneSum(val days: Int, val total: Double, val kinds: List<Pair<AppKind, Double>>, val apps: List<Triple<String, Double, Double>>, /** For each kind, the seconds in each hour of an average day. */ val hours: Map<AppKind, DoubleArray>, val unlocks: Double, val night: Double)
/** Seconds a day. [kind] says what an app is for. Null without any day. */
fun phoneSum(l: Collection<PhoneUse>, kind: (String) -> AppKind): PhoneSum? {
    if (l.isEmpty()) return null; val n = l.size.toDouble(); val apps = HashMap<String, Double>(); val opens = HashMap<String, Double>(); l.forEach { d -> d.apps.forEach { (k, v) -> apps.merge(k, v / n, Double::plus) }; d.opens.forEach { (k, v) -> opens.merge(k, v / n, Double::plus) } }
    return PhoneSum(l.size, apps.values.sum(), AppKind.entries.map { k -> k to apps.filterKeys { kind(it) == k }.values.sum() }.filter { it.second > 0 }.sortedByDescending { it.second }, apps.entries.sortedByDescending { it.value }.map { Triple(it.key, it.value, opens[it.key] ?: 0.0) }, AppKind.entries.associateWith { k -> DoubleArray(24) { h -> l.sumOf { d -> d.use.entries.sumOf { (a, v) -> if (kind(a) == k) v[h] else 0 } } / n } }.filterValues { it.sum() > 0 }, l.sumOf { it.unlocks } / n, l.sumOf { it.night } / n)
}
/** What stands out, in plain words. The strongest first, three at most. */
fun phoneSays(now: PhoneSum, before: PhoneSum?, name: (String) -> String): List<String> {
    val out = ArrayList<Pair<Double, String>>(); fun h(s: Double) = Fmt.dur(s / 3600)
    now.kinds.firstOrNull()?.let { (k, v) -> if (now.total > 600) out += v / now.total to "${k.label} is ${Fmt.pct(v / now.total)} of your phone time, ${h(v)} a day." }
    now.apps.firstOrNull()?.let { (a, v, _) -> if (v > 900) out += .45 to "${name(a)} alone adds up to ${Fmt.n0(v * 365 / 86400)} full days a year." }
    if (now.night > 1200) out += now.night / 7200 to "${h(now.night)} a day fall between 22:00 and 5:00."
    if (now.unlocks >= 20) out += .3 to "You unlock it ${Fmt.n0(now.unlocks)} times a day, about every ${Fmt.n0(16 * 60 / now.unlocks)} minutes while awake."
    if (before != null && before.total > 600) { val d = now.total - before.total; if (abs(d) > 600) out += min(1.0, abs(d) / before.total * 2) to "That is ${h(abs(d))} a day ${if (d < 0) "less" else "more"} than the week before."
        val k = AppKind.entries.map { x -> x to (now.kinds.firstOrNull { it.first == x }?.second ?: 0.0) - (before.kinds.firstOrNull { it.first == x }?.second ?: 0.0) }.maxByOrNull { abs(it.second) }; if (k != null && abs(k.second) > 900) out += .4 to "The biggest change is ${k.first.label.lowercase()}: ${h(abs(k.second))} a day ${if (k.second < 0) "less" else "more"}." }
    return out.sortedByDescending { it.first }.take(3).map { it.second }
}
/** Made-up days for sample data. */
fun phoneSample(today: Int): Map<Int, PhoneUse> = (today - 27..today).associateWith { d ->
    val r = java.util.Random(d * 13L); val free = Fmt.wd(d) > 5; val base = listOf("com.instagram.android" to 45, "com.zhiliaoapp.musically" to 40, "com.google.android.youtube" to 35, "com.whatsapp" to 28, "com.android.chrome" to 16, "com.supercell.clashroyale" to if (free) 30 else 9, "com.spotify.music" to 6, "com.google.android.apps.classroom" to if (free) 1 else 9, "com.duolingo" to 6)
    val w = DoubleArray(24) { h -> if (h in 1..6) .02 else if (h in 8..13 && !free) .25 else if (h >= 20) 1.5 else .8 }; val use = base.associate { (a, m) -> val x = m * 60 * (.45 + r.nextDouble() * 1.1); val v = DoubleArray(24) { w[it] * (.3 + r.nextDouble() * 1.4) }; val s = v.sum(); a to IntArray(24) { (x * v[it] / s).toInt() } }
    PhoneUse(use, use.mapValues { max(1, it.value.sum() / 260) }, 45 + r.nextInt(50), 1200 + r.nextInt(2600), 20 * 60 + r.nextInt(170))
}
/** Days to keep: what is in [old], with fresher or fuller days from [new]. A day whose log is already partly gone never replaces the whole one. */
fun phoneMerge(old: Map<Int, PhoneUse>, new: Map<Int, PhoneUse>, today: Int, keep: Int = 400): Map<Int, PhoneUse> = (old + new.filter { (d, u) -> d >= today || u.total >= (old[d]?.total ?: 0) }).filterKeys { it in today - keep + 1..today }
