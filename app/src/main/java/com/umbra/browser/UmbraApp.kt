package com.umbra.browser

import android.app.Application
import android.os.LocaleList
import com.umbra.browser.designsystem.theme.UiLocale
import com.umbra.browser.downloads.DownloadStore
import com.umbra.browser.lock.LockGate
import com.umbra.browser.web.AdapterUpdater
import com.umbra.browser.web.ProxyApply
import com.umbra.browser.web.VpnGuard
import com.umbra.browser.web.WebPool

class UmbraApp : Application() {
    override fun onCreate() {
        super.onCreate()
        UiLocale.pin(LocaleList.getDefault().toLanguageTags())
        VpnGuard.load(this)
        ProxyApply.restore(this)
        DownloadStore(this).settleStale()
        LockGate.init(this)
        AdapterUpdater.start(this, BuildConfig.ADAPTERS_URL, BuildConfig.ADAPTERS_KEY)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_UI_HIDDEN) WebPool.drop()
    }
}
