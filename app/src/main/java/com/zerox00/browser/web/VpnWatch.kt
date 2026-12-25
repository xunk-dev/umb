package com.zerox00.browser.web

import android.widget.Toast
import android.app.Activity
import android.os.Handler
import android.os.Looper
import com.zerox00.browser.R

internal class VpnWatch(private val activity: Activity, private val pageUrl: () -> String?) {
    private val handler = Handler(Looper.getMainLooper())
    private var wasOpen = false
    private val tick = object : Runnable {
        override fun run() {
            val blocked = ProxyRoute.blocking()
            if (blocked && wasOpen) {
                val reason = if (ProxyRoute.wanted()) R.string.proxy_cut else R.string.vpn_cut
                VpnCut.reason = reason
                VpnCut.lastUrl = pageUrl()
                Toast.makeText(activity.applicationContext, reason, Toast.LENGTH_LONG).show()
                activity.finish()
                return
            }
            if (!blocked) wasOpen = true
            handler.postDelayed(this, 1000L)
        }
    }

    fun start() {
        handler.post(tick)
    }

    fun stop() {
        handler.removeCallbacks(tick)
    }
}
