package com.lifetracker.app.sync

import com.lifetracker.app.engine.*
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.*
import java.security.spec.ECGenParameterSpec
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.*
import javax.crypto.spec.*

/*
 * Two locks: one for a Versus card on its way over Bluetooth, one for a backup file with a password.
 * Only what Java brings along: P-256, HMAC-SHA256, PBKDF2 and AES-GCM.
 */

private fun random(n: Int) = ByteArray(n).also { SecureRandom().nextBytes(it) }
private fun sha(vararg p: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").run { p.forEach { update(it.size.toByte()); update(it) }; digest() }
private fun mac(k: ByteArray, d: ByteArray): ByteArray = Mac.getInstance("HmacSHA256").run { init(SecretKeySpec(k, "HmacSHA256")); doFinal(d) }
private fun gcm(mode: Int, k: ByteArray, iv: ByteArray, d: ByteArray, extra: ByteArray? = null): ByteArray =
    Cipher.getInstance("AES/GCM/NoPadding").run { init(mode, SecretKeySpec(k, "AES"), GCMParameterSpec(128, iv)); extra?.let(::updateAAD); doFinal(d) }

// ---------- Versus ----------

/** Fresh keys for one meeting. The phone that answers promises its key first, so nobody in between can choose the check number. */
class Meeting : Sealer {
    private val kp = KeyPairGenerator.getInstance("EC").run { initialize(ECGenParameterSpec("secp256r1")); generateKeyPair() }
    private val salt = random(16)
    override val offer: ByteArray = kp.public.encoded + salt
    override val promise: ByteArray = sha(offer)
    override fun keeps(promise: ByteArray, offer: ByteArray) = MessageDigest.isEqual(promise, sha(offer))

    override fun open(theirs: ByteArray, caller: Boolean): Line {
        require(theirs.size in 60..160) { "no key" }
        val key = KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(theirs.copyOf(theirs.size - 16)))
        val secret = KeyAgreement.getInstance("ECDH").run { init(kp.private); doPhase(key, true); generateSecret() }
        val root = mac(if (caller) sha(offer, theirs) else sha(theirs, offer), secret)
        fun make(what: String) = mac(root, what.toByteArray())
        val out = make(if (caller) "caller" else "answer"); val into = make(if (caller) "answer" else "caller")
        val n = make("check").let { b -> (b[0].toInt() and 127 shl 16) or (b[1].toInt() and 255 shl 8) or (b[2].toInt() and 255) } % 10_000
        return object : Line {
            override val check = n.toString().padStart(4, '0')
            private var sent = 0; private var got = 0
            private fun iv(k: Int) = ByteArray(12).also { b -> for (x in 0..3) b[11 - x] = (k shr 8 * x).toByte() }
            override fun seal(b: ByteArray) = gcm(Cipher.ENCRYPT_MODE, out, iv(sent++), b)
            override fun open(b: ByteArray) = gcm(Cipher.DECRYPT_MODE, into, iv(got), b).also { got++ }
        }
    }
}

// ---------- backups with a password ----------

/** The key a password gives. Making it takes a moment on purpose, so it is made once and kept on the phone. */
class Vault(val salt: ByteArray, val rounds: Int, val key: ByteArray) {
    /** Closes a backup. The file says it is a Life Tracker backup and how to open it, and nothing about what is inside. */
    fun lock(backup: String): String {
        val iv = random(12)
        val head = JSONObject().put("app", "Life Tracker").put("locked", 1)
        val zip = ByteArrayOutputStream().also { o -> GZIPOutputStream(o).use { it.write(backup.toByteArray()) } }.toByteArray()
        return head.put("rounds", rounds).put("salt", b64(salt)).put("iv", b64(iv)).put("data", b64(gcm(Cipher.ENCRYPT_MODE, key, iv, zip, MARK))).toString()
    }

    /** Opens what this very key has closed, to see whether a copy arrived in one piece. */
    fun reopen(file: String): String { val o = JSONObject(file)
        val zip = try { gcm(Cipher.DECRYPT_MODE, key, raw(o.getString("iv")), raw(o.getString("data")), MARK) } catch (_: GeneralSecurityException) { throw BackupProblem("The copy is not complete") }
        return GZIPInputStream(ByteArrayInputStream(zip)).use { it.readBytes().decodeToString() } }

    /** To keep in the app's own settings. */
    fun text() = "$rounds:${b64(salt)}:${b64(key)}"

    companion object {
        const val ROUNDS = 310_000
        const val SHORTEST = 8
        private val MARK = "Life Tracker backup 1".toByteArray()
        private fun b64(b: ByteArray): String = Base64.getEncoder().encodeToString(b)
        private fun raw(s: String): ByteArray = Base64.getDecoder().decode(s)

        fun of(password: String, salt: ByteArray = random(16), rounds: Int = ROUNDS): Vault {
            val spec = PBEKeySpec(password.toCharArray(), salt, rounds, 256)
            return Vault(salt, rounds, SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded.also { spec.clearPassword() })
        }

        fun read(s: String): Vault? = runCatching { s.split(":").let { Vault(raw(it[1]), it[0].toInt(), raw(it[2])) } }.getOrNull()

        fun locked(file: String): Boolean = runCatching { JSONObject(file).let { it.optString("app") == "Life Tracker" && it.has("locked") } }.getOrDefault(false)

        /** Opens a locked backup. Fails with a reason a person understands. */
        fun unlock(file: String, password: String): String {
            val o = JSONObject(file)
            if (o.getInt("locked") > 1) throw BackupProblem("This backup comes from a newer version. Update the app first")
            val rounds = o.getInt("rounds"); if (rounds !in 1000..5_000_000) throw BackupProblem("This backup is damaged and can't be opened")
            val v = of(password, raw(o.getString("salt")), rounds)
            val zip = try { gcm(Cipher.DECRYPT_MODE, v.key, raw(o.getString("iv")), raw(o.getString("data")), MARK) } catch (_: GeneralSecurityException) { throw BackupProblem("That password doesn't open this backup") }
            return GZIPInputStream(ByteArrayInputStream(zip)).use { it.readBytes().decodeToString() }
        }
    }
}
