package com.zerox00.browser

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.GroupLabel
import com.zerox00.browser.designsystem.components.HubRows
import com.zerox00.browser.designsystem.components.HubToggleRow
import com.zerox00.browser.designsystem.components.SegmentedControl
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.ghost.GhostStore
import com.zerox00.browser.web.SiteProfile

private val ROTATE_CHOICES = listOf(
    0 to R.string.ghost_rotate_off,
    1 to R.string.ghost_rotate_daily,
    7 to R.string.ghost_rotate_weekly,
    30 to R.string.ghost_rotate_monthly,
)

@Composable
internal fun IdentityOptions(store: GhostStore) {
    var days by remember { mutableStateOf(store.rotateDays()) }
    var clears by remember { mutableStateOf(store.rotateClears()) }
    RotationPicker(days) {
        store.setRotateDays(it)
        days = it
    }
    IdentityToggles(store, clears) {
        store.setRotateClears(it)
        clears = it
    }
    if (clears) WarningLine(R.string.accounts_rotate_warning)
    if (!SiteProfile.supported()) WarningLine(R.string.ghost_isolate_missing)
    ExpandNote(
        R.string.ghost_privacy_short,
        listOf(R.string.ghost_identity_hint, R.string.ghost_rotate_hint, R.string.ghost_rotate_clear_hint, R.string.ghost_isolate_hint),
    )
}

@Composable
private fun RotationPicker(days: Int, onPick: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        AppIconView(AppIcon.CLOCK, Theme.colors.accentBright, Modifier.size(18.dp), size = 18.dp)
        GroupLabel(stringResource(R.string.ghost_rotate))
    }
    SegmentedControl(
        ROTATE_CHOICES.map { stringResource(it.second) },
        ROTATE_CHOICES.indexOfFirst { it.first == days },
        { onPick(ROTATE_CHOICES[it].first) },
    )
}

@Composable
private fun IdentityToggles(store: GhostStore, clears: Boolean, onClears: (Boolean) -> Unit) {
    var isolate by remember { mutableStateOf(store.isolate) }
    HubRows {
        HubToggleRow(
            AppIcon.DOOR, stringResource(R.string.ghost_rotate_clear), clears, onClears,
            subtitle = stringResource(R.string.ghost_rotate_clear_sub),
        )
        HubToggleRow(AppIcon.COOKIE, stringResource(R.string.ghost_isolate), isolate, {
            store.isolate = it
            isolate = it
        }, divider = false, subtitle = stringResource(R.string.ghost_isolate_sub))
    }
}

@Composable
private fun WarningLine(text: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        AppIconView(AppIcon.WARN, Theme.colors.accentBright, Modifier.size(18.dp), size = 18.dp)
        AppText(stringResource(text), Modifier.weight(1f), AppType.small, Theme.colors.accentBright, maxLines = 5)
    }
}
