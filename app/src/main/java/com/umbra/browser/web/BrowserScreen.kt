package com.umbra.browser.web

import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.umbra.browser.R
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.FloatingMic
import com.umbra.browser.designsystem.components.GlassButton
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.floating.FloatState
import com.umbra.browser.floating.FloatStore
import com.umbra.browser.floating.MicVisuals
import com.umbra.browser.replay.ReplayOverlay
import com.umbra.browser.sites.Site
import kotlinx.coroutines.delay

@Composable
fun BrowserScreen(controller: BrowserController, site: Site, startUrl: String? = null, progress: LoadProgress = LoadProgress(), onSwitch: (String) -> Unit = {}, onHome: () -> Unit = {}, onOpenList: () -> Unit = {}, onAccount: (Boolean) -> Unit = {}) {
    val context = LocalContext.current
    val failed = stringResource(R.string.browser_play_failed)
    val state = controller.micState
    val float = remember(controller.resumes) { FloatState(FloatStore(context.applicationContext)) }
    LaunchedEffect(state) {
        if (state == MicState.FAILED) Toast.makeText(context, failed, Toast.LENGTH_SHORT).show()
    }
    Box(Modifier.fillMaxSize().background(Theme.colors.background).systemBarsPadding().imePadding()) {
        AndroidView(
            factory = {
                val fresh = !controller.created
                controller.create(site).also {
                    (it.parent as? ViewGroup)?.removeView(it)
                    if (fresh) it.loadUrl(startUrl ?: site.url, GhostWeb.headers(it.context, site.key))
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
        if (controller.loadFailed) LoadFailed(controller::reload)
        ProgressLine(progress)
        MicOverlay(controller, float)
        MicToasts(controller.notices)
        AccountsOverlay(site, onAccount)
        SiteSwitcher(site.id, controller.resumes, float.prefs.fx, onSwitch, onHome, controller::reload, onOpenList)
        ReplayOverlay(controller.replay)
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
private fun MicOverlay(controller: BrowserController, float: FloatState) {
    val state = controller.micState
    var settled by remember { mutableStateOf(false) }
    LaunchedEffect(state) {
        settled = false
        if (state == MicState.ENDED || state == MicState.FAILED) {
            delay(MicVisuals.SETTLE_MS)
            settled = true
        }
    }
    val visual = MicVisuals.of(state, settled)
    FloatingMic(
        visual = visual,
        sizeDp = float.prefs.sizeDp,
        alpha = float.prefs.alpha,
        fractionX = float.prefs.fx,
        fractionY = float.prefs.fy,
        onMoved = float::moved,
        onTap = sender(controller),
        description = stringResource(R.string.browser_mic_button),
        stateText = stringResource(MicVisuals.label(visual)),
    )
}

@Composable
private fun sender(controller: BrowserController): () -> Unit {
    val context = LocalContext.current
    val noSound = stringResource(R.string.browser_no_sound)
    val noHook = stringResource(R.string.browser_no_hook)
    val noTransfer = stringResource(R.string.browser_transfer_failed)
    val tapMic = stringResource(R.string.browser_tap_mic)
    val noMic = stringResource(R.string.browser_no_mic)
    return {
        controller.send { result ->
            val message = when (result) {
                SendResult.NO_SOUND -> noSound
                SendResult.NO_HOOK -> noHook
                SendResult.NO_TRANSFER -> noTransfer
                SendResult.ARMED -> tapMic
                SendResult.NO_MIC -> noMic
                else -> null
            }
            if (message != null) Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }
}
