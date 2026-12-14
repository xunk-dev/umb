package com.umbra.browser.lock

import android.content.Context

class LockStore(context: Context) {
    enum class Result { OK, WRONG, WAIT }

    private val prefs = context.applicationContext.getSharedPreferences("umbra_lock", Context.MODE_PRIVATE)

    fun enabled(): Boolean = prefs.contains(HASH) && prefs.contains(SALT)

    fun delayMs(): Long = prefs.getLong(DELAY, 0L).takeIf { it in LockOps.DELAYS_MS } ?: 0L

    fun setDelay(value: Long) {
        prefs.edit().putLong(DELAY, value).apply()
    }

    fun setPin(pin: String): Boolean {
        if (!LockOps.validPin(pin)) return false
        val salt = LockOps.newSalt()
        return prefs.edit().putString(SALT, LockOps.toHex(salt)).putString(HASH, LockOps.toHex(LockOps.hash(pin, salt)))
            .putInt(FAILS, 0).putLong(UNTIL, 0L).commit()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    fun waitMs(now: Long): Long = LockOps.remainingMs(prefs.getLong(UNTIL, 0L), now)

    fun verify(pin: String, now: Long): Result {
        if (waitMs(now) > 0L) return Result.WAIT
        val salt = LockOps.fromHex(prefs.getString(SALT, "").orEmpty())
        val hash = LockOps.fromHex(prefs.getString(HASH, "").orEmpty())
        if (salt == null || hash == null) return Result.WRONG
        if (LockOps.matches(pin, salt, hash)) {
            prefs.edit().putInt(FAILS, 0).putLong(UNTIL, 0L).apply()
            return Result.OK
        }
        val fails = prefs.getInt(FAILS, 0) + 1
        prefs.edit().putInt(FAILS, fails).putLong(UNTIL, now + LockOps.penaltyMs(fails)).commit()
        return Result.WRONG
    }

    private companion object {
        const val SALT = "salt"
        const val HASH = "hash"
        const val FAILS = "fails"
        const val UNTIL = "until"
        const val DELAY = "delay"
    }
}
