package com.lifetracker.app.sync

import java.io.*
import java.net.*
import java.security.*
import java.security.spec.*
import java.util.concurrent.atomic.AtomicInteger
import javax.crypto.*
import javax.crypto.spec.*
import kotlin.concurrent.thread

/*
 * Phone and PC on the same home network. The phone calls, the PC answers. Shared by both apps, so nothing from Android or Compose here.
 *
 * Every connection agrees on fresh keys (ECDH on P-256) and everything after that is encrypted (AES-GCM).
 * Pairing: the PC promises its key before it sees the phone's, so nobody in between can steer the six digits both screens show.
 * Later: the key saved at pairing is mixed in, so only the paired phone and PC understand each other.
 */
const val LAN_PORT = 47131
private const val HELLO = "LTS1"
private const val MAX = 32 shl 20
private const val WAIT = 10_000

class LinkRefused(why: String) : IOException(why)

private fun sha(vararg p: ByteArray) = MessageDigest.getInstance("SHA-256").run { p.forEach { update(byteArrayOf((it.size shr 8).toByte(), it.size.toByte())); update(it) }; digest() }
private fun mac(k: ByteArray, d: ByteArray) = Mac.getInstance("HmacSHA256").run { init(SecretKeySpec(k, "HmacSHA256")); doFinal(d) }
private fun random(n: Int) = ByteArray(n).also { SecureRandom().nextBytes(it) }
private fun pair() = KeyPairGenerator.getInstance("EC").run { initialize(ECGenParameterSpec("secp256r1")); generateKeyPair() }
private fun agree(own: PrivateKey, other: ByteArray) = KeyAgreement.getInstance("ECDH").run { init(own); doPhase(KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(other)), true); generateSecret() }

private fun DataOutputStream.part(b: ByteArray) { writeShort(b.size); write(b) }
private fun DataInputStream.part(): ByteArray { val n = readUnsignedShort(); if (n > 1024) throw LinkRefused("Not a Life Tracker device."); return ByteArray(n).also(::readFully) }

/** An open, encrypted line. [digits] is what both screens show while pairing; [key] is what both keep afterwards. */
class Wire internal constructor(private val s: Socket, private val i: DataInputStream, private val o: DataOutputStream, val peer: String, val pairing: Boolean, secret: ByteArray, talk: ByteArray, caller: Boolean) : Closeable {
    private val root = mac(talk, secret)
    private fun make(what: String) = mac(root, what.toByteArray())
    val digits: String = make("digits").let { b -> ((b[0].toLong() and 127 shl 24) or (b[1].toLong() and 255 shl 16) or (b[2].toLong() and 255 shl 8) or (b[3].toLong() and 255)) % 1_000_000 }.toString().padStart(6, '0')
    val key: ByteArray = make("keep")
    private val out = SecretKeySpec(make(if (caller) "caller" else "answer"), "AES"); private val into = SecretKeySpec(make(if (caller) "answer" else "caller"), "AES")
    private var sent = 0L; private var got = 0L
    private fun aes(mode: Int, k: SecretKey, n: Long) = Cipher.getInstance("AES/GCM/NoPadding").apply { init(mode, k, GCMParameterSpec(128, ByteArray(12).also { b -> for (x in 0..7) b[11 - x] = (n shr 8 * x).toByte() })) }

    @Synchronized fun send(text: String) { val b = aes(Cipher.ENCRYPT_MODE, out, sent++).doFinal(text.toByteArray()); if (b.size > MAX) throw IOException("Too much for one message."); o.writeInt(b.size); o.write(b); o.flush() }
    /** Waits for the next message. Fails when it was changed on the way or the other side has a different key. */
    fun read(wait: Int = WAIT): String {
        s.soTimeout = wait; val n = i.readInt(); if (n !in 16..MAX) throw LinkRefused("Not a Life Tracker device.")
        val b = ByteArray(n).also(i::readFully)
        return try { String(aes(Cipher.DECRYPT_MODE, into, got++).doFinal(b)) } catch (x: GeneralSecurityException) { throw LinkRefused("The other device is not the paired one.") }
    }
    /** Both sides call this when the person has said the digits match. The key counts only after both did. */
    fun confirm(wait: Int = 120_000): ByteArray { send("ok"); if (read(wait) != "ok") throw LinkRefused("Not accepted on the other device."); return key }
    override fun close() { runCatching { s.close() } }

