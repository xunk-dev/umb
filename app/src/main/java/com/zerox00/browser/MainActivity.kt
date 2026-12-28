package com.zerox00.browser

import android.view.MotionEvent
import androidx.compose.ui.geometry.Offset
import android.content.ComponentCallbacks2
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.zerox00.browser.designsystem.theme.ZeroTheme
import com.zerox00.browser.lock.LockGate
import com.zerox00.browser.lock.LockGuard
import com.zerox00.browser.lock.LockedActivity
import com.zerox00.browser.web.WebPool

class MainActivity : LockedActivity() {
    private var tabRequest by mutableStateOf<Int?>(null)

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_UP) CrossOrigin.point = Offset(event.rawX, event.rawY)
        return super.dispatchTouchEvent(event)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tabRequest = tabOf(intent)
        applyTransitionStyle(R.style.Transitions_Main)
        edgeToEdge(ThemeChoice.darkNow(this))
        LockGate.secure(this)
        setContent {
            val dark = ThemeChoice.mode.dark(isSystemInDarkTheme())
            var chrome by remember { mutableStateOf(false to false) }
            val bars = BarStyle.of(dark, chrome.first, chrome.second)
            ApplyBars(bars.statusDark, bars.navDark)
            ZeroTheme(dark) {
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

    override fun onResume() {
        super.onResume()
        applyTransitionStyle(R.style.Transitions_Main)
        WebPool.warmLater(applicationContext)
    }

    companion object {
        const val EXTRA_TAB = "tab"
    }
}
