package com.umbra.browser.web

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.umbra.browser.R
import com.umbra.browser.sites.Site

internal object Notifier {
    private const val CHANNEL = "sites"
    private const val PREFS = "umbra_notify"
    private const val KEY = "enabled"

    fun allowed(context: Context): Boolean = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

    fun enabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false) && allowed(context)

    fun setEnabled(context: Context, value: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, value).apply()
    }

    fun show(context: Context, site: Site, notice: PageNotice) {
        if (!enabled(context)) return
        val manager = NotificationManagerCompat.from(context)
        val channel = NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_DEFAULT)
            .setName(context.getString(R.string.notify_title))
            .build()
        manager.createNotificationChannel(channel)
        val open = BrowserActivity.intent(context, site.id)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val built = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.notification_accent))
            .setContentTitle(notice.title.ifEmpty { site.name })
            .setContentText(notice.body)
            .setContentIntent(PendingIntent.getActivity(context, site.id.hashCode(), open, flags))
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .build()
        try {
            manager.notify(site.id.hashCode(), built)
        } catch (e: SecurityException) {
            return
        }
    }

    fun clear(context: Context, siteId: String?) {
        if (siteId != null) NotificationManagerCompat.from(context).cancel(siteId.hashCode())
    }
}
