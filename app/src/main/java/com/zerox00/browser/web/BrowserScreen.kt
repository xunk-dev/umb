package com.zerox00.browser.web

import com.zerox00.browser.CapsuleConfirm
import com.zerox00.browser.CapsuleBanner
import com.zerox00.browser.CapsuleIcon
import com.zerox00.browser.sound.SoundStore
import androidx.compose.foundation.layout.Row
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.ui.platform.LocalDensity
import com.zerox00.browser.OpenCount
import com.zerox00.browser.arabicUi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.GlassButton
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.replay.ReplayOverlay
import com.zerox00.browser.sites.Site

@Composable
fun BrowserScreen(controller: BrowserController, site: Site, startUrl: String? = null, progress: LoadProgress = LoadProgress(), onSwitch: (String) -> Unit = {}, onHome: () -> Unit = {}, onOpenList: () -> Unit = {}, onAccount: (Boolean) -> Unit = {}) {
    var micError by remember { mutableStateOf(false) }
    LaunchedEffect(controller.micState) { micError = controller.micState == MicState.FAILED }
    var panel by remember { mutableStateOf(Panel.NONE) }
    val close = { panel = Panel.NONE }
    val send = sender(controller)
    val typing = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val count = OpenCount.digits(OpenSites.accountCount(), arabicUi())
    Box(Modifier.fillMaxSize().background(Theme.colors.background).systemBarsPadding()) {
        Column(Modifier.fillMaxSize().imePadding()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                PageView(controller, site, startUrl, progress)
                if (controller.loadFailed) LoadFailed(controller::reload)
                ProgressLine(progress)
                RecallButton(site.key, controller::recall, Modifier.align(Alignment.TopStart).padding(start = 8.dp, top = 64.dp))
                LiveButton(site.id, Modifier.align(Alignment.TopEnd).padding(end = 8.dp, top = 64.dp))
                CallButton(Modifier.align(Alignment.TopCenter).padding(top = 64.dp))
                BlobOffer()
                MicToasts(controller.notices)
                PlayingToast(controller.micState)
                CapsuleBanner(
                    CapsuleIcon.MIC, stringResource(R.string.browser_play_failed), stringResource(R.string.capsule_close),
                    visible = micError,
                ) { micError = false }
            }
            if (typing) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.End) {
                    InjectButton(controller.micState, send)
                }
            } else {
                val actions = BarActions(onHome, onOpenList, { panel = Panel.QUICK }, { panel = Panel.MEDIA }, { panel = Panel.MENU }, send)
                BrowserBar(controller.micState, controller.calling, count, actions)
            }
        }
        when (panel) {
            Panel.MENU -> MenuSheet(controller, site, { panel = it }, close)
            Panel.ACCOUNTS -> AccountsOverlay(site, close, onAccount)
            Panel.MEDIA -> MediaSheet(controller, send, close)
            Panel.SEEN -> SeenSheet(site, close)
            Panel.TRACE -> TraceSheet(controller, site, close)
            else -> Unit
        }
        SiteSwitcher(site.id, controller.resumes, panel == Panel.QUICK, close, onSwitch, onOpenList)
        ReplayOverlay(controller.replay, panel == Panel.REPLAY, close)
        PreCall.pending?.let { PreCallSheet(it.host, it.video) }
    }
}

@Composable
private fun BoxScope.PageView(controller: BrowserController, site: Site, startUrl: String?, progress: LoadProgress) {
    val pull = remember { PullState() }
    val threshold = with(LocalDensity.current) { 72.dp.toPx() }
    val gesture = remember {
        PullGesture(pull, threshold, { site.pull && !controller.calling && !controller.replay.busy }, controller::reload)
    }
    AndroidView(
        factory = {
            val fresh = !controller.created
            controller.create(site).also {
                (it.parent as? ViewGroup)?.removeView(it)
                gesture.attach(it)
                if (fresh) it.loadUrl(startUrl ?: site.url, GhostWeb.headers(it.context, site.key))
            }
        },
        modifier = Modifier.fillMaxSize(),
    )
    PullRing(pull, progress, Modifier.align(Alignment.TopCenter))
}

