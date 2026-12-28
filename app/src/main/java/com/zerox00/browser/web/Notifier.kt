package com.zerox00.browser.web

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
import com.zerox00.browser.R
import com.zerox00.browser.lock.LockStore
import com.zerox00.browser.sites.Site
import com.zerox00.browser.sites.label

internal object Notifier {
    private const val CHANNEL = "sites"
    private const val PREFS = "zerox_notify"
    private const val KEY = "enabled"

    fun allowed(context: Context): Boolean = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

    fun enabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false) && allowed(context)

    fun setEnabled(context: Context, value: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, value).apply()
    }

    fun show(context: Context, site: Site, slot: Int, notice: PageNotice) {
        if (!enabled(context)) return
        val manager = NotificationManagerCompat.from(context)
        val channel = NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_DEFAULT)
            .setName(context.getString(R.string.notify_title))
            .build()
        manager.createNotificationChannel(channel)
        val open = BrowserActivity.intent(context, site.id, slot = slot)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val hidden = LockStore(context).enabled()
        val label = site.label(context)
        val accountName = AccountSlots(context).name(site.key, slot) ?: context.getString(R.string.accounts_slot, slot + 1)
        val name = if (slot == 0) label else "$label · $accountName"
        val id = accountKey(site.id, slot).hashCode()
        val built = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.notification_accent))
            .setContentTitle(if (hidden) name else notice.title.ifEmpty { name })
            .setSubText(if (hidden || slot == 0) null else accountName)
            .setContentText(if (hidden) context.getString(R.string.notify_hidden) else notice.body)
            .setContentIntent(PendingIntent.getActivity(context, id, open, flags))
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .build()
        try {
            manager.notify(id, built)
        } catch (e: SecurityException) {
            return
        }
    }

    fun clear(context: Context, siteId: String?, slot: Int) {
        if (siteId != null) NotificationManagerCompat.from(context).cancel(accountKey(siteId, slot).hashCode())
    }
}
