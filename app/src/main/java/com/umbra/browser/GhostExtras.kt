package com.umbra.browser

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.GroupLabel
import com.umbra.browser.designsystem.components.HubRows
import com.umbra.browser.designsystem.components.HubToggleRow
import com.umbra.browser.designsystem.components.SegmentedControl
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.ghost.GhostStore
import com.umbra.browser.web.SiteProfile

private val ROTATE_CHOICES = listOf(
    0 to R.string.ghost_rotate_off,
    1 to R.string.ghost_rotate_daily,
    7 to R.string.ghost_rotate_weekly,
    30 to R.string.ghost_rotate_monthly,
)

@Composable
internal fun GhostRotationRow(store: GhostStore) {
    var days by remember { mutableStateOf(store.rotateDays()) }
    var clears by remember { mutableStateOf(store.rotateClears()) }
    GroupLabel(stringResource(R.string.ghost_rotate))
    SegmentedControl(
        ROTATE_CHOICES.map { stringResource(it.second) },
        ROTATE_CHOICES.indexOfFirst { it.first == days },
        {
            store.setRotateDays(ROTATE_CHOICES[it].first)
            days = ROTATE_CHOICES[it].first
        },
    )
    AppText(stringResource(R.string.ghost_rotate_hint), style = AppType.small, color = Theme.colors.textMuted)
    HubRows {
        HubToggleRow(AppIcon.CLOCK, stringResource(R.string.ghost_rotate_clear), clears, {
            store.setRotateClears(it)
            clears = it
        }, divider = false)
    }
    AppText(stringResource(R.string.ghost_rotate_clear_hint), style = AppType.small, color = Theme.colors.textMuted)
    if (clears) AppText(stringResource(R.string.accounts_rotate_warning), style = AppType.small, color = Theme.colors.accentBright)
}

@Composable
internal fun GhostIsolation(store: GhostStore) {
    var on by remember { mutableStateOf(store.isolate) }
    HubRows {
        HubToggleRow(AppIcon.LAYERS, stringResource(R.string.ghost_isolate), on, {
            store.isolate = it
            on = it
        }, divider = false)
    }
    AppText(stringResource(R.string.ghost_isolate_hint), style = AppType.small, color = Theme.colors.textMuted)
    if (!SiteProfile.supported()) AppText(stringResource(R.string.ghost_isolate_missing), style = AppType.small, color = Theme.colors.textMuted)
}
