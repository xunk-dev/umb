package com.zerox00.browser

import android.content.Context
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.ghost.GhostStore
import com.zerox00.browser.lock.LockStore
import com.zerox00.browser.web.ProxyRoute
import com.zerox00.browser.web.ProxyStore
import com.zerox00.browser.web.ProxyUrl
import com.zerox00.browser.web.VpnGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class SecurityCell(val icon: AppIcon, val title: Int, val on: Boolean, val detail: String? = null, val offAction: Boolean = false)
class SecurityState(
    val vpn: Boolean,
    val proxy: Boolean,
    val ghost: Boolean,
    val lock: Boolean,
    vpnNote: String?,
    proxyNote: String?,
) {
    val total = 4
    val active = listOf(vpn, proxy, ghost, lock).count { it }
    val cells = listOf(
        SecurityCell(AppIcon.SHIELD, R.string.vpn_title, vpn, vpnNote),
        SecurityCell(AppIcon.GLOBE, R.string.proxy_title, proxy, proxyNote),
        SecurityCell(AppIcon.GHOST, R.string.ghost_title, ghost),
        SecurityCell(AppIcon.LOCK, R.string.lock_card_title, lock, offAction = true),
    )

    companion object {
        fun read(context: Context): SecurityState {
            val proxy = ProxyStore(context)
            val active = proxy.on && ProxyRoute.active()
            val guarded = VpnGuard.enabled && (!VpnGuard.blocks() || active)
            val kind = ProxyUrl.split(proxy.url)?.scheme?.uppercase()
            return SecurityState(
                vpn = guarded,
                proxy = active,
                ghost = GhostStore(context).load().on,
                lock = LockStore(context).enabled(),
                vpnNote = if (VpnGuard.enabled && !guarded) context.getString(R.string.state_vpn_missing) else null,
                proxyNote = when {
                    active -> kind
                    proxy.on -> context.getString(R.string.state_not_applied)
                    else -> null
                },
            )
        }
    }
}

@Composable
internal fun liveSecurityState(context: Context): SecurityState {
    var state by remember { mutableStateOf(SecurityState.read(context)) }
    val view = LocalView.current
    LaunchedEffect(view) {
        while (true) {
            delay(REFRESH_MS)
            if (view.windowVisibility == View.VISIBLE) state = withContext(Dispatchers.IO) { SecurityState.read(context) }
        }
    }
    return state
}

private const val REFRESH_MS = 1000L
