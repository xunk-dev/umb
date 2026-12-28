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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.ghost.GhostProfile
import java.util.Locale

@Composable
internal fun GhostFacts(profile: GhostProfile, onLocation: () -> Unit, onSheet: (PrivacySheet) -> Unit) {
    val real = stringResource(R.string.ghost_platform_real)
    val rtc = listOf(R.string.ghost_webrtc_normal, R.string.ghost_webrtc_hide, R.string.ghost_webrtc_off)
    val calls = stringResource(rtc[if (profile.on) rtcMode(profile) else 0])
    val print = stringResource(if (profile.on && profile.noise) R.string.ghost_noise_on else R.string.ghost_noise_off)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Fact(AppIcon.PIN, stringResource(R.string.ghost_spot), locationValue(profile), Modifier.weight(1f), onLocation)
            Fact(AppIcon.GLOBE, stringResource(R.string.ghost_fact_lang_time), langValue(profile, real), Modifier.weight(1f)) {
                onSheet(PrivacySheet.LANG)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Fact(AppIcon.CALL, stringResource(R.string.ghost_calls), calls, Modifier.weight(1f)) { onSheet(PrivacySheet.RTC) }
            Fact(AppIcon.FINGERPRINT, stringResource(R.string.ghost_fingerprint), print, Modifier.weight(1f)) {
                onSheet(PrivacySheet.NOISE)
            }
        }
    }
}

@Composable
private fun locationValue(profile: GhostProfile): String {
    val mode = if (profile.on) modeOf(profile) else 0
    return when (mode) {
        0 -> stringResource(R.string.ghost_location_real)
        1 -> placeName(profile, mode)
        else -> stringResource(R.string.ghost_location_denied)
    }
}

@Composable
private fun langValue(profile: GhostProfile, real: String): String {
    if (!profile.on) return real
    val locale = LocalConfiguration.current.locales[0]
    val clean = profile.clean()
    val lang = if (clean.lang.isEmpty()) real else Locale.forLanguageTag(clean.lang).getDisplayLanguage(locale)
    return "$lang · ${zoneTime(clean.zone).isolated()}"
}

@Composable
private fun Fact(icon: AppIcon, title: String, value: String, modifier: Modifier, onClick: () -> Unit) {
    val colors = Theme.colors
    Row(
        modifier
            .height(72.dp)
            .clip(AppShape.Bar)
            .background(colors.card, AppShape.Bar)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIconView(icon, colors.accentBright, size = 26.dp)
        Column {
            AppText(title, style = AppType.caption, color = colors.textMuted, maxLines = 1)
            AppText(value, style = AppType.rowTitle, maxLines = 2)
        }
    }
}
