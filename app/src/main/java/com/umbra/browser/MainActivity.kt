package com.umbra.browser

import android.content.ComponentCallbacks2
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.umbra.browser.designsystem.theme.UmbraTheme
import com.umbra.browser.lock.LockGate
import com.umbra.browser.lock.LockGuard
import com.umbra.browser.web.WebPool

class MainActivity : ComponentActivity() {
    private var tabRequest by mutableStateOf<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tabRequest = tabOf(intent)
        edgeToEdge(ThemeChoice.darkNow(this))
        LockGate.secure(this)
        setContent {
            val dark = ThemeChoice.mode.dark(isSystemInDarkTheme())
            var chrome by remember { mutableStateOf(false to false) }
            val bars = BarStyle.of(dark, chrome.first, chrome.second)
            ApplyBars(bars.statusDark, bars.navDark)
            UmbraTheme(dark) {
                LockGuard { AppRoot(tabRequest, { tabRequest = null }) { home, dock -> chrome = home to dock } }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        tabRequest = tabOf(intent)
    }

    private fun tabOf(intent: Intent): Int? = intent.getIntExtra(EXTRA_TAB, -1).takeIf { it in AppTab.entries.indices }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) WebPool.drop()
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
        WebPool.warmLater(applicationContext)
    }

    companion object {
        const val EXTRA_TAB = "tab"
    }
}
