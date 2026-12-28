package com.zerox00.browser

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme

@Composable
fun TitleBar(title: String, addLabel: String, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        val colors = Theme.colors
        AppText(title, style = AppType.brand, color = colors.textPrimary)
        Box(
            Modifier.size(44.dp).background(colors.glassFill, AppShape.Round).border(1.dp, colors.glassBorderActive, AppShape.Round)
                .semantics { contentDescription = addLabel }.press(onAdd),
            contentAlignment = Alignment.Center,
        ) {
            AppText("+", style = HomeType.plus, color = colors.textPrimary)
        }
    }
}
