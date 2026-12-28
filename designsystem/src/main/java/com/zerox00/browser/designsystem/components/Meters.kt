package com.zerox00.browser.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.theme.AppSpace
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.Theme

class Stat(val value: String, val label: String, val accent: Boolean = false)

@Composable
fun StatBoard(stats: List<Stat>, modifier: Modifier = Modifier) {
    val colors = Theme.colors
    HubCard(modifier) {
        Row(Modifier.fillMaxWidth()) {
            stats.forEach { stat ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    AppText(stat.value, style = AppType.title, color = if (stat.accent) colors.accentBright else colors.textPrimary, maxLines = 1)
                    AppText(stat.label, style = AppType.caption, color = colors.textMuted, align = TextAlign.Center, maxLines = 2)
                }
            }
        }
    }
}

@Composable
fun MeterBar(fraction: Float, color: Color, modifier: Modifier = Modifier) {
    Box(modifier.height(6.dp).background(Theme.colors.glassFillActive, AppShape.Pill)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(6.dp).background(color, AppShape.Pill))
    }
}

@Composable
fun MeterRow(label: String, fraction: Float, value: String, color: Color) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.Gap), verticalAlignment = Alignment.CenterVertically) {
        AppText(label, Modifier.width(96.dp), AppType.small, Theme.colors.textSecondary, maxLines = 2)
        MeterBar(fraction, color, Modifier.weight(1f))
        AppText(value, style = AppType.small, maxLines = 1)
    }
}
