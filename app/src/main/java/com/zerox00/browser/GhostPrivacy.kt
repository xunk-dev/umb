package com.zerox00.browser

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.BackHeader
import com.zerox00.browser.designsystem.components.GroupLabel
import com.zerox00.browser.designsystem.components.HubRow
import com.zerox00.browser.designsystem.components.HubRows
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.ghost.GhostProfile
import java.util.Formatter
import java.util.Locale
import kotlinx.coroutines.delay

private const val MINUTE_MS = 60_000L

@Composable
fun GhostPrivacy(onBack: () -> Unit, open: (SettingsPage) -> Unit) {
    val editor = rememberGhostEditor()
    var sheet by remember { mutableStateOf<PrivacySheet?>(null) }
    BackHeader(stringResource(R.string.ghost_privacy_title), stringResource(R.string.common_back), onBack)
    LocationSection(editor)
    GroupLabel(stringResource(R.string.ghost_faces))
    PrivacyTiles(editor.profile) { sheet = it }
    GhostWarnings(editor.profile)
    IdentityRows(open)
    ExpandNote(R.string.ghost_privacy_short, listOf(R.string.ghost_apply))
    sheet?.let { shown -> OverlaySlot { PrivacySheetHost(shown, editor) { sheet = null } } }
}

@Composable
private fun IdentityRows(open: (SettingsPage) -> Unit) {
    HubRows {
        HubRow(
            AppIcon.SHUFFLE, stringResource(R.string.ghost_identity),
            onClick = { open(SettingsPage.GHOST_IDENTITY) }, subtitle = stringResource(R.string.ghost_identity_sub),
        )
        HubRow(
            AppIcon.PHONE, stringResource(R.string.ghost_sites), divider = false,
            onClick = { open(SettingsPage.GHOST_SITES) }, subtitle = stringResource(R.string.ghost_sites_sub),
        )
    }
}

@Composable
private fun PrivacyTiles(profile: GhostProfile, open: (PrivacySheet) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val clean = profile.clean()
    val real = stringResource(R.string.ghost_platform_real)
    val lang = if (clean.lang.isEmpty()) real else Locale.forLanguageTag(clean.lang).getDisplayLanguage(locale)
    val city = if (clean.zone.isEmpty()) real else clean.zone.substringAfterLast('/').replace('_', ' ')
    val rtc = listOf(R.string.ghost_webrtc_normal, R.string.ghost_webrtc_hide, R.string.ghost_webrtc_off)[rtcMode(profile)]
    val noise = if (profile.noise) R.string.ghost_noise_on else R.string.ghost_noise_off
    TileRow {
        Tile(AppIcon.LANG, stringResource(R.string.ghost_lang), lang, clean.lang.isolated(), it) { open(PrivacySheet.LANG) }
        Tile(AppIcon.CLOCK, stringResource(R.string.ghost_time), zoneTime(clean.zone), city, it) { open(PrivacySheet.ZONE) }
    }
    TileRow {
        Tile(AppIcon.MIC, stringResource(R.string.ghost_calls), stringResource(rtc), "WebRTC", it) { open(PrivacySheet.RTC) }
        Tile(AppIcon.EYE, stringResource(R.string.ghost_fingerprint), stringResource(noise), stringResource(R.string.ghost_noise_sub), it) {
            open(PrivacySheet.NOISE)
        }
    }
}

@Composable
private fun TileRow(content: @Composable (Modifier) -> Unit) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        content(Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
private fun Tile(icon: AppIcon, title: String, value: String, detail: String, modifier: Modifier, onClick: () -> Unit) {
    val colors = Theme.colors
    val tint = lerp(colors.card, colors.accent, 0.18f)
    Box(
        modifier
            .clip(AppShape.Hub)
            .background(Brush.linearGradient(listOf(tint, colors.card)))
            .border(1.dp, colors.cardBorder, AppShape.Hub)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        AppIconView(icon, colors.accentBright, Modifier.align(Alignment.TopEnd).padding(8.dp).alpha(0.1f), size = 76.dp)
        Column(Modifier.padding(16.dp)) {
            AppIconView(icon, colors.accentBright, Modifier.size(28.dp), size = 28.dp)
            AppText(title, Modifier.padding(top = 16.dp), AppType.small, colors.textMuted, maxLines = 1)
            AppText(value, style = AppType.heading, maxLines = 2)
            AppText(detail, style = AppType.caption, color = colors.textMuted, maxLines = 1)
        }
    }
}

@Composable
internal fun zoneTime(zone: String): String {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(MINUTE_MS - value % MINUTE_MS)
        }
    }
    val zoneId = zone.ifEmpty { null }
    return DateUtils.formatDateRange(context, Formatter(StringBuilder(), locale), now, now, DateUtils.FORMAT_SHOW_TIME, zoneId).toString()
}

internal fun rtcMode(profile: GhostProfile): Int = when {
    profile.rtcBlock -> 2
    profile.rtc -> 1
    else -> 0
}
