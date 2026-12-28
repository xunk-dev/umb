package com.zerox00.browser.replay

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.GlassButton
import com.zerox00.browser.designsystem.theme.AppType

@Composable
internal fun ReportView(report: String) {
    var open by remember(report) { mutableStateOf(false) }
    val label = if (open) R.string.replay_report_hide else R.string.replay_report_show
    GlassButton(stringResource(label), { open = !open })
    if (open) {
        AppText(report, Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState()), style = AppType.caption, maxLines = 60)
    }
}
