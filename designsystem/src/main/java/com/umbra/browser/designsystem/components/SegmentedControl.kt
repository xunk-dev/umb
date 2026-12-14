package com.umbra.browser.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.icons.AppIconView
import com.umbra.browser.designsystem.theme.AppShape
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme

@Composable
fun SegmentedControl(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    icons: List<AppIcon> = emptyList(),
    ltr: Boolean = false,
) {
    val colors = Theme.colors
    val direction = if (ltr) LayoutDirection.Ltr else LocalLayoutDirection.current
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        Row(
            modifier
                .fillMaxWidth()
                .clip(AppShape.Track)
                .background(colors.background, AppShape.Track)
                .padding(4.dp),
        ) {
            options.forEachIndexed { index, text ->
                Segment(text, icons.getOrNull(index), index == selected, { onSelect(index) }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Segment(text: String, icon: AppIcon?, active: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = Theme.colors
    val fill = if (active) colors.accent else Color.Transparent
    val ink = if (active) colors.onAccent else colors.textMuted
    Box(
        modifier
            .height(44.dp)
            .clip(AppShape.Segment)
            .background(fill, AppShape.Segment)
            .selectable(
                selected = active,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            AppText(text, style = AppType.label, color = ink, maxLines = 1)
            icon?.let { AppIconView(it, ink, size = 18.dp) }
        }
    }
}
