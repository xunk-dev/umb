package com.zerox00.browser

import android.app.Application
import android.os.LocaleList
import com.zerox00.browser.web.PageTrace
import com.zerox00.browser.designsystem.theme.UiLocale
import com.zerox00.browser.downloads.DownloadStore
import com.zerox00.browser.lock.LockGate
import com.zerox00.browser.web.AdapterUpdater
import com.zerox00.browser.web.OldSharedData
import com.zerox00.browser.web.OpenSites
import com.zerox00.browser.web.PageShots
import com.zerox00.browser.web.ProxyApply
import com.zerox00.browser.web.VpnGuard
import com.zerox00.browser.web.WebPool

class ZeroApp : Application() {
    override fun onCreate() {
        super.onCreate()
        UiLocale.pin(LocaleList.getDefault().toLanguageTags())
        PageTrace.load(this)
        VpnGuard.load(this)
        ProxyApply.restore(this)
        DownloadStore(this).settleStale()
        LockGate.init(this)
        val open = getSharedPreferences("open_accounts", MODE_PRIVATE)
        OpenSites.restore(open.getString("keys", "").orEmpty()) {
            open.edit().putString("keys", it).apply()
            PageShots.prune(this, it.split("\n"))
        }
        OldSharedData.clearOnce(this)
        AdapterUpdater.start(this, BuildConfig.ADAPTERS_URL, BuildConfig.ADAPTERS_KEY)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_UI_HIDDEN) WebPool.drop()
    }
}
