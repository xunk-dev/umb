package com.zerox00.browser.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.Theme

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    active: Boolean = false,
    shape: Shape = AppShape.Tile,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = Theme.colors
    val fill = if (active) colors.glassFillActive else colors.glassFill
    val border = if (active) colors.glassBorderActive else colors.glassBorder
    val base = modifier
        .clip(shape)
        .background(fill, shape)
        .border(1.dp, border, shape)
    val styled = if (active) base.accentEdge(colors.accentBright, colors.accentGlow) else base
    Box(modifier = styled, content = content)
}
