package com.umbra.browser.web

import android.content.Context
import android.os.SystemClock
import java.net.NetworkInterface
import java.net.SocketException

object VpnGuard {
    private val NAMES = Regex("(tun|ppp|wg)\\d*")
    private const val FRESH_MS = 1000L

    @Volatile var enabled = false
        private set
    @Volatile private var seen = false
    @Volatile private var checked = 0L

    fun load(context: Context) {
        enabled = prefs(context).getBoolean("on", true)
    }

    fun set(context: Context, on: Boolean) {
        enabled = on
        prefs(context).edit().putBoolean("on", on).apply()
    }

    fun blocks(): Boolean = enabled && !connected()

    fun isVpn(name: String): Boolean = NAMES.matches(name)

    private fun connected(): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (now - checked > FRESH_MS) {
            seen = scan()
            checked = now
        }
        return seen
    }

    private fun scan(): Boolean = try {
        NetworkInterface.getNetworkInterfaces()?.toList().orEmpty().any { it.isUp && isVpn(it.name) }
    } catch (e: SocketException) {
        false
    }

    private fun prefs(context: Context) = context.getSharedPreferences("vpn", Context.MODE_PRIVATE)
}
