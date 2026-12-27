// Made by ios/port.py from the Android engine. Change it there.
package com.lifetracker.app.engine


/** How two phones talk. One of them asks, the other answers; the bytes travel over Bluetooth, between Android and iPhone alike. Nothing but a name, a version and an account code crosses before both people accept. */
class Hello(val id: String, val name: String, val ver: String) { fun bytes() = JSONObject().put("i", id).put("n", name.take(20)).put("v", ver).toString().encodeToByteArray()
    companion object { fun of(b: ByteArray): Hello? = runCatching { JSONObject(b.decodeToString()).let { Hello(it.getString("i"), Side.clean(it.optString("n")), it.optString("v").take(12)) } }.getOrNull()?.takeIf { Regex("[0-9a-f]{16}").matches(it.id) } } }
object Link { val AID = byteArrayOf(0xF0.toByte(), 0x4C, 0x49, 0x46, 0x45, 0x56, 0x53); val OK = byteArrayOf(0x90.toByte(), 0); val NO = byteArrayOf(0x69, 0x85.toByte()); val BAD = byteArrayOf(0x6F, 0); /** Small enough for one Bluetooth message on either system. */ const val PART = 150
    const val HELLO: Byte = 0x10; const val READY: Byte = 0x20; const val PUT: Byte = 0x30; const val GET: Byte = 0x40; const val END: Byte = 0x50
    fun ask(ins: Byte, p1: Int = 0, p2: Int = 0, d: ByteArray = ByteArray(0)) = byteArrayOf(0x80.toByte(), ins, p1.toByte(), p2.toByte()) + (if (d.isEmpty()) ByteArray(0) else byteArrayOf(d.size.toByte()) + d) + byteArrayOf(0)
    val select = byteArrayOf(0, 0xA4.toByte(), 4, 0, AID.size.toByte()) + AID + byteArrayOf(0)
    fun parts(b: ByteArray) = (b.indices step PART).map { b.copyOfRange(it, minOf(b.size, it + PART)) } }

/** What the app has to provide for either role. agreed: this person accepted a battle with that account. */
interface Table { val me: Hello; fun card(): ByteArray; fun agreed(id: String): Boolean; fun met(h: Hello); fun got(s: Side) }

/** The answering phone. */
class Answer(private val t: Table) { private var peer: Hello? = null; private var theirs = false; private var mine: List<ByteArray>? = null; private var got = arrayOfNulls<ByteArray>(0)
    fun reset() { peer = null; theirs = false; mine = null; got = arrayOfNulls(0) }
    fun reply(a: ByteArray): ByteArray = try { answer(a) } catch (_: Exception) { Link.BAD }
    private fun answer(a: ByteArray): ByteArray { if (a.size >= 5 && a[1] == 0xA4.toByte()) { reset(); return t.me.bytes() + Link.OK }; if (a.size < 5 || a[0] != 0x80.toByte()) return Link.BAD
        val n = if (a.size > 5) a[4].toInt() and 255 else 0; val d = if (n == 0) ByteArray(0) else a.copyOfRange(5, 5 + n); val p = peer; val both = p != null && theirs && t.agreed(p.id) && p.ver == t.me.ver
        return when (a[1]) { Link.HELLO -> { val h = Hello.of(d) ?: return Link.BAD; peer = h; t.met(h); Link.OK }
            Link.READY -> { if (p == null) return Link.BAD; theirs = d.firstOrNull() == 1.toByte(); byteArrayOf(if (t.agreed(p.id)) 1 else 0) + Link.OK }
            Link.PUT -> { if (!both) return Link.NO; val i = a[2].toInt() and 255; val all = a[3].toInt() and 255; if (got.size != all) got = arrayOfNulls(all); got[i] = d; Link.OK }
            Link.GET -> { if (!both) return Link.NO; val l = mine ?: Link.parts(t.card()).also { mine = it }; val i = a[2].toInt() and 255; byteArrayOf(l.size.toByte()) + l[i] + Link.OK }
            Link.END -> { if (!both || got.isEmpty() || got.any { it == null }) return Link.NO; val s = unpack(got.fold(ByteArray(0)) { x, y -> x + y!! }); if (s.id != p!!.id) return Link.BAD; t.got(s); reset(); Link.OK }
            else -> Link.BAD } } }

/** The asking phone. send throws when the phones move apart; everything can then start again. alive: false stops the wait for the other person. */
suspend fun ask(t: Table, send: suspend (ByteArray) -> ByteArray, alive: () -> Boolean = { true }, rest: suspend () -> Unit): Boolean {
    suspend fun go(b: ByteArray): ByteArray { val r = send(b); check(r.size >= 2 && r[r.size - 2] == 0x90.toByte() && r[r.size - 1] == 0.toByte()) { "refused" }; return r.copyOf(r.size - 2) }
    val h = Hello.of(go(Link.select)) ?: return false; go(Link.ask(Link.HELLO, d = t.me.bytes())); t.met(h); if (h.ver != t.me.ver || h.id == t.me.id) return false
    while (true) { if (!alive()) return false; val mine = t.agreed(h.id); val theirs = go(Link.ask(Link.READY, d = byteArrayOf(if (mine) 1 else 0))).firstOrNull() == 1.toByte(); if (mine && theirs) break; rest() }
    val out = Link.parts(t.card()); check(out.size < 250); out.forEachIndexed { i, p -> go(Link.ask(Link.PUT, i, out.size, p)) }
    var all = 1; var i = 0; var b = ByteArray(0); while (i < all) { val r = go(Link.ask(Link.GET, i)); all = r[0].toInt() and 255; b += r.copyOfRange(1, r.size); i++ }
    val s = unpack(b); check(s.id == h.id) { "wrong card" }; runCatching { go(Link.ask(Link.END)) }; t.got(s); return true } // the other phone already has everything here, so a lost goodbye changes nothing
