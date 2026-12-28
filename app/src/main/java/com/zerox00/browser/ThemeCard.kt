package com.zerox00.browser

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.RadioMark
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Palette
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.designsystem.theme.ThemeMode

@Composable
fun ThemeCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ThemeMode.entries.forEach { mode ->
                ThemeChoiceItem(mode, mode == ThemeChoice.mode, Modifier.weight(1f)) { ThemeChoice.set(context, mode) }
            }
        }
        AppText(stringResource(R.string.theme_hint), style = AppType.small, color = Theme.colors.textMuted, maxLines = 6)
    }
}

@Composable
private fun ThemeChoiceItem(mode: ThemeMode, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val frame = if (active) Theme.colors.accentBright else Theme.colors.glassBorderActive
    Column(
        modifier.selectable(
            selected = active,
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            role = Role.RadioButton,
            onClick = onClick,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(0.62f)) {
            val light = mode == ThemeMode.LIGHT
            phone(if (light) Palette.Haze else Palette.Ink, if (light) Palette.Stone else Palette.Smoke)
            if (mode == ThemeMode.SYSTEM) clipRect(right = size.width / 2f) { phone(Palette.Haze, Palette.Stone) }
            drawRoundRect(frame, cornerRadius = CornerRadius(16.dp.toPx()), style = Stroke(2.dp.toPx()))
        }
        AppText(stringResource(label(mode)), style = AppType.label, align = TextAlign.Center, maxLines = 1)
        RadioMark(active)
    }
}

private fun DrawScope.phone(ground: Color, block: Color) {
    val w = size.width
    val h = size.height
    drawRoundRect(ground, cornerRadius = CornerRadius(16.dp.toPx()))
    drawCircle(Palette.Crimson, w * 0.09f, Offset(w * 0.22f, h * 0.17f))
    drawRoundRect(block, Offset(w * 0.12f, h * 0.29f), Size(w * 0.76f, h * 0.2f), CornerRadius(8.dp.toPx()))
    listOf(0.12f, 0.53f).forEach { x ->
        drawRoundRect(block, Offset(w * x, h * 0.54f), Size(w * 0.35f, h * 0.18f), CornerRadius(8.dp.toPx()))
    }
    drawLine(Palette.Crimson, Offset(w * 0.08f, h * 0.86f), Offset(w * 0.92f, h * 0.86f), 2.dp.toPx())
}

private fun label(mode: ThemeMode): Int = when (mode) {
    ThemeMode.DARK -> R.string.theme_dark
    ThemeMode.LIGHT -> R.string.theme_light
    ThemeMode.SYSTEM -> R.string.theme_system
}
