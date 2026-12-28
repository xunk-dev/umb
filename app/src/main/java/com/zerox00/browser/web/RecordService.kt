package com.zerox00.browser.web

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.zerox00.browser.R

class RecordService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val channel = NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_LOW)
            .setName(getString(R.string.record_group)).build()
        NotificationManagerCompat.from(this).createNotificationChannel(channel)
        val notice = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(getString(R.string.record_running))
            .setOngoing(true)
            .build()
        val type = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0
        runCatching { ServiceCompat.startForeground(this, 7001, notice, type) }.onFailure { stopSelf() }
        up = true
        if (active == 0) stopSelf()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        up = false
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        stopSelf()
    }

    companion object {
        private const val CHANNEL = "recording"
        private var active = 0
        private var up = false

        @Synchronized
        fun begin(context: Context) {
            active++
            runCatching { ContextCompat.startForegroundService(context, Intent(context, RecordService::class.java)) }
        }

        @Synchronized
        fun end(context: Context) {
            active = (active - 1).coerceAtLeast(0)
            if (active == 0 && up) context.stopService(Intent(context, RecordService::class.java))
        }
    }
}
