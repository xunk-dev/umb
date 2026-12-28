package com.zerox00.browser.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.Theme

@Composable
fun HeroPanel(
    modifier: Modifier = Modifier,
    glow: Boolean = true,
    spacing: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = Theme.colors
    val edge = if (glow) colors.accent.copy(alpha = 0.4f) else colors.cardBorder
    Column(
        modifier
            .fillMaxWidth()
            .clip(AppShape.Hub)
            .background(colors.card, AppShape.Hub)
            .drawBehind {
                if (glow) {
                    val brush = Brush.radialGradient(
                        listOf(colors.accent.copy(alpha = 0.32f), Color.Transparent),
                        Offset(size.width / 2f, 0f),
                        size.width * 0.75f,
                    )
                    drawRect(brush)
                }
            }
            .border(1.dp, edge, AppShape.Hub)
            .padding(horizontal = 14.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}
