package com.umbra.browser

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.umbra.browser.designsystem.components.DockItem
import com.umbra.browser.designsystem.components.ShadowDock
import com.umbra.browser.designsystem.theme.Palette
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.editor.SiteEditor
import com.umbra.browser.sites.SiteStore
import com.umbra.browser.sites.SitesState
import com.umbra.browser.web.OpenSites

private val DOCK_CLEARANCE = 84.dp

@Composable
fun AppRoot(requestedTab: Int? = null, onTabShown: () -> Unit = {}, onChrome: (Boolean, Boolean) -> Unit = { _, _ -> }) {
    val context = LocalContext.current
    val sites = remember { SitesState(SiteStore(context.applicationContext)) }
    var index by rememberSaveable { mutableStateOf(0) }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(requestedTab) {
        requestedTab?.let {
            index = it
            editing = null
            onTabShown()
        }
    }
    BackHandler(enabled = editing != null) { editing = null }
    BackHandler(enabled = editing == null) { (context as? Activity)?.moveTaskToBack(true) }
    val sides = WindowInsetsSides.Top + WindowInsetsSides.Horizontal
    val home = index == AppTab.HOME.ordinal && editing == null
    val dock = editing == null
    DisposableEffect(home, dock) {
        onChrome(home, dock)
        onDispose { onChrome(false, false) }
    }
    val ground = if (home) Modifier.background(Palette.Ink) else Modifier.background(Theme.colors.background)
    val overlay = remember { OverlayHost() }
    CompositionLocalProvider(LocalOverlay provides overlay) {
        Box(Modifier.fillMaxSize().then(ground)) {
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars.only(sides)).imePadding()) {
                val target = editing
                if (target != null) {
                    Editing(sites, target) { editing = null }
                } else {
                    Docked(index, sites, { index = it }) { editing = it }
                }
            }
            OverlayLayer(overlay)
        }
    }
}

@Composable
private fun Editing(sites: SitesState, id: String, onClose: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth()) { SiteEditor(sites, id, onClose) }
        Spacer(Modifier.fillMaxWidth().background(Theme.colors.background).windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}

@Composable
private fun Docked(index: Int, sites: SitesState, onSelect: (Int) -> Unit, onEdit: (String) -> Unit) {
    val bar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalDockInset provides DOCK_CLEARANCE + bar) {
            Box(Modifier.fillMaxSize()) { TabContent(AppTab.entries[index], sites, onEdit) }
        }
        Column(Modifier.align(Alignment.BottomCenter)) {
            NavBar(index, onSelect)
            Spacer(Modifier.fillMaxWidth().background(Palette.DockFill).windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }
}

@Composable
private fun TabContent(tab: AppTab, sites: SitesState, onEdit: (String) -> Unit) {
    when (tab) {
        AppTab.HOME -> HomeScreen(sites, onEdit)
        AppTab.OPEN -> OpenScreen(sites)
        AppTab.MEDIA -> MediaScreen()
        AppTab.SETTINGS -> SettingsScreen()
    }
}

@Composable
private fun NavBar(index: Int, onSelect: (Int) -> Unit) {
    val arabic = LocalConfiguration.current.locales[0].language == "ar"
    val badge = OpenCount.badge(OpenSites.accountCount(), arabic)
    val items = AppTab.entries.map { tab ->
        DockItem(stringResource(tab.label), tab.path, tab.dot, if (tab == AppTab.OPEN) badge else null)
    }
    ShadowDock(items, index, onSelect)
}
