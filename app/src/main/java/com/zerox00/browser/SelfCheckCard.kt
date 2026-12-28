package com.zerox00.browser

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.GlassButton
import com.zerox00.browser.designsystem.components.HighlightCard
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.sites.SiteDefaults
import com.zerox00.browser.web.BrowserActivity

@Composable
fun SelfCheckCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    HighlightCard(modifier) {
        AppIconView(AppIcon.SELF_CHECK, Theme.colors.accentBright, size = 32.dp)
        Column {
            AppText(stringResource(R.string.selfcheck_title), style = AppType.title)
            AppText(stringResource(R.string.selfcheck_body), Modifier.padding(top = 4.dp), style = AppType.small, color = Theme.colors.textSecondary)
        }
        GlassButton(
            stringResource(R.string.selfcheck_start),
            { context.startActivity(BrowserActivity.intent(context, SiteDefaults.CHECK)) },
            primary = true,
        )
    }
}
