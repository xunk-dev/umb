package com.zerox00.browser.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.Palette
import com.zerox00.browser.designsystem.theme.Theme

val CardPadding = PaddingValues(16.dp)
val RowsPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)

@Composable
fun SurfaceCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = CardPadding,
    spacing: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = Theme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(AppShape.Card)
            .background(colors.card, AppShape.Card)
            .border(1.dp, colors.cardBorder, AppShape.Card)
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}

@Composable
fun HighlightCard(
    modifier: Modifier = Modifier,
    spacing: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = Theme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(AppShape.Hero)
            .background(colors.card, AppShape.Hero)
            .drawBehind { cornerGlow() }
            .border(1.dp, colors.accent.copy(alpha = 0.4f), AppShape.Hero)
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}

private fun DrawScope.cornerGlow() {
    val reach = 240.dp.toPx()
    val brush = Brush.radialGradient(listOf(Palette.CrimsonDeep, Color.Transparent), Offset.Zero, reach)
    scale(1f, 180f / 240f, Offset.Zero) { drawCircle(brush, reach, Offset.Zero) }
}
