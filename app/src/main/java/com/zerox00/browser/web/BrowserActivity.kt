package com.zerox00.browser.web

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.ui.platform.ComposeView
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zerox00.browser.AppTab
import com.zerox00.browser.MainActivity
import com.zerox00.browser.R
import com.zerox00.browser.applyTransitionStyle
import com.zerox00.browser.ApplyBars
import com.zerox00.browser.ThemeChoice
import com.zerox00.browser.edgeToEdge
import com.zerox00.browser.designsystem.theme.ZeroTheme
import com.zerox00.browser.lock.LockGate
import com.zerox00.browser.lock.LockGuard
import com.zerox00.browser.lock.LockedActivity
import com.zerox00.browser.sites.Site
import com.zerox00.browser.sites.SiteDefaults
import com.zerox00.browser.sites.SiteStore
import com.zerox00.browser.sound.SoundStore

class BrowserActivity : LockedActivity() {
    private class Tab(val site: Site, val slot: Int, val controller: BrowserController, val chrome: PageChrome, val url: String?)

    private val files = FilePicker(this)
    private val downloads = Downloads(this)
    private val fullscreen = Fullscreen(this)
    private val tabs = LinkedHashMap<String, Tab>()
    private var active by mutableStateOf<Tab?>(null)
    private val slots by lazy { AccountSlots(this) }
    private var resumed = false
    private val watch = VpnWatch(this) { active?.controller?.pageUrl }
    private val cover: () -> Unit = { onCovered() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        edgeToEdge(ThemeChoice.darkNow(this))
        LockGate.secure(this)
        applyTransitionStyle(R.style.Transitions_Browser)
        val site = resolveSite() ?: return finish()
        watch.start()
        LockGate.covers += cover
        OpenSites.bind(this) { id, slot -> close(accountKey(id, slot)) }
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    val tab = active ?: return hoodBack { exit() }
                    if (!tab.controller.goBack()) hoodBack { leave(tab) }
                }
            },
        )
        open(site)
        if (savedInstanceState == null) addHoodCrossing()
        setContent {
            val dark = ThemeChoice.mode.dark(isSystemInDarkTheme())
            ApplyBars(dark)
            LaunchedEffect(LockGate.locked, active) {
                active?.controller?.cover(LockGate.locked)
                if (!LockGate.locked) downloads.resume()
            }
            ZeroTheme(dark) {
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
        GhostRotate.check(applicationContext) { if (!isFinishing && !isDestroyed) openNow(site) }
    }

    private fun openNow(site: Site) {
        VpnCut.reason = null
        val slot = slots.current(site.key)
        val key = keyOf(site, slot)
        tabs[key]?.let { return show(it) }
        OpenSites.add(site.id, slot)
        val chrome = PageChrome(this, fullscreen, files.client())
        chrome.downloads = downloads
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

    private fun snapshot() {
        val tab = active ?: return
        if (!LockGate.locked) tab.controller.snapshot(keyOf(tab.site, tab.slot))
    }

    private fun show(tab: Tab) {
        val previous = active
        if (previous === tab) return
        if (resumed) snapshot()
        if (resumed) previous?.controller?.pause()
        slots.choose(tab.site.key, tab.slot)
        OpenSites.show(tab.site.id, tab.slot)
        previous?.chrome?.closePopup()
        active = tab
        VpnCut.lastSite = tab.site.id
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
        OpenSites.forget(tab.site.id, tab.slot)
        if (active === tab) active = null
    }

    private fun close(key: String) {
        val tab = remove(key) ?: return
        OpenSites.forget(tab.site.id, tab.slot)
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

    private var leaving = false

    private fun hoodBack(then: () -> Unit) {
        if (leaving) return
        leaving = true
        val view = ComposeView(this)
        view.setContent {
            HoodCrossing(reverse = true) {
                leaving = false
                then()
                view.postDelayed({ (view.parent as? ViewGroup)?.removeView(view) }, 100L)
            }
        }
        addContentView(view, ViewGroup.LayoutParams(-1, -1))
    }

    private fun leave(tab: Tab) {
        if (Notifier.enabled(this)) return goHome()
        close(keyOf(tab.site, tab.slot))
    }

    private fun goHome() {
        snapshot()
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT))
    }

    private fun openList() {
        snapshot()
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
        return SiteStore(applicationContext).find(id)?.also { chooseRequestedSlot(it) }
    }

    private fun chooseRequestedSlot(site: Site) {
        val requested = intent.getIntExtra(EXTRA_SLOT, -1)
        if (requested >= 0) slots.choose(site.key, requested)
        intent.removeExtra(EXTRA_SLOT)
    }

    override fun onCovered() {
        fullscreen.exit()
        tabs.values.forEach {
            it.chrome.close()
            it.controller.cover(true)
        }
        super.onCovered()
    }

    override fun onResume() {
        super.onResume()
        applyTransitionStyle(R.style.Transitions_Browser)
        resumed = true
        KeepAlive.end(this)
        active?.controller?.resume()
    }

    override fun onPause() {
        snapshot()
        active?.chrome?.leaving()
        active?.controller?.pause()
        resumed = false
        super.onPause()
    }

    override fun onDestroy() {
        OpenSites.unbind(this)
        watch.stop()
        LockGate.covers -= cover
        tabs.keys.toList().forEach { remove(it) }
        active = null
        super.onDestroy()
    }

    companion object {
        private const val EXTRA_SITE = "site"
        private const val EXTRA_URL = "url"

        private const val EXTRA_SLOT = "slot"

        fun intent(context: Context, siteId: String, url: String? = null, slot: Int = -1): Intent =
            Intent(context, BrowserActivity::class.java).putExtra(EXTRA_SITE, siteId).putExtra(EXTRA_URL, url)
                .putExtra(EXTRA_SLOT, slot)
                .setData(Uri.parse("zerox://site/" + Uri.encode(siteId) + if (slot > 0) "?slot=$slot" else ""))
    }
}

private fun ComponentActivity.addHoodCrossing() {
    window.decorView.post {
        addContentView(ComposeView(this).apply { setContent { HoodCrossing() } }, ViewGroup.LayoutParams(-1, -1))
    }
}
