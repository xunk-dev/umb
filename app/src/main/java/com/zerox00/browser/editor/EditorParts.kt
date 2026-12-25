package com.zerox00.browser.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme

@Composable
fun Labeled(label: Int, content: @Composable () -> Unit) {
    Column(Modifier.padding(top = 14.dp)) {
        AppText(stringResource(label), Modifier.padding(bottom = 6.dp), AppType.caption, Theme.colors.textMuted)
        content()
    }
}
