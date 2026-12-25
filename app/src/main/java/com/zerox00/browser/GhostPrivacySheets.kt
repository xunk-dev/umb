package com.zerox00.browser

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.ChipGrid
import com.zerox00.browser.designsystem.components.FieldRow
import com.zerox00.browser.designsystem.components.HubButton
import com.zerox00.browser.designsystem.components.HubRows
import com.zerox00.browser.designsystem.components.HubToggleRow
import com.zerox00.browser.designsystem.components.SegmentedControl
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.ghost.GhostPresets
import com.zerox00.browser.ghost.GhostProfile
import com.zerox00.browser.ghost.GhostSpot
import com.zerox00.browser.web.ProxyRoute
import com.zerox00.browser.web.VpnGuard
import java.util.Locale

internal enum class PrivacySheet(val title: Int) {
    LANG(R.string.ghost_lang),
    ZONE(R.string.ghost_zone),
    RTC(R.string.ghost_webrtc),
    NOISE(R.string.ghost_fingerprint),
}

@Composable
internal fun PrivacySheetHost(sheet: PrivacySheet, editor: GhostEditor, onClose: () -> Unit) {
    BottomSheet(onClose) {
        val close = LocalSheetClose.current
        AppText(stringResource(sheet.title), Modifier.fillMaxWidth(), AppType.heading)
        when (sheet) {
            PrivacySheet.LANG -> LangContent(editor.profile, editor::change)
            PrivacySheet.ZONE -> ZoneContent(editor.profile, editor::change)
            PrivacySheet.RTC -> RtcContent(editor.profile, editor::change)
            PrivacySheet.NOISE -> NoiseContent(editor.profile, editor::change)
        }
        HubButton(stringResource(R.string.common_done), { close(onClose) }, Modifier.fillMaxWidth())
    }
}

@Composable
private fun LangContent(profile: GhostProfile, change: (GhostProfile) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val langs = listOf("") + GhostSpot.COUNTRIES.map { it.lang }.distinct()
    val real = stringResource(R.string.ghost_platform_real)
    ChipGrid(
        langs.map { if (it.isEmpty()) real else Locale.forLanguageTag(it).getDisplayName(locale) },
        langs.indexOf(profile.lang),
        { change(profile.copy(lang = langs[it])) },
        columns = 2,
    )
    HubRows {
        FieldRow(AppIcon.LANG, stringResource(R.string.ghost_lang), profile.lang, { change(profile.copy(lang = it)) }, hint = "en-US", divider = false)
    }
    if (profile.lang.isNotBlank() && profile.clean().lang.isEmpty()) Invalid(R.string.ghost_invalid_lang)
}

@Composable
private fun ZoneContent(profile: GhostProfile, change: (GhostProfile) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val zones = listOf("") + GhostSpot.COUNTRIES.map { it.zone }
    val names = listOf(stringResource(R.string.ghost_platform_real)) +
        GhostSpot.COUNTRIES.map { Locale("", it.code).getDisplayCountry(locale) }
    ChipGrid(names, zones.indexOf(profile.zone), { change(profile.copy(zone = zones[it])) }, columns = 2)
    HubRows {
        FieldRow(
            AppIcon.CLOCK, stringResource(R.string.ghost_zone), profile.zone, { change(profile.copy(zone = it.trim())) },
            hint = stringResource(R.string.ghost_zone_hint), divider = false,
        )
    }
    if (profile.zone.isNotBlank() && profile.clean().zone.isEmpty()) Invalid(R.string.ghost_invalid_zone)
}

@Composable
private fun RtcContent(profile: GhostProfile, change: (GhostProfile) -> Unit) {
    val mode = rtcMode(profile)
    val relayed = ProxyRoute.wanted() || VpnGuard.enabled
    val normal = if (relayed) R.string.ghost_webrtc_forced_note else R.string.ghost_webrtc_normal_note
    val notes = listOf(normal, R.string.ghost_rtc_sub, R.string.ghost_rtc_block_sub)
    SegmentedControl(
        listOf(R.string.ghost_webrtc_normal, R.string.ghost_webrtc_hide, R.string.ghost_webrtc_off).map { stringResource(it) },
        mode,
        { change(profile.copy(rtc = it == 1, rtcBlock = it == 2)) },
    )
    ExpandNote(notes[mode], listOf(R.string.ghost_rtc_hint, R.string.ghost_rtc_block_hint))
}

@Composable
private fun NoiseContent(profile: GhostProfile, change: (GhostProfile) -> Unit) {
    val desktop = GhostPresets.isDesktop(profile.platform)
    HubRows {
        HubToggleRow(
            AppIcon.SOUNDS, stringResource(R.string.ghost_noise), profile.noise, { change(profile.copy(noise = it)) },
            divider = desktop, subtitle = stringResource(R.string.ghost_noise_sub),
        )
        if (desktop) {
            HubToggleRow(
                AppIcon.PHONE, stringResource(R.string.ghost_touch), profile.hideTouch, { change(profile.copy(hideTouch = it)) },
                divider = false, subtitle = stringResource(R.string.ghost_touch_sub),
            )
        }
    }
    val touch = R.string.ghost_touch_hint.takeIf { desktop }
    ExpandNote(R.string.ghost_noise_sub, listOfNotNull(R.string.ghost_noise_hint, touch))
}

@Composable
private fun Invalid(text: Int) {
    AppText(stringResource(text), style = AppType.small, color = Theme.colors.accentBright)
}
