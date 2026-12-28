package com.zerox00.browser.web

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.zerox00.browser.R

class KeepAlive : Service() {
    private val ui = Handler(Looper.getMainLooper())
    private val expire = Runnable { stopSelf() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        runCatching { raise() }.onFailure { stopSelf() }
        up = true
        ui.removeCallbacks(expire)
        if (wanted) ui.postDelayed(expire, LIMIT_MS) else stopSelf()
        return START_NOT_STICKY
    }

    private fun raise() {
        val channel = NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_LOW)
            .setName(getString(R.string.web_waiting)).build()
        NotificationManagerCompat.from(this).createNotificationChannel(channel)
        val notice = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_popup_sync)
            .setContentTitle(getString(R.string.web_waiting))
            .setOngoing(true)
            .build()
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE else 0
        ServiceCompat.startForeground(this, NOTICE_ID, notice, type)
    }

    override fun onDestroy() {
        ui.removeCallbacks(expire)
        up = false
    }

    override fun onTimeout(startId: Int) {
        stopSelf()
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        stopSelf()
    }

    companion object {
        private const val CHANNEL = "waiting"
        private const val NOTICE_ID = 7002
        private const val LIMIT_MS = 170_000L
        private var wanted = false
        private var up = false

        fun begin(context: Context) {
            wanted = true
            runCatching { ContextCompat.startForegroundService(context, Intent(context, KeepAlive::class.java)) }
        }

        fun end(context: Context) {
            wanted = false
            if (up) context.stopService(Intent(context, KeepAlive::class.java))
        }
    }
}
