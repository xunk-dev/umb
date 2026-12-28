package com.zerox00.browser.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme

@Composable
fun CountBadge(text: String, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    val colors = Theme.colors
    Box(
        modifier
            .defaultMinSize(minWidth = size)
            .height(size)
            .background(colors.accent, AppShape.Pill)
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        AppText(text, style = AppType.caption, color = colors.onAccent, maxLines = 1)
    }
}
