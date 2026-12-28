package com.zerox00.browser

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.HubButton
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme

@Composable
internal fun SecuritySummary(state: SecurityState, onLock: () -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CountOrbit(state.active, state.total)
        if (!state.lock) {
            HubButton(stringResource(R.string.sec_enable_lock), onLock)
        } else {
            val text = if (state.active == state.total) {
                stringResource(R.string.sec_all_on)
            } else {
                stringResource(R.string.sec_partial, state.active, state.total)
            }
            AppText(text, style = AppType.label, color = Theme.colors.textSecondary, align = TextAlign.Center)
        }
    }
}

@Composable
private fun CountOrbit(active: Int, total: Int) {
    val colors = Theme.colors
    Box(Modifier.size(108.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            val dashes = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 6.dp.toPx()))
            drawCircle(colors.accent.copy(alpha = 0.4f), r * 0.96f, style = Stroke(1.dp.toPx(), pathEffect = dashes))
            val arc = r * 0.8f
            val line = Stroke(4.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(colors.glassBorderActive, arc, style = line)
            drawArc(colors.accentBright, -90f, 360f * active / total, false, center - Offset(arc, arc), Size(arc * 2, arc * 2), style = line)
            drawCircle(colors.accent, r * 0.6f)
        }
        AppText("$active/$total", style = AppType.title, color = colors.onAccent)
    }
}
