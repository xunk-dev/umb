package com.zerox00.browser

import androidx.compose.foundation.ScrollState
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.BackHeader
import com.zerox00.browser.designsystem.components.LocalMotionPaused
import com.zerox00.browser.designsystem.theme.AppSpace
import com.zerox00.browser.proxycheck.ProxyCheckCard
enum class SettingsPage(val title: Int, val sheet: Boolean = false) {
    HOME(R.string.settings_title),
    SECURITY(R.string.sec_title),
    PIN(R.string.lock_card_title),
    THEME(R.string.theme_title, sheet = true),
    NOTIFY(R.string.notify_title),
    PROXY(R.string.proxy_title),
    GHOST(R.string.ghost_title),
    GHOST_CATALOG(R.string.ghost_catalog),
    GHOST_MANUAL(R.string.ghost_manual_title),
    GHOST_PRIVACY(R.string.ghost_privacy_title),
    GHOST_IDENTITY(R.string.ghost_identity),
    GHOST_SITES(R.string.ghost_sites),
    CHECKER(R.string.proxycheck_title),
    DOWNLOADS(R.string.downloads_title),
    DATA(R.string.settings_data_title, sheet = true),
}

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    var proxyVersion by remember { mutableIntStateOf(0) }
    var trail by rememberSaveable { mutableStateOf("") }
    val stack = trail.split(',').filter { it.isNotEmpty() }.mapNotNull { name -> SettingsPage.entries.firstOrNull { it.name == name } }
    val page = stack.lastOrNull() ?: SettingsPage.HOME
    val open: (SettingsPage) -> Unit = { trail = (stack + it).joinToString(",") { p -> p.name } }
    val back: () -> Unit = { trail = stack.dropLast(1).joinToString(",") { p -> p.name } }
    BackHandler(enabled = page != SettingsPage.HOME, onBack = back)
    val base = if (page.sheet) stack.dropLast(1).lastOrNull() ?: SettingsPage.HOME else page
    CompositionLocalProvider(LocalMotionPaused provides page.sheet) {
        SettingsFrame(base, back) {
            when (base) {
                SettingsPage.HOME -> SettingsHome(open)
                SettingsPage.SECURITY -> SecurityCenter(open)
                SettingsPage.PIN -> PinScreen(back)
                SettingsPage.PROXY -> key(proxyVersion) { ProxyCard(back) }
                SettingsPage.GHOST -> GhostCard(back, open)
                SettingsPage.GHOST_CATALOG -> DeviceCatalog(back)
                SettingsPage.GHOST_MANUAL -> GhostManual(back)
                SettingsPage.GHOST_PRIVACY -> GhostPrivacy(back, open)
                SettingsPage.GHOST_IDENTITY -> GhostIdentityPage(back)
                SettingsPage.GHOST_SITES -> GhostSites(back)
                SettingsPage.CHECKER -> ProxyCheckCard(back, { proxyVersion++ })
                SettingsPage.NOTIFY -> ClassicPage(base, back) { NotifyCard() }
                SettingsPage.DOWNLOADS -> ClassicPage(base, back) { DownloadsCard() }
                SettingsPage.THEME, SettingsPage.DATA -> Unit
            }
        }
    }
    if (page.sheet) OverlaySlot { SettingsSheet(page, back) }
}

@Composable
private fun SettingsFrame(page: SettingsPage, onBack: () -> Unit, content: @Composable () -> Unit) {
    val pinned = page == SettingsPage.SECURITY
    val side = Modifier.padding(horizontal = AppSpace.Margin)
    val scrolls = remember { mutableMapOf<SettingsPage, ScrollState>() }
    val scroll = scrolls.getOrPut(page) { ScrollState(0) }
    Column {
        if (pinned) {
            BackHeader(stringResource(page.title), stringResource(R.string.common_back), onBack, side.padding(top = 16.dp))
        }
        Column(
            Modifier
                .verticalScroll(scroll)
                .then(side)
                .padding(top = 16.dp, bottom = 16.dp + LocalDockInset.current),
            verticalArrangement = Arrangement.spacedBy(AppSpace.Gap),
        ) {
            content()
        }
    }
}

@Composable
private fun ClassicPage(page: SettingsPage, onBack: () -> Unit, content: @Composable () -> Unit) {
    BackHeader(stringResource(page.title), stringResource(R.string.common_back), onBack)
    content()
}
