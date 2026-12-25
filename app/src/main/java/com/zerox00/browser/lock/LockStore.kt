package com.zerox00.browser.lock

import android.content.Context

class LockStore(context: Context) {
    enum class Result { OK, WRONG, WAIT }

    private val prefs = context.applicationContext.getSharedPreferences("zerox_lock", Context.MODE_PRIVATE)

    fun enabled(): Boolean = prefs.contains(HASH) && prefs.contains(SALT)

    fun pinLength(): Int? = prefs.getInt(LENGTH, 0).takeIf { it in LockOps.MIN_LEN..LockOps.MAX_LEN }

    fun delayMs(): Long = prefs.getLong(DELAY, 0L).takeIf { it in LockOps.DELAYS_MS } ?: 0L

    fun setDelay(value: Long) {
        prefs.edit().putLong(DELAY, value).apply()
    }

    fun captureBlocked(): Boolean =
        LockOps.blocksCapture(if (prefs.contains(BLOCK)) prefs.getBoolean(BLOCK, true) else null, enabled())

    fun setCaptureBlocked(value: Boolean) {
        prefs.edit().putBoolean(BLOCK, value).commit()
    }

    fun setPin(pin: String): Boolean {
        if (!LockOps.validPin(pin)) return false
        if (!enabled()) prefs.edit().remove(BLOCK).commit()
        val salt = LockOps.newSalt()
        return prefs.edit().putString(SALT, LockOps.toHex(salt)).putString(HASH, LockOps.toHex(LockOps.hash(pin, salt)))
            .putInt(LENGTH, pin.length).putInt(FAILS, 0).remove(SINCE).commit()
    }

    fun clear() {
        val editor = prefs.edit().remove(SALT).remove(HASH).remove(FAILS).remove(SINCE).remove(DELAY).remove(LENGTH)
        editor.apply()
    }

    fun waitMs(now: Long): Long {
        val penalty = LockOps.penaltyMs(prefs.getInt(FAILS, 0))
        if (penalty == 0L) return 0L
        val since = prefs.getLong(SINCE, -1L)
        if (LockOps.restarted(since, now)) prefs.edit().putLong(SINCE, now).commit()
        return LockOps.remainingMs(penalty, since, now)
    }

    fun verify(pin: String, now: Long): Result {
        if (waitMs(now) > 0L) return Result.WAIT
        val salt = LockOps.fromHex(prefs.getString(SALT, "").orEmpty())
        val hash = LockOps.fromHex(prefs.getString(HASH, "").orEmpty())
        if (salt == null || hash == null) return Result.WRONG
        val fails = prefs.getInt(FAILS, 0) + 1
        prefs.edit().putInt(FAILS, fails).putLong(SINCE, now).commit()
        if (LockOps.matches(pin, salt, hash)) {
            prefs.edit().putInt(LENGTH, pin.length).putInt(FAILS, 0).remove(SINCE).apply()
            return Result.OK
        }
        return Result.WRONG
    }

    private companion object {
        const val LENGTH = "length"
        const val SALT = "salt"
        const val HASH = "hash"
        const val FAILS = "fails"
        const val SINCE = "since"
        const val DELAY = "delay"
        const val BLOCK = "block_capture"
    }
}
