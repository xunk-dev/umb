package com.zerox00.browser.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme

@Composable
fun StatusPill(text: String, on: Boolean, modifier: Modifier = Modifier) {
    val colors = Theme.colors
    val fill = if (on) colors.accent.copy(alpha = 0.16f) else colors.glassFillActive
    val ink = if (on) colors.accentBright else colors.textMuted
    AppText(
        text,
        modifier.background(fill, AppShape.Pill).padding(horizontal = 12.dp, vertical = 5.dp),
        AppType.small,
        ink,
        maxLines = 1,
    )
}