    companion object {
        /** The phone's side. [key] is null while pairing. */
        fun call(host: String, port: Int, me: String, key: ByteArray?, wait: Int = 4000): Wire {
            val s = Socket(); try {
                s.connect(InetSocketAddress(host, port), wait); s.soTimeout = WAIT; s.tcpNoDelay = true
                val i = DataInputStream(s.getInputStream().buffered()); val o = DataOutputStream(s.getOutputStream().buffered())
                if (String(i.part()) != HELLO) throw LinkRefused("Not a Life Tracker device."); val peer = i.part(); val promise = i.part()
                val kp = pair(); val pub = kp.public.encoded; val salt = random(32); val mode = byteArrayOf(if (key == null) 1 else 0)
                o.part(HELLO.toByteArray()); o.part(me.toByteArray()); o.part(mode); o.part(pub); o.part(salt); o.flush()
                val pub2 = i.part(); val salt2 = i.part()
                if (!MessageDigest.isEqual(promise, sha(pub2, salt2))) throw LinkRefused("Someone changed the connection.")
                return Wire(s, i, o, String(peer), key == null, agree(kp.private, pub2) + (key ?: ByteArray(32)), sha(peer, me.toByteArray(), mode, pub, salt, pub2, salt2), true)
            } catch (x: Throwable) { s.close(); throw if (x is EOFException) LinkRefused("The computer is not accepting this phone.") else x }
        }
        internal fun answer(s: Socket, me: String, key: (String) -> ByteArray?, open: () -> Boolean): Wire {
            s.soTimeout = WAIT; s.tcpNoDelay = true
            val i = DataInputStream(s.getInputStream().buffered()); val o = DataOutputStream(s.getOutputStream().buffered())
            val kp = pair(); val pub = kp.public.encoded; val salt = random(32)
            o.part(HELLO.toByteArray()); o.part(me.toByteArray()); o.part(sha(pub, salt)); o.flush()
            if (String(i.part()) != HELLO) throw LinkRefused("Not a Life Tracker device."); val peer = i.part(); val mode = i.part(); val pub2 = i.part(); val salt2 = i.part()
            val new = mode.contentEquals(byteArrayOf(1)); val k = if (new) null else key(String(peer)) ?: throw LinkRefused("Unknown phone.")
            if (new && !open()) throw LinkRefused("Pairing is not open.")
            o.part(pub); o.part(salt); o.flush()
            return Wire(s, i, o, String(peer), new, agree(kp.private, pub2) + (k ?: ByteArray(32)), sha(me.toByteArray(), peer, mode, pub2, salt2, pub, salt), false)
        }
    }
}

/** The PC's side: waits for the paired phone, and for a new one only while [pairing] is on. Each call gets its own thread. */
class LanHost(val id: String, private val key: (String) -> ByteArray?, port: Int = LAN_PORT, at: InetAddress? = null, private val take: (Wire) -> Unit) : Closeable {
    @Volatile var pairing = false
    private val both = open(port, at); private val tcp = both.first; private val udp = both.second; private val busy = AtomicInteger()
    /** Both sockets on one port, or none: when the second one is taken, the first is let go, so trying again can work. With port 0 any free pair will do. */
    private fun open(port: Int, at: InetAddress?): Pair<ServerSocket, DatagramSocket> { var n = 0; while (true) { val t = ServerSocket(port, 8, at); try { return t to DatagramSocket(t.localPort, at) } catch (x: Exception) { t.close(); if (port != 0 || ++n > 30) throw x } } }
    val port get() = tcp.localPort
    init {
        thread(isDaemon = true, name = "lan-link") { while (!tcp.isClosed) { val s = runCatching { tcp.accept() }.getOrNull() ?: continue
            if (busy.incrementAndGet() > 8) { busy.decrementAndGet(); s.close(); continue }
            thread(isDaemon = true) { try { Wire.answer(s, id, key) { pairing }.use(take) } catch (_: Exception) { } finally { s.close(); busy.decrementAndGet() } } } }
        // Answers "where are you?" only when asked by name, or while pairing.
        thread(isDaemon = true, name = "lan-find") { val b = ByteArray(128); while (!udp.isClosed) runCatching { val p = DatagramPacket(b, b.size); udp.receive(p); val q = String(b, 0, p.length)
            if (q == "$HELLO?$id" || q == "$HELLO?" && pairing) { val a = "$HELLO!$id ${this.port}".toByteArray(); udp.send(DatagramPacket(a, a.size, p.socketAddress)) } } }
    }
    override fun close() { runCatching { tcp.close() }; runCatching { udp.close() } }
}

/** The phone's search on the network it is on. [id] null finds a PC that is pairing. Gives address and port. */
fun findHost(id: String?, wait: Int = 2500, port: Int = LAN_PORT, extra: List<InetAddress> = emptyList()): Triple<String, Int, String>? = DatagramSocket().use { u ->
    u.broadcast = true; u.soTimeout = 400; val q = "$HELLO?${id ?: ""}".toByteArray()
    val to = NetworkInterface.getNetworkInterfaces().toList().filter { runCatching { it.isUp && !it.isLoopback }.getOrDefault(false) }.flatMap { n -> n.interfaceAddresses.mapNotNull { it.broadcast } } + InetAddress.getByName("255.255.255.255") + extra
    val end = System.nanoTime() + wait * 1_000_000L; val b = ByteArray(128)
    while (System.nanoTime() < end) {
        to.forEach { runCatching { u.send(DatagramPacket(q, q.size, it, port)) } }
        try { val p = DatagramPacket(b, b.size); u.receive(p); val a = String(b, 0, p.length)
            if (a.startsWith("$HELLO!")) { val (who, at) = a.drop(HELLO.length + 1).split(" "); if (id == null || who == id) return@use Triple(p.address.hostAddress!!, at.toInt(), who) }
        } catch (_: SocketTimeoutException) { } catch (_: IndexOutOfBoundsException) { } catch (_: NumberFormatException) { }
    }
    null
}
