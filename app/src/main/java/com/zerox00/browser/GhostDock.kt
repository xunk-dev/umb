package com.zerox00.browser

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.sites.SiteDefaults
import com.zerox00.browser.web.BrowserActivity

@Composable
internal fun GhostDock(open: (SettingsPage) -> Unit) {
    val context = LocalContext.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(AppShape.Hub)
            .background(Theme.colors.card, AppShape.Hub)
            .padding(6.dp),
    ) {
        DockAction(AppIcon.SETTINGS, stringResource(R.string.ghost_manual_title), Modifier.weight(1f)) {
            open(SettingsPage.GHOST_MANUAL)
        }
        DockAction(AppIcon.SITES, stringResource(R.string.ghost_dock_sites), Modifier.weight(1f)) {
            open(SettingsPage.GHOST_SITES)
        }
        DockAction(AppIcon.ROTATE, stringResource(R.string.ghost_identity), Modifier.weight(1f)) {
            open(SettingsPage.GHOST_IDENTITY)
        }
        DockAction(AppIcon.SELF_CHECK, stringResource(R.string.ghost_dock_check), Modifier.weight(1f)) {
            context.startActivity(BrowserActivity.intent(context, SiteDefaults.CHECK))
        }
    }
}

@Composable
private fun DockAction(icon: AppIcon, label: String, modifier: Modifier, onClick: () -> Unit) {
    val colors = Theme.colors
    Column(
        modifier
            .height(60.dp)
            .clip(AppShape.Button)
            .clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        AppIconView(icon, colors.textSecondary, size = 22.dp)
        AppText(label, style = AppType.caption, color = colors.textSecondary, maxLines = 1)
    }
}
