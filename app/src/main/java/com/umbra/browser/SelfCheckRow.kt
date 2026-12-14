package com.umbra.browser

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.umbra.browser.designsystem.components.HubRow
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.web.BrowserActivity

private const val CHECK_SITE = "check"

@Composable
internal fun SelfCheckRow(divider: Boolean = false) {
    val context = LocalContext.current
    HubRow(AppIcon.EYE, stringResource(R.string.selfcheck_title), divider = divider, onClick = {
        context.startActivity(BrowserActivity.intent(context, CHECK_SITE))
    })
}
