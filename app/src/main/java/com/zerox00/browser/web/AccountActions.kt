package com.zerox00.browser.web

import android.content.Context
import android.widget.Toast
import com.zerox00.browser.R
import com.zerox00.browser.ghost.GhostStore
import com.zerox00.browser.sites.Site

internal class AccountActions(private val context: Context, private val site: Site, private val changed: (Boolean) -> Unit) {
    private val slots = AccountSlots(context)

    fun current(): Int = slots.current(site.key)

    fun rotationClears(): Boolean {
        val store = GhostStore(context)
        return store.load().on && store.rotateDays() > 0 && store.rotateClears()
    }

    fun switchTo(slot: Int) {
        if (slot == current()) return
        if (!slots.choose(site.key, slot)) return say(R.string.accounts_unsupported)
        changed(false)
    }

    fun paste(slot: Int, text: String) {
        val host = SiteFamily.hostOf(site.url)
        val cookies = CookieParse.parse(text, host, System.currentTimeMillis() / 1000)
        val jar = SiteProfile.jarFor(context, site.key, slot) ?: return say(R.string.accounts_unsupported)
        if (cookies.isEmpty()) return say(R.string.accounts_none_valid)
        val shared = SiteProfile.sharedJar(context, site.key, slot)
        CookieImport.replace(jar, shared, host, cookies) { accepted ->
            slots.choose(site.key, slot)
            Toast.makeText(context, context.getString(R.string.accounts_imported, accepted), Toast.LENGTH_LONG).show()
            changed(true)
        }
    }

    private fun say(message: Int) {
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }
}
