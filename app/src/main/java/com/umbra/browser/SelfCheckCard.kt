package com.umbra.browser

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.GlassButton
import com.umbra.browser.designsystem.components.HighlightCard
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.icons.AppIconView
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.web.BrowserActivity

private const val CHECK_SITE = "check"

@Composable
fun SelfCheckCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    HighlightCard(modifier) {
        AppIconView(AppIcon.SHIELD, Theme.colors.accentBright, size = 32.dp)
        Column {
            AppText(stringResource(R.string.selfcheck_title), style = AppType.title)
            AppText(stringResource(R.string.selfcheck_body), Modifier.padding(top = 4.dp), style = AppType.small, color = Theme.colors.textSecondary)
        }
        GlassButton(
            stringResource(R.string.selfcheck_start),
            { context.startActivity(BrowserActivity.intent(context, CHECK_SITE)) },
            primary = true,
        )
    }
}