@Composable
private fun PlayingToast(state: MicState) {
    val context = LocalContext.current
    val resources = LocalResources.current
    LaunchedEffect(state) {
        if (state != MicState.PLAYING) return@LaunchedEffect
        val name = SoundStore(context.applicationContext).active()?.name ?: return@LaunchedEffect
        Toast.makeText(context, resources.getString(R.string.sound_playing, name), Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun MicToasts(notices: MicNotices) {
    val context = LocalContext.current
    val semi = stringResource(R.string.browser_level_semi)
    val manual = stringResource(R.string.browser_level_manual)
    val unsure = stringResource(R.string.browser_send_unsure)
    LaunchedEffect(notices.level) {
        val message = when (notices.level) {
            MicLevel.AUTO -> return@LaunchedEffect
            MicLevel.SEMI -> semi
            MicLevel.MANUAL -> manual
        }
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }
    LaunchedEffect(notices.unsure) {
        if (notices.unsure > 0) Toast.makeText(context, unsure, Toast.LENGTH_LONG).show()
    }
}

@Composable
private fun ProgressLine(progress: LoadProgress) {
    if (!progress.active) return
    val fraction by animateFloatAsState(progress.percent / 100f, label = "load")
    Box(Modifier.fillMaxWidth().height(3.dp).background(Theme.colors.glassBorder)) {
        Box(Modifier.fillMaxWidth(fraction).height(3.dp).background(Theme.colors.accentBright))
    }
}

@Composable
private fun LoadFailed(onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Theme.colors.background).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        AppText(stringResource(R.string.browser_load_failed), color = Theme.colors.textSecondary)
        GlassButton(stringResource(R.string.browser_retry), onRetry, Modifier.padding(top = 14.dp), primary = true, icon = AppIcon.RETRY)
    }
}

@Composable
private fun sender(controller: BrowserController): () -> Unit {
    val context = LocalContext.current
    val noSound = stringResource(R.string.browser_no_sound)
    val noHook = stringResource(R.string.browser_no_hook)
    val noTransfer = stringResource(R.string.browser_transfer_failed)
    val tapMic = stringResource(R.string.browser_tap_mic)
    val noMic = stringResource(R.string.browser_no_mic)
    val busy = stringResource(R.string.browser_busy)
    return {
        if (controller.micState == MicState.PLAYING) controller.stopSound() else controller.send { result ->
            val message = when (result) {
                SendResult.NO_SOUND -> noSound
                SendResult.NO_HOOK -> noHook
                SendResult.NO_TRANSFER -> noTransfer
                SendResult.ARMED -> tapMic
                SendResult.NO_MIC -> noMic
                SendResult.BUSY -> busy
                else -> null
            }
            if (message != null) Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
private fun PreCallSheet(host: String, video: Boolean) {
    val context = LocalContext.current.applicationContext
    val protectedRoute = (ProxyRoute.wanted() || VpnGuard.enabled) && !ProxyRoute.blocking()
    val sound = remember { SoundStore(context).active()?.name }
    val lines = listOfNotNull(
        host,
        stringResource(if (protectedRoute) R.string.precall_route_ok else R.string.precall_route_off),
        sound?.let { stringResource(R.string.precall_mic, it) } ?: stringResource(R.string.precall_mic_none),
        if (video) stringResource(R.string.precall_camera) else null,
    )
    CapsuleConfirm(
        CapsuleIcon.SHIELD, stringResource(R.string.precall_title), lines.joinToString("\n\n"),
        stringResource(R.string.precall_start),
        onYes = { PreCall.answer(true) },
        onNo = { PreCall.answer(false) },
    )
}
