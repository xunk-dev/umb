package com.umbra.browser

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.BackHeader
import com.umbra.browser.designsystem.components.FieldRow
import com.umbra.browser.designsystem.components.GroupLabel
import com.umbra.browser.designsystem.components.HubButton
import com.umbra.browser.designsystem.components.HubRow
import com.umbra.browser.designsystem.components.HubRows
import com.umbra.browser.designsystem.components.HubToggleRow
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.ghost.GhostPresets
import com.umbra.browser.ghost.GhostProfile

@Composable
fun GhostPrivacy(onBack: () -> Unit, open: (SettingsPage) -> Unit) {
    val editor = rememberGhostEditor()
    val profile = editor.profile
    val change = editor::change
    BackHeader(stringResource(R.string.ghost_privacy_title), stringResource(R.string.common_back), onBack)
    HubRows {
        FieldRow(AppIcon.LANG, stringResource(R.string.ghost_lang), profile.lang, { change(profile.copy(lang = it)) }, hint = "en-US")
        FieldRow(
            AppIcon.CLOCK, stringResource(R.string.ghost_zone), profile.zone, { change(profile.copy(zone = it.trim())) },
            hint = stringResource(R.string.ghost_zone_hint), divider = false,
        )
    }
    AppText(stringResource(R.string.ghost_zone_note), style = AppType.small, color = Theme.colors.textMuted)
    GroupLabel(stringResource(R.string.ghost_spot))
    SpotChoice(profile, change)
    PrivacyToggles(profile, change)
    HubRows {
        HubRow(AppIcon.SHUFFLE, stringResource(R.string.ghost_identity), onClick = { open(SettingsPage.GHOST_IDENTITY) })
        HubRow(AppIcon.PHONE, stringResource(R.string.ghost_sites), divider = false, onClick = { open(SettingsPage.GHOST_SITES) })
    }
    GhostWarnings(profile)
    AppText(stringResource(R.string.ghost_apply), style = AppType.small, color = Theme.colors.textMuted)
    HubButton(stringResource(R.string.common_done), onBack, Modifier.fillMaxWidth(), icon = AppIcon.CHECK)
}

@Composable
private fun PrivacyToggles(profile: GhostProfile, change: (GhostProfile) -> Unit) {
    val desktop = GhostPresets.isDesktop(profile.platform)
    HubRows {
        HubToggleRow(
            AppIcon.GLOBE, stringResource(R.string.ghost_geo), profile.geo, { change(profile.copy(geo = it)) },
            subtitle = stringResource(R.string.ghost_geo_hint),
        )
        if (desktop) {
            HubToggleRow(
                AppIcon.PHONE, stringResource(R.string.ghost_touch), profile.hideTouch, { change(profile.copy(hideTouch = it)) },
                subtitle = stringResource(R.string.ghost_touch_sub),
            )
        }
        HubToggleRow(
            AppIcon.EYE, stringResource(R.string.ghost_rtc), profile.rtc && !profile.rtcBlock,
            { change(profile.copy(rtc = it, rtcBlock = profile.rtcBlock && !it)) }, subtitle = stringResource(R.string.ghost_rtc_sub),
        )
        HubToggleRow(
            AppIcon.LOCK, stringResource(R.string.ghost_rtc_block), profile.rtcBlock,
            { change(profile.copy(rtcBlock = it, rtc = profile.rtc && !it)) }, subtitle = stringResource(R.string.ghost_rtc_block_sub),
        )
        HubToggleRow(
            AppIcon.SOUNDS, stringResource(R.string.ghost_noise), profile.noise, { change(profile.copy(noise = it)) },
            divider = false, subtitle = stringResource(R.string.ghost_noise_sub),
        )
    }
    val notes = listOfNotNull(
        R.string.ghost_touch_hint.takeIf { desktop },
        R.string.ghost_rtc_hint,
        R.string.ghost_rtc_block_hint,
        R.string.ghost_noise_hint,
    )
    notes.forEach { AppText(stringResource(it), style = AppType.small, color = Theme.colors.textMuted) }
}
