package com.zerox00.browser

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.zerox00.browser.sites.Site
import com.zerox00.browser.web.AccountSlots
import com.zerox00.browser.web.OpenSites

internal data class AccountLabel(val slot: Int, val open: Boolean) {
    companion object {
        fun of(current: Int, open: List<Int>): AccountLabel {
            val slot = if (open.isEmpty() || current in open) current else open.first()
            return AccountLabel(slot, open.isNotEmpty())
        }
    }
}

@Composable
internal fun accountOf(site: Site): AccountLabel {
    val context = LocalContext.current.applicationContext
    val slots = remember(context) { AccountSlots(context) }
    return AccountLabel.of(slots.current(site.key), OpenSites.slotsOf(site.id))
}
