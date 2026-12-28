package com.zerox00.browser.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme

@Composable
fun SectionTitle(icon: AppIcon, text: String, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        AppIconView(icon, Theme.colors.accentBright, size = 20.dp)
        AppText(text, style = AppType.heading)
    }
}

@Composable
fun CardTitle(text: String, modifier: Modifier = Modifier) {
    AppText(text, modifier, style = AppType.section)
}
