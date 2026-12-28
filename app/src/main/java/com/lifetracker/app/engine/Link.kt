package com.lifetracker.app.engine

import org.json.JSONObject

/*
 * How two phones talk. One of them asks, the other answers; the bytes travel over Bluetooth, between Android and iPhone alike.
 *
 * Before anything personal crosses, both agree on fresh keys. In the open there is only the version and a promise of a key.
 * The answering phone shows its key after it has seen the other one, so nobody in between can choose the check number
 * that both screens show. Names, account codes and cards travel encrypted, and a card only after both people said yes.
 */

/** Who the other person is. [check]: the four digits both screens show. */
class Hello(val id: String, val name: String, val ver: String, val check: String = "") {
    fun bytes() = JSONObject().put("i", id).put("n", name.take(20)).put("v", ver).toString().encodeToByteArray()

    companion object {
        /** Stands for a phone that has not said who it is. Older versions of the app read it and see that the versions differ. */
        const val NOBODY = "0000000000000000"
        fun of(b: ByteArray): Hello? = runCatching {
            JSONObject(b.decodeToString()).let { Hello(it.getString("i"), Side.clean(it.optString("n")), it.optString("v").take(12)) }
        }.getOrNull()?.takeIf { Regex("[0-9a-f]{16}").matches(it.id) }
    }
}

/** Fresh keys for one meeting. The phone brings its own implementation (sync/Seal.kt on Android). */
interface Sealer {
    /** The public part, shown to the other phone. */ val offer: ByteArray
    /** Fits exactly one offer and gives nothing away about it. */ val promise: ByteArray
    fun keeps(promise: ByteArray, offer: ByteArray): Boolean
    fun open(theirs: ByteArray, caller: Boolean): Line
}

/** An encrypted line between two phones. */
interface Line {
    val check: String
    fun seal(b: ByteArray): ByteArray
    fun open(b: ByteArray): ByteArray
}

object Link {
    val AID = byteArrayOf(0xF0.toByte(), 0x4C, 0x49, 0x46, 0x45, 0x56, 0x53)
    val OK = byteArrayOf(0x90.toByte(), 0); val NO = byteArrayOf(0x69, 0x85.toByte()); val BAD = byteArrayOf(0x6F, 0)
    /** Small enough for one Bluetooth message on either system, with the 16 bytes that encryption adds. */
    const val PART = 150
    const val HELLO: Byte = 0x10; const val READY: Byte = 0x20; const val PUT: Byte = 0x30; const val GET: Byte = 0x40; const val END: Byte = 0x50
    const val KEY: Byte = 0x60
    fun ask(ins: Byte, p1: Int = 0, p2: Int = 0, d: ByteArray = ByteArray(0)) =
        byteArrayOf(0x80.toByte(), ins, p1.toByte(), p2.toByte()) + (if (d.isEmpty()) ByteArray(0) else byteArrayOf(d.size.toByte()) + d) + byteArrayOf(0)
    val select = byteArrayOf(0, 0xA4.toByte(), 4, 0, AID.size.toByte()) + AID + byteArrayOf(0)
    fun parts(b: ByteArray) = (b.indices step PART).map { b.copyOfRange(it, minOf(b.size, it + PART)) }

    private const val HEX = "0123456789abcdef"
    fun hex(b: ByteArray) = b.joinToString("") { "" + HEX[it.toInt() shr 4 and 15] + HEX[it.toInt() and 15] }
    fun unhex(s: String) = ByteArray(s.length / 2) { s.substring(2 * it, 2 * it + 2).toInt(16).toByte() }
}

/** What the app has to provide for either role. agreed: this person accepted a battle with that account. */
interface Table {
    val me: Hello
    fun card(): ByteArray
    fun agreed(id: String): Boolean
    fun met(h: Hello)
    fun got(s: Side)
    fun keys(): Sealer
}

/** The answering phone. */
class Answer(private val t: Table) {
    private var keys: Sealer? = null; private var line: Line? = null
    private var peer: Hello? = null; private var theirs = false
    private var mine: List<ByteArray>? = null; private var got = arrayOfNulls<ByteArray>(0)

    fun reset() { keys = null; line = null; peer = null; theirs = false; mine = null; got = arrayOfNulls(0) }
    fun reply(a: ByteArray): ByteArray = try { answer(a) } catch (_: Exception) { Link.BAD }

