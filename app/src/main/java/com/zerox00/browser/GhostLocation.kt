package com.zerox00.browser

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.HubButton
import com.zerox00.browser.designsystem.components.SegmentedControl
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.ghost.GhostProfile
import com.zerox00.browser.ghost.GhostSpot
import java.util.Locale

private const val REAL = 0
private const val FIXED = 1
private const val DENIED = 2

internal fun modeOf(profile: GhostProfile): Int = when {
    profile.geo -> DENIED
    profile.spot.isNotBlank() -> FIXED
    else -> REAL
}

@Composable
internal fun LocationSection(editor: GhostEditor) {
    var picking by remember { mutableStateOf(false) }
    val mode = modeOf(editor.profile)
    LocationCard(editor.profile, mode) { picking = true }
    SegmentedControl(
        listOf(R.string.ghost_location_real, R.string.ghost_location_fixed, R.string.ghost_location_denied).map { stringResource(it) },
        mode,
        { picked ->
            when (picked) {
                REAL -> editor.change(editor.profile.copy(geo = false, spot = ""))
                DENIED -> editor.change(editor.profile.copy(geo = true))
                else -> {
                    editor.change(editor.profile.copy(geo = false))
                    picking = true
                }
            }
        },
        icons = listOf(AppIcon.PHONE, AppIcon.GLOBE, AppIcon.LOCK),
        stretch = true,
    )
    if (picking) OverlaySlot { SpotSheet(editor) { picking = false } }
}

@Composable
private fun LocationCard(profile: GhostProfile, mode: Int, onPick: () -> Unit) {
    val colors = Theme.colors
    val target = if (mode == FIXED) GhostSpot.parse(profile.spot) else null
    val country = GhostSpot.COUNTRIES.firstOrNull { mode == FIXED && it.spot == profile.spot }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(AppShape.Hero)
            .background(colors.card)
            .border(1.dp, colors.cardBorder, AppShape.Hero),
    ) {
        Box(Modifier.fillMaxWidth()) {
            GhostGlobe(target, Modifier.fillMaxWidth().height(250.dp))
            if (country != null) CountryStamp(country.code, Modifier.align(Alignment.TopStart))
        }
        PlaceRow(profile, mode, onPick)
    }
}

@Composable
private fun CountryStamp(code: String, modifier: Modifier) {
    val ink = Theme.colors.accentBright.copy(alpha = 0.75f)
    Box(
        modifier
            .padding(14.dp)
            .size(56.dp)
            .rotate(-14f)
            .border(2.dp, ink, AppShape.Round)
            .padding(4.dp)
            .border(1.dp, ink, AppShape.Round),
        contentAlignment = Alignment.Center,
    ) {
        AppText(code, style = AppType.heading.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp), color = ink, maxLines = 1)
    }
}

@Composable
private fun PlaceRow(profile: GhostProfile, mode: Int, onPick: () -> Unit) {
    val colors = Theme.colors
    val lead = listOf(R.string.ghost_real_lead, R.string.ghost_sees_lead, R.string.ghost_denied_lead)[mode]
    Row(
        Modifier.fillMaxWidth().padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            AppText(stringResource(lead), style = AppType.small, color = colors.textMuted)
            AppText(placeName(profile, mode), style = AppType.heading.copy(fontSize = 22.sp, lineHeight = 30.sp), maxLines = 2)
            when (mode) {
                REAL -> AppText(stringResource(R.string.ghost_location_real_note), style = AppType.small, color = colors.textMuted)
                DENIED -> AppText(stringResource(R.string.ghost_geo_hint), style = AppType.small, color = colors.textMuted)
                else -> AppText(profile.spot.isolated(), style = AppType.small, color = colors.textMuted, maxLines = 1)
            }
            if (mode == FIXED && GhostSpot.parse(profile.spot) == null) {
                AppText(stringResource(R.string.ghost_invalid_spot), style = AppType.small, color = colors.accentBright)
            }
        }
        if (mode == FIXED) HubButton(stringResource(R.string.ghost_change_country), onPick)
    }
}

@Composable
internal fun placeName(profile: GhostProfile, mode: Int): String {
    if (mode == REAL) return stringResource(R.string.ghost_real_place)
    if (mode == DENIED) return stringResource(R.string.ghost_denied_place)
    val locale = LocalConfiguration.current.locales[0]
    val country = GhostSpot.COUNTRIES.firstOrNull { it.spot == profile.spot }
        ?: return stringResource(R.string.ghost_location_custom)
    return Locale("", country.code).getDisplayCountry(locale)
}

@Composable
private fun SpotSheet(editor: GhostEditor, onClose: () -> Unit) {
    BottomSheet(onClose) {
        val close = LocalSheetClose.current
        AppText(stringResource(R.string.ghost_spot), Modifier.fillMaxWidth(), AppType.heading)
        SpotChoice(editor.profile, editor::change)
        if (editor.profile.spot.isNotBlank() && GhostSpot.parse(editor.profile.spot) == null) {
            AppText(stringResource(R.string.ghost_invalid_spot), style = AppType.small, color = Theme.colors.accentBright)
        }
        HubButton(stringResource(R.string.common_done), { close(onClose) }, Modifier.fillMaxWidth())
    }
}
