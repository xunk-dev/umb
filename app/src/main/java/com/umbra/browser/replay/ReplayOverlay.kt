package com.umbra.browser.replay

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.umbra.browser.R
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.GlassButton
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.components.GlassCard
import com.umbra.browser.designsystem.theme.AppShape
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme
import kotlinx.coroutines.delay

private const val DONE_SHOW_MS = 3000L

@Composable
fun ReplayOverlay(wire: ReplayWire) {
    var open by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Macro?>(null) }
    val target = wire.fresh ?: editing
    val idle = wire.ui.mode == ReplayMode.IDLE
    if (!wire.available) return
    BackHandler(open || target != null || wire.plan != null || wire.warn) {
        open = false
        editing = null
        wire.dismiss()
    }
    Box(Modifier.fillMaxSize()) {
        if (idle) {
            GlassButton(
                text = stringResource(R.string.replay_chip),
                icon = AppIcon.REPLAY,
                iconOnly = true,
                onClick = { open = !open },
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).background(Theme.colors.background, AppShape.Field),
            )
        } else {
            ReplayIndicator(wire, Modifier.align(Alignment.TopCenter))
        }
        if (idle && target != null) {
            ReplayEditor(target, wire) {
                editing = null
                wire.dismiss()
            }
        } else if (idle && open) {
            ReplayPanel(wire, { open = false }) { editing = wire.find(it) }
        } else if (idle) {
            wire.notice?.let { NoticeCard(it, wire) }
        }
        wire.confirm?.let { ReplayConfirmCard(it, wire) }
        wire.plan?.let { ReplayPlanCard(it, wire) }
        if (wire.warn) ReplayWarnCard(wire)
    }
}

@Composable
private fun ReplayIndicator(wire: ReplayWire, modifier: Modifier) {
    val ui = wire.ui
    LaunchedEffect(ui.mode) {
        if (ui.mode == ReplayMode.DONE) {
            delay(DONE_SHOW_MS)
            wire.dismiss()
        }
    }
    GlassCard(modifier.padding(top = 8.dp, start = 8.dp, end = 8.dp).fillMaxWidth().background(Theme.colors.background, AppShape.Tile), active = true) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val text = if (ui.kind == MacroKind.REQUESTS) reqStatusText(ui, wire.failText) else statusText(ui, wire.failText)
            AppText(text, style = AppType.label, maxLines = 4)
            if (ui.iterMax > 0 && ui.mode != ReplayMode.DONE) {
                AppText(stringResource(R.string.replay_iteration, ui.iter + 1, ui.iterMax), style = AppType.caption, color = Theme.colors.accentBright)
            }
            if (ui.mode == ReplayMode.PLAYING || ui.mode == ReplayMode.PAUSED) Progress(ui.index, ui.total)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { IndicatorButtons(wire) }
        }
    }
}

@Composable
private fun IndicatorButtons(wire: ReplayWire) {
    when (wire.ui.mode) {
        ReplayMode.PLAYING -> GlassButton(stringResource(R.string.replay_pause), wire::pause, icon = AppIcon.PAUSE, iconOnly = true)
        ReplayMode.PAUSED -> GlassButton(stringResource(R.string.replay_resume), wire::resume, primary = true, icon = AppIcon.PLAY, iconOnly = true)
        ReplayMode.FAILED -> GlassButton(stringResource(R.string.replay_retry), wire::resume, primary = true, icon = AppIcon.RETRY)
        ReplayMode.DONE -> GlassButton(stringResource(R.string.replay_dismiss), wire::dismiss, icon = AppIcon.CROSS, iconOnly = true)
        else -> Unit
    }
    if (wire.ui.mode != ReplayMode.DONE) GlassButton(stringResource(R.string.replay_stop), wire::stop, icon = AppIcon.STOP, iconOnly = true)
}

@Composable
private fun Progress(index: Int, total: Int) {
    val fraction = if (total > 0) (index.toFloat() / total).coerceIn(0f, 1f) else 0f
    Box(Modifier.fillMaxWidth().height(4.dp).background(Theme.colors.glassBorder, AppShape.Round)) {
        Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(Theme.colors.accentBright, AppShape.Round))
    }
}

@Composable
private fun statusText(ui: ReplayUi, failText: String): String = when (ui.mode) {
    ReplayMode.RECORDING -> stringResource(R.string.replay_recording, ui.recorded)
    ReplayMode.PLAYING -> stringResource(R.string.replay_playing, ui.index + 1, ui.total)
    ReplayMode.PAUSED -> if (ui.manual) stringResource(R.string.replay_manual) else stringResource(R.string.replay_paused, ui.index + 1, ui.total)
    ReplayMode.FAILED -> stringResource(R.string.replay_failed, ui.failIndex + 1, stringResource(whyRes(ui.failWhy)), failText)
    ReplayMode.DONE -> stringResource(R.string.replay_done)
    ReplayMode.IDLE -> ""
}

@StringRes
private fun whyRes(why: String): Int = when (why) {
    "missing" -> R.string.replay_why_missing
    "blocked" -> R.string.replay_why_blocked
    "tapfail" -> R.string.replay_why_tapfail
    "refused" -> R.string.replay_why_refused
    "noresponse" -> R.string.replay_why_noresponse
    else -> dynWhyRes(why) ?: R.string.replay_why_unknown
}

@Composable
private fun NoticeCard(notice: ReplayNotice, wire: ReplayWire) {
    GlassCard(Modifier.padding(top = 56.dp, start = 8.dp, end = 8.dp).fillMaxWidth().background(Theme.colors.background, AppShape.Tile)) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            AppText(stringResource(notice.res, notice.a, notice.b), Modifier.weight(1f), style = AppType.label, maxLines = 3)
            GlassButton(stringResource(R.string.replay_dismiss), wire::dismiss, icon = AppIcon.CROSS, iconOnly = true)
        }
    }
}

@Composable
private fun ReplayConfirmCard(plan: ReplayConfirm, wire: ReplayWire) {
    Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
        GlassCard(Modifier.fillMaxWidth().background(Theme.colors.background, AppShape.Tile), active = true) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AppText(stringResource(R.string.replay_confirm_title), style = AppType.heading)
                AppText(stringResource(R.string.replay_confirm_body, plan.macro.name), color = Theme.colors.textSecondary)
                plan.hosts.forEach { AppText(it, style = AppType.label, color = Theme.colors.accentBright) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassButton(stringResource(R.string.replay_confirm_go), wire::confirmPlay, primary = true, icon = AppIcon.PLAY)
                    GlassButton(stringResource(R.string.replay_cancel), wire::dismiss, icon = AppIcon.CROSS)
                }
            }
        }
    }
}
