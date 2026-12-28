package com.zerox00.browser.lock

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import com.zerox00.browser.designsystem.components.rememberLoop
import com.zerox00.browser.designsystem.components.rememberMotionAllowed
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme

@Composable
fun PinPad(pin: String, onChange: (String) -> Unit, onSubmit: () -> Unit, modifier: Modifier = Modifier) {
    fun add(digit: Char) {
        if (pin.length < LockOps.MAX_LEN) onChange(pin + digit)
    }
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                listOf("123", "456", "789").forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                        row.forEach { digit -> Key({ add(digit) }) { KeyText(digit.toString()) } }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                    DeleteKey { onChange(pin.dropLast(1)) }
                    Key({ add('0') }) { KeyText("0") }
                    OkKey(pin.length >= LockOps.MIN_LEN, onSubmit)
                }
            }
        }
    }
}

@Composable
private fun DeleteKey(onClick: () -> Unit) {
    val colors = Theme.colors
    Key(onClick, stringResource(R.string.pin_delete), Color.Transparent, Color.Transparent) {
        LineGlyph(DELETE_PATH, colors.textSecondary, 26)
    }
}

@Composable
private fun OkKey(ready: Boolean, onClick: () -> Unit) {
    val colors = Theme.colors
    val fill = if (ready) colors.accent else colors.card
    val pulse = rememberLoop(ready && rememberMotionAllowed(), millis = 1400)
    val halo = Modifier.drawBehind {
        if (ready) drawCircle(colors.accent.copy(alpha = 0.5f * (1f - pulse.value)), size.minDimension / 2f + 14.dp.toPx() * pulse.value)
    }
    Box(halo) { Key(onClick, stringResource(R.string.lock_ok), fill, Color.Transparent) {
        LineGlyph(CHECK_PATH, if (ready) colors.onAccent else colors.textMuted, 28)
    } }
}

@Composable
private fun KeyText(label: String) {
    AppText(label, style = AppType.title, color = Theme.colors.textPrimary)
}

@Composable
private fun Key(
    onClick: () -> Unit,
    description: String? = null,
    fill: Color = Theme.colors.card,
    line: Color = Theme.colors.cardBorder,
    content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.86f else 1f, spring(0.4f, 600f), label = "keyScale")
    val back by animateColorAsState(if (pressed) Theme.colors.accent else fill, tween(if (pressed) 0 else 300), label = "keyFill")
    Box(
        Modifier
            .size(72.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(AppShape.Round)
            .background(back, AppShape.Round)
            .border(1.dp, line, AppShape.Round)
            .semantics { description?.let { contentDescription = it } }
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
