package com.zerox00.browser.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppSpace
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme

@Composable
fun ChipGrid(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    columns: Int,
    modifier: Modifier = Modifier,
    ltr: Boolean = false,
) {
    val direction = if (ltr) LayoutDirection.Ltr else LocalLayoutDirection.current
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.withIndex().chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { (index, text) -> Chip(text, index == selected, { onSelect(index) }, Modifier.weight(1f)) }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun Chip(text: String, active: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = Theme.colors
    val fill = if (active) colors.accent else colors.card
    val line = if (active) colors.accent else colors.cardBorder
    val ink = if (active) colors.onAccent else colors.textPrimary
    Box(
        modifier
            .height(AppSpace.Touch)
            .clip(AppShape.Chip)
            .background(fill, AppShape.Chip)
            .border(1.dp, line, AppShape.Chip)
            .selectable(
                selected = active,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        AppText(text, style = AppType.small, color = ink, maxLines = 1, align = TextAlign.Center)
    }
}

@Composable
fun RadioMark(selected: Boolean, modifier: Modifier = Modifier) {
    val colors = Theme.colors
    val width = if (selected) 6.dp else 2.dp
    val color = if (selected) colors.accent else colors.glassBorderActive
    Box(modifier.size(20.dp).border(width, color, AppShape.Round))
}
