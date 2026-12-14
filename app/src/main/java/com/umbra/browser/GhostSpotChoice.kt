package com.umbra.browser

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.ChipGrid
import com.umbra.browser.designsystem.components.FieldRow
import com.umbra.browser.designsystem.components.HubRows
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.ghost.GhostProfile
import com.umbra.browser.ghost.GhostSpot
import java.util.Locale

@Composable
internal fun SpotChoice(profile: GhostProfile, change: (GhostProfile) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val countries = GhostSpot.COUNTRIES
    ChipGrid(
        countries.map { Locale("", it.code).getDisplayCountry(locale) },
        countries.indexOfFirst { it.spot == profile.spot },
        { index ->
            val c = countries[index]
            change(profile.copy(spot = c.spot, zone = c.zone, lang = c.lang, geo = false))
        },
        columns = 3,
    )
    HubRows {
        FieldRow(
            AppIcon.GLOBE, stringResource(R.string.ghost_spot), profile.spot, { change(profile.copy(spot = it.take(40))) },
            hint = stringResource(R.string.ghost_spot_field), divider = false,
        )
    }
    AppText(stringResource(R.string.ghost_spot_hint), style = AppType.small, color = Theme.colors.textMuted)
}
