package com.zerox00.browser.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppSpace
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme

@Composable
fun StatusSegments(total: Int, filled: Int, modifier: Modifier = Modifier) {
    val colors = Theme.colors
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(total) { index ->
            Box(
                Modifier
                    .weight(1f)
                    .height(6.dp)
                    .background(if (index < filled) colors.accentBright else colors.glassBorderActive, AppShape.Pill),
            )
        }
    }
}
@Composable
fun StatusCell(
    icon: AppIcon,
    title: String,
    state: String,
    ok: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = Theme.colors
    val borderColor = if (ok) colors.cardBorder else colors.accentLine
    val tap = if (onClick == null) Modifier else Modifier.clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        role = Role.Button,
        onClick = onClick,
    )
    Row(
        modifier
            .defaultMinSize(minHeight = AppSpace.Touch)
            .clip(AppShape.Tile)
            .background(colors.glassFill, AppShape.Tile)
            .then(if (ok) Modifier.border(1.dp, borderColor, AppShape.Tile) else Modifier.dashedOutline(borderColor, 14.dp))
            .then(tap)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconChip(icon, on = ok, solid = ok)
        Column(Modifier.weight(1f, fill = false)) {
            AppText(title, style = AppType.label.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
            AppText(state, style = AppType.caption, color = if (ok) colors.textMuted else colors.accentBright, maxLines = 1)
        }
    }
}
@Composable
fun HubButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    icon: AppIcon? = null,
) {
    val colors = Theme.colors
    val fill = if (primary) colors.accent else Color.Transparent
    val line = if (primary) colors.accent else colors.outline
    val ink = if (primary) colors.onAccent else colors.textPrimary
    Row(
        modifier
            .defaultMinSize(minHeight = AppSpace.Touch)
            .clip(AppShape.Button)
            .background(fill, AppShape.Button)
            .border(1.dp, line, AppShape.Button)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { AppIconView(it, ink, size = 18.dp) }
        AppText(text, style = AppType.label.copy(fontWeight = FontWeight.SemiBold), color = ink, maxLines = 1)
    }
}
