package com.zerox00.browser.proxycheck

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.zerox00.browser.designsystem.components.ChipGrid
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.zerox00.browser.R
import com.zerox00.browser.arabicUi
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.GroupLabel
import com.zerox00.browser.designsystem.components.HubButton
import com.zerox00.browser.designsystem.components.HubCard
import com.zerox00.browser.designsystem.components.MeterBar
import com.zerox00.browser.designsystem.components.MeterRow
import com.zerox00.browser.designsystem.components.PillButton
import com.zerox00.browser.designsystem.components.RadarArt
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.theme.AppSpace
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.localDigits

@Composable
private fun digits(text: String): String = localDigits(text, arabicUi())

@Composable
internal fun ProxyCheckProgress(model: ProxyCheckModel, snap: CheckSnapshot) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { RadarArt() }
    AppText(digits(stringResource(R.string.proxycheck_of, snap.done, snap.total)), Modifier.fillMaxWidth(), AppType.title, align = TextAlign.Center)
    MeterBar(if (snap.total == 0) 0f else snap.done.toFloat() / snap.total, Theme.colors.accentBright, Modifier.fillMaxWidth())
    CheckSummary(snap)
    TopList(model, snap)
    FailureList(model, snap)
}

@Composable
internal fun ProxyCheckResults(model: ProxyCheckModel, snap: CheckSnapshot) {
    CheckSummary(snap)
    if (snap.done < snap.total) {
        AppText(digits(stringResource(R.string.proxycheck_of, snap.done, snap.total)), style = AppType.small, color = Theme.colors.textMuted)
    }
    var filter by remember { mutableIntStateOf(0) }
    val names = listOf(R.string.proxycheck_filter_fast, R.string.proxycheck_filter_all, R.string.proxycheck_filter_failed).map { stringResource(it) }
    ChipGrid(names, filter, { filter = it }, columns = names.size)
    when (filter) {
        0 -> TopList(model, snap)
        1 -> {
            OutcomeList(model, snap.passed)
            OutcomeList(model, snap.rejected)
        }
        else -> {
            FailureList(model, snap)
            OutcomeList(model, snap.rejected)
        }
    }
    if (filter != 0 && (snap.working > CheckRun.SHOWN || snap.done - snap.working > CheckRun.SHOWN)) {
        AppText(digits(stringResource(R.string.proxycheck_shown, CheckRun.SHOWN)), style = AppType.small, color = Theme.colors.textMuted)
    }
}

@Composable
private fun OutcomeList(model: ProxyCheckModel, outcomes: List<CheckOutcome>) {
    if (outcomes.isEmpty()) return
    val fastMs = ProxyCheckModel.FASTS[model.fastIdx]
    HubCard {
        outcomes.forEach {
            val failure = it.failure
            if (failure == null) TopRow(it, fastMs) else FailedRow(it, stringResource(model.labelOf(failure)))
        }
    }
}

@Composable
private fun FailedRow(outcome: CheckOutcome, reason: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        AppText(outcome.entry.label(), Modifier.weight(1f), AppType.small.copy(textDirection = TextDirection.Ltr), maxLines = 2)
        AppText(reason, style = AppType.small, color = Theme.colors.accentBright, maxLines = 1)
    }
}

@Composable
private fun TopList(model: ProxyCheckModel, snap: CheckSnapshot) {
    if (snap.top.isEmpty()) return
    val fastMs = ProxyCheckModel.FASTS[model.fastIdx]
    GroupLabel(stringResource(R.string.proxycheck_top))
    HubCard {
        snap.top.forEach { TopRow(it, fastMs) }
    }
}

@Composable
private fun TopRow(outcome: CheckOutcome, fastMs: Int) {
    val colors = Theme.colors
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SpeedBars(outcome.totalMs, fastMs)
        Column(Modifier.weight(1f)) {
            AppText(outcome.entry.label(), style = AppType.small.copy(textDirection = TextDirection.Ltr), maxLines = 2)
            val connect = stringResource(R.string.proxycheck_connect, outcome.connectMs)
            val rounds = if (outcome.okRounds < outcome.rounds) "  ${outcome.okRounds}/${outcome.rounds}" else ""
            AppText(digits(connect + rounds), style = AppType.caption, color = colors.textMuted)
        }
        AppText(digits(stringResource(R.string.proxycheck_ms, outcome.totalMs)), style = AppType.label, maxLines = 1)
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
    PillButton(
        stringResource(label),
        {
            if (model.running) {
                model.stop()
            } else {
                model.start()
                onStart()
            }
        },
        Modifier.fillMaxWidth().height(58.dp),
        icon = if (model.running) AppIcon.STOP else AppIcon.PLAY,
    )
}

@Composable
internal fun ProxyCheckSave(model: ProxyCheckModel, onUsed: () -> Unit, onSave: (Boolean) -> Unit) {
    PillButton(stringResource(R.string.proxycheck_copy), { model.copyWorking() }, Modifier.fillMaxWidth().height(58.dp), icon = AppIcon.CHECK)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.Gap)) {
        HubButton(stringResource(R.string.proxycheck_save_working), { if (model.prepareSave(false)) onSave(false) }, Modifier.weight(1f), primary = false, icon = AppIcon.EXPORT)
        HubButton(stringResource(R.string.proxycheck_save_fast), { if (model.prepareSave(true)) onSave(true) }, Modifier.weight(1f), primary = false, icon = AppIcon.EXPORT)
    }
    HubButton(stringResource(R.string.proxycheck_use), { model.useFastest(onUsed) }, Modifier.fillMaxWidth(), primary = false, icon = AppIcon.CHECK)
}
