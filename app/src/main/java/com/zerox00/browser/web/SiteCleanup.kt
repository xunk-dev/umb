package com.zerox00.browser.web

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebStorage
import androidx.webkit.ProfileStore
import com.zerox00.browser.PinStore
import com.zerox00.browser.ghost.GhostStore
import com.zerox00.browser.replay.ReplayStore
import com.zerox00.browser.sites.Site

internal object SiteCleanup {
    fun run(context: Context, site: Site, remaining: List<Site>) {
        val slots = 0 until AccountSlots.COUNT
        slots.forEach { OpenSites.close(site.id, it) }
        slots.forEach { Notifier.clear(context, site.id, it) }
        if (remaining.none { it.key == site.key }) {
            clearProfiles(site.key)
            AccountSlots(context).reset(site.key)
            GhostStore(context).chooseForSite(site.key, "")
        }
        clearShared(context, site, remaining)
        val pins = PinStore(context)
        pins.save(pins.load() - slots.map { accountKey(site.id, it) }.toSet())
    }

    fun clearProfiles(key: String) {
        if (!SiteProfile.supported()) return
        val store = ProfileStore.getInstance()
        val known = store.allProfileNames
        (0 until AccountSlots.COUNT)
            .map { SiteProfile.nameOf(AccountSlots.profileKey(key, it)) }
            .filter { it in known }
            .forEach { name ->
                store.getProfile(name)?.let {
                    it.cookieManager.removeAllCookies(null)
                    it.webStorage.deleteAllData()
                }
            }
    }

    private fun clearShared(context: Context, site: Site, remaining: List<Site>) {
        val host = SiteFamily.hostOf(site.url)
        val kept = remaining.flatMap { SiteFamily.bases(SiteFamily.hostOf(it.url), it.key) }.toSet()
        val gone = SiteFamily.bases(host, site.key) - kept
        if (SiteFamily.baseOf(host) in gone) {
            CookieImport.expireSite(CookieManager.getInstance(), host)
            WebStorage.getInstance().deleteOrigin("https://$host")
            val macros = ReplayStore(context)
            macros.list(SiteFamily.baseOf(host)).forEach { macros.delete(it.id) }
        }
        gone.forEach { CookieImport.expireSite(CookieManager.getInstance(), it) }
        CookieManager.getInstance().flush()
    }
}
