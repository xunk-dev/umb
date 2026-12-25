package com.zerox00.browser.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppSpace
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
@Composable
fun HubCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(14.dp),
    spacing: Dp = 10.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = Theme.colors
    Column(
        modifier
            .fillMaxWidth()
            .clip(AppShape.Hub)
            .background(colors.card, AppShape.Hub)
            .border(1.dp, colors.cardBorder, AppShape.Hub)
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}
@Composable
fun HubRows(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    HubCard(modifier, PaddingValues(horizontal = 14.dp, vertical = 6.dp), 0.dp, content)
}

@Composable
fun GroupLabel(text: String, modifier: Modifier = Modifier) {
    AppText(text, modifier, AppType.label, Theme.colors.textMuted, maxLines = 1)
}
@Composable
fun IconChip(icon: AppIcon, modifier: Modifier = Modifier, on: Boolean = true, solid: Boolean = false) {
    val colors = Theme.colors
    val fill = when {
        !on -> colors.glassFillActive
        solid -> colors.accent
        else -> colors.accent.copy(alpha = 0.16f)
    }
    val ink = when {
        !on -> colors.textMuted
        solid -> colors.onAccent
        else -> colors.accentBright
    }
    Box(modifier.size(AppSpace.Chip).background(fill, AppShape.Chip), contentAlignment = Alignment.Center) {
        AppIconView(icon, ink, size = AppSpace.Icon)
    }
}
@Composable
fun HubChevron(modifier: Modifier = Modifier, tint: Color = Theme.colors.textMuted) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier.size(16.dp)) {
        val s = size.width
        val x0 = if (rtl) 0.62f else 0.38f
        val x1 = if (rtl) 0.38f else 0.62f
        val path = Path().apply {
            moveTo(s * x0, s * 0.2f)
            lineTo(s * x1, s * 0.5f)
            lineTo(s * x0, s * 0.8f)
        }
        drawPath(path, tint, style = Stroke(1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
@Composable
fun HubRow(
    icon: AppIcon,
    title: String,
    modifier: Modifier = Modifier,
    value: String? = null,
    on: Boolean = true,
    divider: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    subtitle: String? = null,
    alert: Boolean = false,
) {
    val colors = Theme.colors
    val line = colors.cardBorder
    val tap = if (onClick == null) Modifier else Modifier.clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        role = Role.Button,
        onClick = onClick,
    )
    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = AppSpace.Row)
            .then(tap)
            .drawBehind {
                if (divider) drawLine(line, Offset(0f, size.height - 0.5.dp.toPx()), Offset(size.width, size.height - 0.5.dp.toPx()), 1.dp.toPx())
            },
        horizontalArrangement = Arrangement.spacedBy(AppSpace.Gap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconChip(icon, on = on)
        Column(Modifier.weight(1f).padding(vertical = if (subtitle == null) 0.dp else 8.dp)) {
            AppText(title, style = AppType.rowTitle, maxLines = 2)
            RowNote(subtitle, alert)
        }
        if (value != null) AppText(value, style = AppType.small, color = colors.textMuted, maxLines = 1)
        if (trailing != null) trailing() else if (onClick != null) HubChevron()
    }
}
@Composable
fun HubToggleRow(
    icon: AppIcon,
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
    divider: Boolean = true,
    subtitle: String? = null,
    alert: Boolean = false,
) {
    HubRow(icon, title, modifier, value, on = checked, divider = divider, trailing = { ToggleSwitch(checked, onChange, title) }, subtitle = subtitle, alert = alert)
}

@Composable
private fun RowNote(text: String?, alert: Boolean) {
    if (text == null) return
    val colors = Theme.colors
    AppText(text, style = AppType.small, color = if (alert) colors.accentBright else colors.textMuted, maxLines = 4)
}
@Composable
fun BackHeader(
    title: String,
    backLabel: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = Theme.colors
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.Gap), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(AppSpace.Touch)
                .background(colors.card, AppShape.Button)
                .border(1.dp, colors.cardBorder, AppShape.Button)
                .clip(AppShape.Button)
                .semantics { contentDescription = backLabel }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            Canvas(Modifier.size(18.dp)) {
                val s = size.width
                val x0 = if (rtl) 0.38f else 0.62f
                val x1 = if (rtl) 0.62f else 0.38f
                val path = Path().apply {
                    moveTo(s * x0, s * 0.2f)
                    lineTo(s * x1, s * 0.5f)
                    lineTo(s * x0, s * 0.8f)
                }
                drawPath(path, colors.textSecondary, style = Stroke(1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        AppText(title, Modifier.weight(1f), AppType.title, maxLines = 1)
        trailing?.invoke()
    }
}
