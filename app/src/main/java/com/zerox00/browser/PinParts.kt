package com.zerox00.browser

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.HubButton
import com.zerox00.browser.designsystem.components.SegmentedControl
import com.zerox00.browser.designsystem.components.ToggleSwitch
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.lock.LineGlyph
import com.zerox00.browser.lock.LockEmblem
import com.zerox00.browser.lock.LockOps
import com.zerox00.browser.lock.LockStore
import com.zerox00.browser.lock.NEXT_PATH
import com.zerox00.browser.lock.POWER_PATH

@Composable
internal fun LockHero(on: Boolean, delayMs: Long, onEnable: () -> Unit) {
    val colors = Theme.colors
    val fill = if (on) colors.accent.copy(alpha = 0.10f) else colors.card
    val line = if (on) colors.accent.copy(alpha = 0.42f) else colors.cardBorder
    Column(
        Modifier.fillMaxWidth().background(fill, AppShape.Hero).border(1.dp, line, AppShape.Hero).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        LockEmblem(on)
        AppText(stringResource(if (on) R.string.lock_protected else R.string.lock_unprotected), style = AppType.title)
        AppText(heroNote(on, delayMs), style = AppType.label, color = colors.textSecondary, align = TextAlign.Center)
        if (!on) HubButton(stringResource(R.string.lock_enable), onEnable, Modifier.fillMaxWidth())
    }
}

@Composable
private fun heroNote(on: Boolean, delayMs: Long): String = when {
    !on -> stringResource(R.string.lock_sub_off)
    delayMs == 0L -> stringResource(R.string.lock_sub_now)
    else -> stringResource(R.string.lock_sub_after, (delayMs / 60_000L).toInt())
}

@Composable
private fun LockPanel(content: @Composable () -> Unit) {
    val colors = Theme.colors
    Column(Modifier.fillMaxWidth().clip(AppShape.Hub).background(colors.card).border(1.dp, colors.cardBorder, AppShape.Hub)) {
        content()
    }
}

@Composable
private fun tap(role: Role = Role.Button, onClick: () -> Unit): Modifier =
    Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = role, onClick = onClick)

@Composable
internal fun LockOptions(store: LockStore, onDelay: (Long) -> Boolean, onChange: () -> Unit) {
    var delay by remember { mutableStateOf(store.delayMs()) }
    val colors = Theme.colors
    LockPanel {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppText(stringResource(R.string.lock_delay), style = AppType.label, color = colors.textSecondary)
            val labels = LockOps.DELAYS_MS.map { delayText(it) }
            SegmentedControl(labels, LockOps.DELAYS_MS.indexOf(delay).coerceAtLeast(0), { index ->
                val value = LockOps.DELAYS_MS[index]
                if (onDelay(value)) delay = value
            }, stretch = true)
        }
        Row(
            Modifier.fillMaxWidth().then(tap(onClick = onChange)).defaultMinSize(minHeight = 56.dp).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppText(stringResource(R.string.lock_change), style = AppType.rowTitle)
            LineGlyph(NEXT_PATH, colors.textMuted, 18, mirrored = true)
        }
    }
}

@Composable
private fun delayText(ms: Long): String = when (ms) {
    0L -> stringResource(R.string.lock_delay_now)
    else -> stringResource(R.string.lock_delay_min, (ms / 60_000L).toInt())
}

@Composable
internal fun CaptureOption(allow: Boolean, lockOn: Boolean, onChange: (Boolean) -> Unit) {
    val title = stringResource(R.string.capture_toggle)
    val note = when {
        allow -> R.string.lock_shot_on
        lockOn -> R.string.lock_shot_locked
        else -> R.string.capture_blocked
    }
    LockPanel {
        Row(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = 72.dp).padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AppText(title, style = AppType.rowTitle)
                AppText(stringResource(note), style = AppType.small, color = Theme.colors.textMuted)
            }
            ToggleSwitch(allow, onChange, title)
        }
    }
}

@Composable
internal fun LockHelpLink(onClick: () -> Unit) {
    AppText(
        stringResource(R.string.lock_how),
        tap(onClick = onClick).padding(horizontal = 4.dp, vertical = 12.dp),
        AppType.label,
        Theme.colors.accentBright,
    )
}

@Composable
internal fun LockDisable(onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().then(tap(onClick = onClick)).defaultMinSize(minHeight = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LineGlyph(POWER_PATH, Theme.colors.accentBright, 18)
        AppText(stringResource(R.string.lock_disable), style = AppType.rowTitle, color = Theme.colors.accentBright)
    }
}
