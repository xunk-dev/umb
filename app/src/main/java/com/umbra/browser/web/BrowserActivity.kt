package com.umbra.browser.web

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.umbra.browser.AppTab
import com.umbra.browser.MainActivity
import com.umbra.browser.ApplyBars
import com.umbra.browser.ThemeChoice
import com.umbra.browser.edgeToEdge
import com.umbra.browser.designsystem.theme.UmbraTheme
import com.umbra.browser.lock.LockGate
import com.umbra.browser.lock.LockGuard
import com.umbra.browser.sites.Site
import com.umbra.browser.sites.SiteDefaults
import com.umbra.browser.sites.SiteStore
import com.umbra.browser.sound.SoundStore

class BrowserActivity : ComponentActivity() {
    private class Tab(val site: Site, val slot: Int, val controller: BrowserController, val chrome: PageChrome, val url: String?)

    private val files = FilePicker(this)
    private val downloads = Downloads(this)
    private val fullscreen = Fullscreen(this)
    private val tabs = LinkedHashMap<String, Tab>()
    private var active by mutableStateOf<Tab?>(null)
    private val slots by lazy { AccountSlots(this) }
    private var resumed = false
    private val watch = VpnWatch(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        edgeToEdge(ThemeChoice.darkNow(this))
        LockGate.secure(this)
        val site = resolveSite() ?: return finish()
        watch.start()
        OpenSites.bind(this) { id, slot -> close(accountKey(id, slot)) }
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    val tab = active ?: return exit()
                    if (!tab.controller.goBack()) leave(tab)
                }
            },
        )
        open(site)
        setContent {
            val dark = ThemeChoice.mode.dark(isSystemInDarkTheme())
            ApplyBars(dark)
            UmbraTheme(dark) {
                LockGuard {
                    active?.let { tab ->
                        key(tab) {
                            BrowserScreen(tab.controller, tab.site, tab.url, tab.chrome.progress, ::switchTo, ::goHome, ::openList) { fresh ->
                                accountChanged(tab.site, fresh)
                            }
                        }
                    }
                }
            }
        }
    }

    override fun recreate() {
        LockGate.recreating()
        super.recreate()
    }

    private fun open(site: Site) {
        GhostRotate.check(applicationContext)
        val slot = slots.current(site.key)
        val key = keyOf(site, slot)
        tabs[key]?.let { return show(it) }
        OpenSites.add(site.id, slot)
        val chrome = PageChrome(this, fullscreen, files.client())
        val controller = BrowserController(
            this,
            SoundStore(applicationContext),
            chooser = files,
            downloads = downloads,
            fullscreen = fullscreen,
            chrome = chrome,
            closer = { close(key) },
        )
        val tab = Tab(site, slot, controller, chrome, startUrl(site))
        tabs[key] = tab
        show(tab)
    }

    private fun show(tab: Tab) {
        val previous = active
        if (previous === tab) return
        if (resumed) previous?.controller?.pause()
        slots.choose(tab.site.key, tab.slot)
        OpenSites.show(tab.site.id, tab.slot)
        active = tab
        if (resumed) tab.controller.resume()
    }

    private fun keyOf(site: Site, slot: Int): String = accountKey(site.id, slot)

    private fun tabOf(site: Site): Tab? = tabs[keyOf(site, slots.current(site.key))]

    private fun switchTo(id: String) {
        val tab = tabs.values.firstOrNull { it.site.id == id } ?: return
        show(tabOf(tab.site) ?: tab)
    }

    private fun accountChanged(site: Site, fresh: Boolean) {
        intent.removeExtra(EXTRA_URL)
        if (fresh) discard(keyOf(site, slots.current(site.key)))
        open(site)
    }

    private fun discard(key: String) {
        val tab = remove(key) ?: return
        if (active === tab) active = null
    }

    private fun close(key: String) {
        val tab = remove(key) ?: return
        if (active !== tab) return
        val next = tabs.values.lastOrNull()
        active = next
        if (next == null) return exit()
        slots.choose(next.site.key, next.slot)
        OpenSites.show(next.site.id, next.slot)
        if (resumed) next.controller.resume()
    }

    private fun remove(key: String): Tab? {
        val tab = tabs.remove(key) ?: return null
        OpenSites.remove(tab.site.id, tab.slot)
        tab.controller.destroy()
        return tab
    }

    private fun leave(tab: Tab) {
        if (Notifier.enabled(this)) return goHome()
        close(keyOf(tab.site, tab.slot))
    }

    private fun goHome() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT))
    }

    private fun openList() {
        val intent = Intent(this, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_TAB, AppTab.OPEN.ordinal)
            .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        startActivity(intent)
    }

    private fun exit() {
        if (isTaskRoot) startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val target = resolveSite() ?: return if (tabs.isEmpty()) finish() else Unit
        val existing = tabOf(target) ?: return open(target)
        if (existing.site != target) {
            tabs.filterValues { it.site.id == target.id }.keys.toList().forEach { discard(it) }
            return open(target)
        }
        show(existing)
        val url = startUrl(target) ?: return
        existing.controller.create(target).loadUrl(url, GhostWeb.headers(this, target.key))
    }

    private fun startUrl(site: Site): String? =
        intent.getStringExtra(EXTRA_URL)?.takeIf { LinkRoute.allowedFor(site, it) }

    private fun resolveSite(): Site? {
        val id = intent.getStringExtra(EXTRA_SITE).orEmpty()
        if (id.isEmpty()) return SiteDefaults.all().first()
        return SiteStore(applicationContext).find(id)
    }

    override fun onStart() {
        super.onStart()
        LockGate.started(this)
    }

    override fun onStop() {
        LockGate.stopped()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        resumed = true
        active?.controller?.resume()
    }

    override fun onPause() {
        active?.controller?.pause()
        resumed = false
        super.onPause()
    }

    override fun onDestroy() {
        OpenSites.unbind(this)
        watch.stop()
        tabs.keys.toList().forEach { remove(it) }
        active = null
        super.onDestroy()
    }

    companion object {
        private const val EXTRA_SITE = "site"
        private const val EXTRA_URL = "url"

        fun intent(context: Context, siteId: String, url: String? = null): Intent =
            Intent(context, BrowserActivity::class.java).putExtra(EXTRA_SITE, siteId).putExtra(EXTRA_URL, url)
                .setData(Uri.parse("umbra://site/" + Uri.encode(siteId)))
    }
}