    private fun answer(a: ByteArray): ByteArray {
        if (a.size >= 5 && a[1] == 0xA4.toByte()) {
            reset(); val k = t.keys(); keys = k
            return JSONObject().put("i", Hello.NOBODY).put("n", "").put("v", t.me.ver).put("k", Link.hex(k.promise)).toString().encodeToByteArray() + Link.OK
        }
        if (a.size < 5 || a[0] != 0x80.toByte()) return Link.BAD
        val n = if (a.size > 5) a[4].toInt() and 255 else 0
        val d = if (n == 0) ByteArray(0) else a.copyOfRange(5, 5 + n)
        if (a[1] == Link.KEY) { val k = keys ?: return Link.BAD; if (line != null) return Link.BAD; line = k.open(d, false); return k.offer + Link.OK }
        val l = line
        if (l == null) { // an older version introduces itself in the open: enough to say that one of the two needs an update
            if (a[1] == Link.HELLO) Hello.of(d)?.takeIf { it.ver != t.me.ver }?.let { t.met(it) }
            return Link.BAD
        }
        val r = handle(a[1], a[2].toInt() and 255, a[3].toInt() and 255, l.open(d), l)
        return if (r == null) Link.NO else l.seal(r) + Link.OK
    }

    /** Null refuses. */
    private fun handle(ins: Byte, p1: Int, p2: Int, d: ByteArray, l: Line): ByteArray? {
        val p = peer; val both = p != null && theirs && t.agreed(p.id) && p.ver == t.me.ver
        return when (ins) {
            Link.HELLO -> { val h = Hello.of(d)!!.let { Hello(it.id, it.name, it.ver, l.check) }; peer = h; t.met(h); t.me.bytes() }
            Link.READY -> { checkNotNull(p); theirs = d.firstOrNull() == 1.toByte(); byteArrayOf(if (t.agreed(p.id)) 1 else 0) }
            Link.PUT -> { if (!both) return null; if (got.size != p2) got = arrayOfNulls(p2); got[p1] = d; ByteArray(1) }
            Link.GET -> { if (!both) return null; val m = mine ?: Link.parts(t.card()).also { mine = it }; byteArrayOf(m.size.toByte()) + m[p1] }
            Link.END -> {
                if (!both || got.isEmpty() || got.any { it == null }) return null
                val s = unpack(got.fold(ByteArray(0)) { x, y -> x + y!! }); check(s.id == p!!.id); t.got(s); ByteArray(1)
            }
            else -> error("unknown")
        }
    }
}

/** The asking phone. send throws when the phones move apart; everything can then start again. alive: false stops the wait for the other person. */
suspend fun ask(t: Table, send: suspend (ByteArray) -> ByteArray, alive: () -> Boolean = { true }, rest: suspend () -> Unit): Boolean {
    suspend fun go(b: ByteArray): ByteArray {
        val r = send(b); check(r.size >= 2 && r[r.size - 2] == 0x90.toByte() && r[r.size - 1] == 0.toByte()) { "refused" }
        return r.copyOf(r.size - 2)
    }
    val first = go(Link.select); val open = Hello.of(first) ?: return false
    if (open.ver != t.me.ver) { t.met(Hello(open.id, "", open.ver)); return false }
    val promise = Link.unhex(JSONObject(first.decodeToString()).getString("k")); val keys = t.keys()
    val offer = go(Link.ask(Link.KEY, d = keys.offer)); check(keys.keeps(promise, offer)) { "someone changed the connection" }
    val l = keys.open(offer, true)
    suspend fun say(ins: Byte, p1: Int = 0, p2: Int = 0, d: ByteArray = ByteArray(1)) = l.open(go(Link.ask(ins, p1, p2, l.seal(d))))

    val h = Hello.of(say(Link.HELLO, d = t.me.bytes()))?.let { Hello(it.id, it.name, it.ver, l.check) } ?: return false
    t.met(h); if (h.ver != t.me.ver || h.id == t.me.id) return false
    while (true) {
        if (!alive()) return false
        val mine = t.agreed(h.id); val theirs = say(Link.READY, d = byteArrayOf(if (mine) 1 else 0)).firstOrNull() == 1.toByte()
        if (mine && theirs) break
        rest()
    }
    val out = Link.parts(t.card()); check(out.size < 250); out.forEachIndexed { i, p -> say(Link.PUT, i, out.size, p) }
    var all = 1; var i = 0; var b = ByteArray(0)
    while (i < all) { val r = say(Link.GET, i); all = r[0].toInt() and 255; b += r.copyOfRange(1, r.size); i++ }
    val s = unpack(b); check(s.id == h.id) { "wrong card" }
    runCatching { say(Link.END) } // the other phone already has everything here, so a lost goodbye changes nothing
    t.got(s); return true
}
