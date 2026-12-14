package com.umbra.browser.proxycheck

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.umbra.browser.R
import com.umbra.browser.arabicUi
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.GroupLabel
import com.umbra.browser.designsystem.components.HubButton
import com.umbra.browser.designsystem.components.HubCard
import com.umbra.browser.designsystem.components.MeterBar
import com.umbra.browser.designsystem.components.MeterRow
import com.umbra.browser.designsystem.components.RadarArt
import com.umbra.browser.designsystem.components.Stat
import com.umbra.browser.designsystem.components.StatBoard
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.theme.AppSpace
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.localDigits

@Composable
private fun digits(text: String): String = localDigits(text, arabicUi())

@Composable
internal fun ProxyCheckProgress(model: ProxyCheckModel, snap: CheckSnapshot) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { RadarArt() }
    AppText(digits(stringResource(R.string.proxycheck_of, snap.done, snap.total)), Modifier.fillMaxWidth(), AppType.title, align = TextAlign.Center)
    MeterBar(if (snap.total == 0) 0f else snap.done.toFloat() / snap.total, Theme.colors.accentBright, Modifier.fillMaxWidth())
    CheckStats(snap)
    TopList(model, snap)
    FailureList(model, snap)
}

@Composable
internal fun ProxyCheckResults(model: ProxyCheckModel, snap: CheckSnapshot) {
    CheckStats(snap)
    if (snap.done < snap.total) {
        AppText(digits(stringResource(R.string.proxycheck_of, snap.done, snap.total)), style = AppType.small, color = Theme.colors.textMuted)
    }
    TopList(model, snap)
    FailureList(model, snap)
}

@Composable
private fun CheckStats(snap: CheckSnapshot) {
    StatBoard(
        listOf(
            Stat(digits(snap.working.toString()), stringResource(R.string.proxycheck_working)),
            Stat(digits(snap.fast.toString()), stringResource(R.string.proxycheck_quick)),
            Stat(digits((snap.done - snap.working).coerceAtLeast(0).toString()), stringResource(R.string.proxycheck_bad), accent = true),
        ),
    )
}

@Composable
private fun TopList(model: ProxyCheckModel, snap: CheckSnapshot) {
    if (snap.top.isEmpty()) return
    val slowest = snap.top.maxOf { it.totalMs }.coerceAtLeast(1)
    val fastMs = ProxyCheckModel.FASTS[model.fastIdx]
    GroupLabel(stringResource(R.string.proxycheck_top))
    HubCard {
        snap.top.forEach { TopRow(it, it.totalMs.toFloat() / slowest, it.totalMs > fastMs) }
    }
}

@Composable
private fun TopRow(outcome: CheckOutcome, fraction: Float, slow: Boolean) {
    val colors = Theme.colors
    val ink = if (slow) colors.accentBright else colors.textPrimary
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.Gap)) {
            AppText(outcome.entry.label(), Modifier.weight(1f), AppType.small.copy(textDirection = TextDirection.Ltr), maxLines = 2)
            AppText(digits(stringResource(R.string.proxycheck_ms, outcome.totalMs)), style = AppType.label, color = ink, maxLines = 1)
        }
        MeterBar(fraction, ink, Modifier.fillMaxWidth())
        val connect = stringResource(R.string.proxycheck_connect, outcome.connectMs)
        val rounds = if (outcome.okRounds < outcome.rounds) "  ${outcome.okRounds}/${outcome.rounds}" else ""
        AppText(digits(connect + rounds), style = AppType.caption, color = colors.textMuted)
    }
}

@Composable
private fun FailureList(model: ProxyCheckModel, snap: CheckSnapshot) {
    val failed = Failure.entries.filter { snap.failures[it.ordinal] > 0 }
    if (failed.isEmpty()) return
    val most = failed.maxOf { snap.failures[it.ordinal] }
    GroupLabel(stringResource(R.string.proxycheck_why))
    HubCard {
        failed.forEach {
            val count = snap.failures[it.ordinal]
            MeterRow(stringResource(model.labelOf(it)), count.toFloat() / most, digits(count.toString()), Theme.colors.accent)
        }
    }
}

@Composable
internal fun ProxyCheckRun(model: ProxyCheckModel, onStart: () -> Unit) {
    val label = if (model.running) R.string.proxycheck_stop else R.string.proxycheck_start
    HubButton(
        stringResource(label),
        {
            if (model.running) {
                model.stop()
            } else {
                model.start()
                onStart()
            }
        },
        Modifier.fillMaxWidth(),
        primary = !model.running,
        icon = if (model.running) AppIcon.STOP else AppIcon.PLAY,
    )
}

@Composable
internal fun ProxyCheckSave(model: ProxyCheckModel, onUsed: () -> Unit, onSave: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.Gap)) {
        HubButton(stringResource(R.string.proxycheck_save_working), { if (model.prepareSave(false)) onSave(false) }, Modifier.weight(1f), primary = false, icon = AppIcon.EXPORT)
        HubButton(stringResource(R.string.proxycheck_save_fast), { if (model.prepareSave(true)) onSave(true) }, Modifier.weight(1f), primary = false, icon = AppIcon.EXPORT)
    }
    HubButton(stringResource(R.string.proxycheck_use), { model.useFastest(onUsed) }, Modifier.fillMaxWidth(), icon = AppIcon.CHECK)
}
