package com.zerox00.browser

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateFloat
import com.zerox00.browser.web.VpnCut
import com.zerox00.browser.web.ProxyRoute
import com.zerox00.browser.web.BrowserActivity
import kotlinx.coroutines.delay
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.DockItem
import com.zerox00.browser.designsystem.components.ShadowDock
import com.zerox00.browser.designsystem.components.SmoothEase
import com.zerox00.browser.designsystem.components.rememberMotionAllowed
import com.zerox00.browser.designsystem.theme.Palette
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.editor.SiteEditor
import com.zerox00.browser.sites.SiteStore
import com.zerox00.browser.sites.SitesState
import com.zerox00.browser.web.OpenSites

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
    val saved = rememberSaveableStateHolder()
    BackHandler(enabled = editing != null) { editing = null }
    BackHandler(enabled = editing == null) { (context as? Activity)?.moveTaskToBack(true) }
    val sides = WindowInsetsSides.Top + WindowInsetsSides.Horizontal
    val home = index == AppTab.HOME.ordinal && editing == null
    val dock = editing == null
    DisposableEffect(home, dock) {
        onChrome(home, dock)
        onDispose { onChrome(false, false) }
    }
    val overlay = remember { OverlayHost() }
    CompositionLocalProvider(LocalOverlay provides overlay) {
        Box(Modifier.fillMaxSize().background(Theme.colors.background)) {
            HomeGround(home)
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars.only(sides)).imePadding()) {
                AnimatedContent(
                    targetState = editing,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = {
                        if (targetState != null) {
                            (fadeIn(tween(260, 60)) + slideInVertically(tween(340, easing = FastOutSlowInEasing)) { it / 16 } + scaleIn(tween(340), 0.97f)) togetherWith
                                fadeOut(tween(140))
                        } else {
                            fadeIn(tween(240, 60)) + scaleIn(tween(320), 0.98f) togetherWith
                                (fadeOut(tween(170)) + slideOutVertically(tween(240, easing = FastOutSlowInEasing)) { it / 16 })
                        }
                    },
                    label = "screen",
                ) { target ->
                    if (target != null) {
                        Editing(sites, target) { editing = null }
                    } else {
                        Docked(saved, index, sites, { index = it }) { editing = it }
                    }
                }
                VpnCutBanner()
            }
            OverlayLayer(overlay)
        }
    }
}

@Composable
private fun HomeGround(home: Boolean) {
    val motion = rememberMotionAllowed()
    val shown = animateFloatAsState(if (home) 1f else 0f, if (motion) tween(TAB_MS, easing = SmoothEase) else snap(), label = "ground")
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = shown.value }.background(Palette.Ink).homeHalo())
}

@Composable
private fun Editing(sites: SitesState, id: String, onClose: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth()) { SiteEditor(sites, id, onClose) }
        Spacer(Modifier.fillMaxWidth().background(Theme.colors.background).windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}

@Composable
private fun Docked(saved: SaveableStateHolder, index: Int, sites: SitesState, onSelect: (Int) -> Unit, onEdit: (String) -> Unit) {
    val bar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    IntroDriver(skip = index != AppTab.HOME.ordinal)
    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalDockInset provides DOCK_CLEARANCE + bar) {
            TabPager(saved, index, sites, onEdit) { onSelect(AppTab.HOME.ordinal) }
        }
        Column(Modifier.align(Alignment.BottomCenter).introRise()) {
            NavBar(index, onSelect)
            Spacer(Modifier.fillMaxWidth().background(Palette.DockFill).windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
        IntroSkip()
    }
}

@Composable
private fun TabPager(saved: SaveableStateHolder, index: Int, sites: SitesState, onEdit: (String) -> Unit, onAdd: () -> Unit) {
    val motion = rememberMotionAllowed()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val last = remember { intArrayOf(index, 1) }
    if (last[0] != index) {
        last[1] = if (index > last[0]) 1 else -1
        last[0] = index
    }
    AnimatedContent(
        targetState = index,
        modifier = Modifier.fillMaxSize(),
        transitionSpec = { tabSwitch(motion, forward = targetState > initialState, rtl = rtl) },
        label = "tab",
    ) { shown ->
        val tab = AppTab.entries[shown]
        val away = transition.animateFloat({ tween(TAB_MS) }, label = "slice") { if (it == EnterExitState.Visible) 0f else 1f }
        val side = last[1] * (if (rtl) -1 else 1)
        Box(Modifier.fillMaxSize().then(if (motion) Modifier.sliceShift({ away.value }, side) else Modifier)) {
            saved.SaveableStateProvider(tab.name) { TabContent(tab, sites, onEdit, onAdd) }
        }
    }
}

@Composable
private fun TabContent(tab: AppTab, sites: SitesState, onEdit: (String) -> Unit, onAdd: () -> Unit) {
    when (tab) {
        AppTab.HOME -> HomeScreen(sites, onEdit)
        AppTab.OPEN -> OpenScreen(sites, onAdd)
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

@Composable
private fun VpnCutBanner() {
    val reason = VpnCut.reason
    var last by remember { mutableStateOf(reason) }
    if (reason != null) last = reason
    val text = last ?: return
    val context = LocalContext.current
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(reason) {
        while (reason != null) {
            ready = !ProxyRoute.blocking()
            delay(1000L)
        }
    }
    CapsuleBanner(
        CapsuleIcon.OFF, stringResource(text), stringResource(R.string.capsule_reopen),
        enabled = ready, visible = reason != null, onClose = { VpnCut.reason = null }, ghost = true,
    ) {
        val site = VpnCut.lastSite
        VpnCut.reason = null
        if (site != null) context.startActivity(BrowserActivity.intent(context, site, VpnCut.lastUrl))
    }
}
