package com.umbra.browser.sites

import android.content.Context
import com.umbra.browser.R

fun Site.label(context: Context): String {
    if (name.isNotBlank()) return name
    val res = builtinNameRes(key) ?: return id
    return context.getString(res)
}

fun knownSiteName(context: Context, url: String): String? {
    val host = PageName.bareHost(url) ?: return null
    return SiteDefaults.all()
        .firstOrNull { it.key != "test" && it.key != "check" && PageName.bareHost(it.url) == host }
        ?.label(context)
}

private fun builtinNameRes(key: String): Int? = when (key) {
    "test" -> R.string.site_test
    "check" -> R.string.site_check
    "instagram" -> R.string.site_instagram
    "messenger" -> R.string.site_messenger
    "telegram" -> R.string.site_telegram
    "whatsapp" -> R.string.site_whatsapp
    "discord" -> R.string.site_discord
    "x" -> R.string.site_x
    "snapchat" -> R.string.site_snapchat
    "tiktok" -> R.string.site_tiktok
    "reddit" -> R.string.site_reddit
    "slack" -> R.string.site_slack
    "linkedin" -> R.string.site_linkedin
    else -> null
}
