package com.zerox00.browser

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.zerox00.browser.designsystem.components.HubRow
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.sites.SiteDefaults
import com.zerox00.browser.web.BrowserActivity

@Composable
internal fun SelfCheckRow(divider: Boolean = false) {
    val context = LocalContext.current
    HubRow(AppIcon.SELF_CHECK, stringResource(R.string.selfcheck_title), divider = divider, onClick = {
        context.startActivity(BrowserActivity.intent(context, SiteDefaults.CHECK))
    })
}
