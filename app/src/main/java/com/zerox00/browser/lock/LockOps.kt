package com.zerox00.browser.lock

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object LockOps {
    const val MIN_LEN = 4
    const val MAX_LEN = 8
    const val FREE_TRIES = 5
    private const val ITERATIONS = 100_000
    private const val KEY_BITS = 160
    private const val BASE_WAIT_MS = 30_000L
    const val MAX_WAIT_MS = 15 * 60_000L
    const val CODE_GRACE_MS = 3 * 60_000L
    val DELAYS_MS = listOf(0L, 60_000L, 5 * 60_000L, 15 * 60_000L)

    fun validPin(pin: String): Boolean = pin.length in MIN_LEN..MAX_LEN && pin.all { it in '0'..'9' }

    fun newSalt(): ByteArray = ByteArray(16).also { SecureRandom().nextBytes(it) }

    fun hash(pin: String, salt: ByteArray): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_BITS)).encoded

    fun matches(pin: String, salt: ByteArray, expected: ByteArray): Boolean = MessageDigest.isEqual(hash(pin, salt), expected)

    fun penaltyMs(fails: Int): Long {
        if (fails < FREE_TRIES) return 0L
        val steps = (fails - FREE_TRIES).coerceAtMost(10)
        return (BASE_WAIT_MS shl steps).coerceAtMost(MAX_WAIT_MS)
    }

    fun restarted(since: Long, now: Long): Boolean = since < 0L || now < since

    fun remainingMs(penalty: Long, since: Long, now: Long): Long =
        if (restarted(since, now)) penalty else (penalty - (now - since)).coerceAtLeast(0L)

    fun blocksCapture(choice: Boolean?, lockOn: Boolean): Boolean = choice ?: lockOn

    fun secureWindow(locked: Boolean, blocked: Boolean): Boolean = locked || blocked

    fun needsPin(allow: Boolean, lockOn: Boolean): Boolean = allow && lockOn

    fun delayFor(chosenMs: Long, forCode: Boolean): Long = if (forCode) maxOf(chosenMs, CODE_GRACE_MS) else chosenMs

    fun expired(leftMs: Long, nowMs: Long, delayMs: Long): Boolean = leftMs > 0L && nowMs - leftMs >= delayMs

    fun toHex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(java.util.Locale.ROOT, it) }

    fun fromHex(text: String): ByteArray? {
        if (text.length % 2 != 0) return null
        return try {
            ByteArray(text.length / 2) { text.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
        } catch (e: NumberFormatException) {
            null
        }
    }
}
