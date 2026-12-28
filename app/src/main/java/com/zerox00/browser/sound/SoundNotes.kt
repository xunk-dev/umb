package com.zerox00.browser.sound

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.GlassCard
import com.zerox00.browser.designsystem.components.MotionBox
import com.zerox00.browser.designsystem.components.rememberLoop
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.press
import com.zerox00.browser.shake
import kotlin.math.roundToInt

private val TRACK_WIDTH = 120.dp
private const val PROGRESS_SHARE = 0.35f
private const val SWEEP_MS = 1100

@Composable
fun ImportCard(name: String?, onCancel: (() -> Unit)? = null) {
    val colors = Theme.colors
    GlassCard(Modifier.fillMaxWidth(), shape = AppShape.Bar) {
        Row(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = 66.dp).padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                AppText(stringResource(R.string.sounds_importing), style = AppType.heading, maxLines = 1)
                if (name != null) AppText(name, style = AppType.small, color = colors.textMuted, maxLines = 1)
            }
            Progress()
            if (onCancel != null) CancelImport(onCancel)
        }
    }
}

@Composable
private fun Progress() {
    val colors = Theme.colors
    MotionBox(Modifier.width(TRACK_WIDTH).height(3.dp).background(colors.glassBorderActive, AppShape.Pill)) { running ->
        val sweep by rememberLoop(running, SWEEP_MS, reverse = true)
        val travel = TRACK_WIDTH * (1f - PROGRESS_SHARE)
        Box(
            Modifier
                .offset { IntOffset((travel.toPx() * sweep).roundToInt(), 0) }
                .width(TRACK_WIDTH * PROGRESS_SHARE)
                .height(3.dp)
                .background(colors.accentBright, AppShape.Pill),
        )
    }
}

@Composable
private fun CancelImport(onCancel: () -> Unit) {
    val label = stringResource(R.string.sounds_import_cancel)
    Box(Modifier.size(44.dp).semantics { contentDescription = label }.press(onCancel), Alignment.Center) {
        AppIconView(AppIcon.CROSS, Theme.colors.textSecondary, size = 18.dp)
    }
}

@Composable
fun ProblemCard(title: Int, hint: Int?, onDismiss: () -> Unit) {
    val colors = Theme.colors
    val dismiss = stringResource(R.string.sounds_dismiss)
    Row(
        Modifier
            .shake(title)
            .fillMaxWidth()
            .defaultMinSize(minHeight = 66.dp)
            .clip(AppShape.Bar)
            .background(colors.accent.copy(alpha = 0.16f), AppShape.Bar)
            .border(1.dp, colors.accentLine.copy(alpha = 0.5f), AppShape.Bar)
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            AppText(stringResource(title), style = AppType.heading, color = colors.accentBright)
            if (hint != null) AppText(stringResource(hint), style = AppType.body, color = colors.textSecondary)
        }
        Box(Modifier.size(44.dp).semantics { contentDescription = dismiss }.press(onDismiss), Alignment.Center) {
            AppIconView(AppIcon.CROSS, colors.accentBright, size = 18.dp)
        }
    }
}

fun problemHint(title: Int): Int? = if (title == R.string.sounds_too_large) R.string.sounds_too_large_hint else null
