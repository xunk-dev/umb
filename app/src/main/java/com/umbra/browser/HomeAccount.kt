package com.umbra.browser

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.umbra.browser.sites.Site
import com.umbra.browser.web.AccountSlots
import com.umbra.browser.web.OpenSites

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

@Composable
internal fun accountText(site: Site): String = stringResource(R.string.accounts_slot, accountOf(site).slot + 1)
