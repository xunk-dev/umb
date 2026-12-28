package com.zerox00.browser.web

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.SystemClock

object VpnGuard {
    private const val FRESH_MS = 1000L

    @Volatile var enabled = false
        private set
    @Volatile private var seen = false
    @Volatile private var checked = 0L
    @Volatile private var network: ConnectivityManager? = null

    fun load(context: Context) {
        network = context.applicationContext.getSystemService(ConnectivityManager::class.java)
        enabled = prefs(context).getBoolean("on", true)
    }

    fun set(context: Context, on: Boolean) {
        enabled = on
        prefs(context).edit().putBoolean("on", on).apply()
    }

    fun blocks(): Boolean = enabled && !connected()

    private fun connected(): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (now - checked > FRESH_MS) {
            seen = scan()
            checked = now
        }
        return seen
    }

    private fun scan(): Boolean = try {
        val manager = network
        val current = manager?.activeNetwork
        current != null && manager.getNetworkCapabilities(current)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
    } catch (e: SecurityException) {
        false
    }

    private fun prefs(context: Context) = context.getSharedPreferences("vpn", Context.MODE_PRIVATE)
}
