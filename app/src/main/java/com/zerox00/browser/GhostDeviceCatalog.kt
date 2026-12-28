package com.zerox00.browser

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.BackHeader
import com.zerox00.browser.designsystem.components.ChipGrid
import com.zerox00.browser.designsystem.components.DeviceArt
import com.zerox00.browser.designsystem.components.HeroPanel
import com.zerox00.browser.designsystem.components.HubButton
import com.zerox00.browser.designsystem.components.HubRows
import com.zerox00.browser.designsystem.components.RadioMark
import com.zerox00.browser.designsystem.components.SegmentedControl
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.theme.AppSpace
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.ghost.GhostDevice
import com.zerox00.browser.ghost.GhostDevices
import com.zerox00.browser.ghost.GhostPresets
import com.zerox00.browser.ghost.GhostProfile

private val TIER_LABELS = listOf(
    "" to R.string.ghost_tier_all,
    GhostDevices.PRO to R.string.ghost_tier_pro,
    GhostDevices.MID to R.string.ghost_tier_mid,
)

@Composable
fun DeviceCatalog(onBack: () -> Unit) {
    val editor = rememberGhostEditor()
    val profile = editor.profile
    BackHeader(stringResource(R.string.ghost_catalog), stringResource(R.string.common_back), onBack)
    if (GhostDevices.all.isEmpty()) return
    var pick by remember { mutableStateOf(GhostDevices.find(profile.preset)?.id.orEmpty()) }
    CatalogPicker(pick, { GhostPresets.apply(profile, it.id) }) { pick = it }
    GhostDevices.find(pick)?.let { PickedDevice(it, GhostPresets.apply(profile, it.id)) { next -> editor.change(next); onBack() } }
    AppText(stringResource(R.string.ghost_catalog_hint), style = AppType.small, color = Theme.colors.textMuted)
}

@Composable
internal fun CatalogPicker(pick: String, applied: (GhostDevice) -> GhostProfile, onPick: (String) -> Unit) {
    val brands = remember { GhostDevices.brands() }
    if (brands.isEmpty()) return
    var tier by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf(GhostDevices.find(pick)?.brand ?: brands.first()) }
    val shown = GhostDevices.all.filter { it.brand == brand && (tier.isEmpty() || it.tier == tier) }
    SegmentedControl(TIER_LABELS.map { stringResource(it.second) }, TIER_LABELS.indexOfFirst { it.first == tier }, { tier = TIER_LABELS[it].first })
    ChipGrid(brands.map { brandLabel(it) }, brands.indexOf(brand), { brand = brands[it] }, columns = 4, ltr = true)
    AppText(stringResource(R.string.ghost_brand_models, brandLabel(brand)), style = AppType.label, color = Theme.colors.textMuted)
    if (shown.isNotEmpty()) {
        HubRows {
            shown.forEachIndexed { index, device ->
                DeviceRow(device, applied(device), pick == device.id, index < shown.lastIndex) { onPick(device.id) }
            }
        }
    }
}

@Composable
private fun DeviceRow(device: GhostDevice, applied: GhostProfile, picked: Boolean, divider: Boolean, onPick: () -> Unit) {
    val colors = Theme.colors
    val line = colors.cardBorder
    Row(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .selectable(picked, remember { MutableInteractionSource() }, null, role = Role.RadioButton, onClick = onPick)
            .drawBehind {
                if (divider) drawLine(line, Offset(0f, size.height - 0.5.dp.toPx()), Offset(size.width, size.height - 0.5.dp.toPx()), 1.dp.toPx())
            },
        horizontalArrangement = Arrangement.spacedBy(AppSpace.Gap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DeviceArt(artForPlatform(device.preset.platform, device.kind), if (picked) colors.accentBright else colors.textMuted, width = 48.dp)
        Column(Modifier.weight(1f)) {
            AppText(device.model.isolated(), style = AppType.label.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
            AppText("${device.cpu} · ${applied.width}×${applied.height}".isolated(), style = AppType.caption, color = colors.textMuted, maxLines = 1)
        }
        RadioMark(picked)
    }
}

@Composable
private fun PickedDevice(device: GhostDevice, applied: GhostProfile, onUse: (GhostProfile) -> Unit) {
    val arabic = arabicUi()
    val memory = trimmed(applied.memory)
    val ratio = trimmed(applied.ratio)
    HeroPanel(glow = false, spacing = 12.dp) {
        Row(Modifier.fillMaxWidth()) {
            Stat(localDigits(applied.cores.toString(), arabic), stringResource(R.string.ghost_stat_cores), Modifier.weight(1f))
            Stat(localDigits(memory, arabic), stringResource(R.string.ghost_stat_memory), Modifier.weight(1f))
            Stat("${applied.width}×${applied.height}".isolated(), stringResource(R.string.ghost_stat_screen), Modifier.weight(1f))
        }
        AppText(
            stringResource(R.string.ghost_device_summary, device.cpu, applied.cores, memory, applied.width, applied.height, ratio).isolated(),
            style = AppType.caption,
            color = Theme.colors.accentBright,
            maxLines = 3,
        )
    }
    HubButton(stringResource(R.string.ghost_use_device, device.model).isolated(), { onUse(applied) }, Modifier.fillMaxWidth(), icon = AppIcon.CHECK)
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        AppText(value, style = AppType.badge, maxLines = 1)
        AppText(label, style = AppType.caption, color = Theme.colors.textMuted, maxLines = 1)
    }
}

@Composable
private fun brandLabel(brand: String): String =
    if (brand == GhostDevices.GENERIC) stringResource(R.string.ghost_brand_generic) else brand
