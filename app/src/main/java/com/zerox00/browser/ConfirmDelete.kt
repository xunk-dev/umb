package com.zerox00.browser

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.PillButton
import com.zerox00.browser.designsystem.components.PillStyle
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme

@Composable
fun ColumnScope.ConfirmDelete(
    title: String,
    subtitle: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    leading: @Composable () -> Unit = {},
) {
    leading()
    AppText(title, Modifier.fillMaxWidth(), AppType.title, align = TextAlign.Center)
    AppText(subtitle, Modifier.fillMaxWidth(), color = Theme.colors.textSecondary, align = TextAlign.Center)
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PillButton(stringResource(R.string.media_delete_action), onConfirm, Modifier.weight(1f), PillStyle.Ember, AppIcon.TRASH)
        PillButton(stringResource(R.string.editor_cancel), onCancel, Modifier.weight(1f), PillStyle.Light)
    }
}
