package com.umbra.browser

import android.content.Context
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.ghost.GhostStore
import com.umbra.browser.lock.LockStore
import com.umbra.browser.web.ProxyStore
import com.umbra.browser.web.ProxyUrl
import com.umbra.browser.web.VpnGuard

class SecurityCell(val icon: AppIcon, val title: Int, val on: Boolean, val detail: String? = null, val offAction: Boolean = false)
class SecurityState(val vpn: Boolean, val proxy: Boolean, val ghost: Boolean, val lock: Boolean, proxyKind: String?) {
    val total = 4
    val active = listOf(vpn, proxy, ghost, lock).count { it }
    val cells = listOf(
        SecurityCell(AppIcon.SHIELD, R.string.vpn_title, vpn),
        SecurityCell(AppIcon.GLOBE, R.string.proxy_title, proxy, if (proxy) proxyKind else null),
        SecurityCell(AppIcon.GHOST, R.string.ghost_title, ghost),
        SecurityCell(AppIcon.LOCK, R.string.lock_card_title, lock, offAction = true),
    )

    companion object {
        fun read(context: Context): SecurityState {
            val proxy = ProxyStore(context)
            val kind = ProxyUrl.split(proxy.url)?.scheme?.uppercase()
            return SecurityState(
                vpn = VpnGuard.enabled,
                proxy = proxy.on,
                ghost = GhostStore(context).load().on,
                lock = LockStore(context).enabled(),
                proxyKind = kind,
            )
        }
    }
}
