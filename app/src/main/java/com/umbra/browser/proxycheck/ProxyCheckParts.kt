package com.umbra.browser.proxycheck

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.umbra.browser.BottomSheet
import com.umbra.browser.R
import com.umbra.browser.arabicUi
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.ChipGrid
import com.umbra.browser.designsystem.components.GlassField
import com.umbra.browser.designsystem.components.GroupLabel
import com.umbra.browser.designsystem.components.HubButton
import com.umbra.browser.designsystem.components.dashedOutline
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.icons.AppIconView
import com.umbra.browser.designsystem.theme.AppShape
import com.umbra.browser.designsystem.theme.AppSpace
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.localDigits

private val FORMATS = listOf("HTTP", "HTTPS", "SOCKS4", "SOCKS5", "IPv6", "JSON")

@Composable
internal fun ProxyCheckInput(model: ProxyCheckModel, onOpen: () -> Unit) {
    GroupLabel(stringResource(R.string.proxycheck_input))
    GlassField(
        model.text, { model.text = it.take(20000) }, stringResource(R.string.proxycheck_field_hint),
        Modifier.heightIn(min = 140.dp, max = 220.dp).dashedOutline(Theme.colors.accentLine, 12.dp),
        ltr = true, singleLine = false,
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.Gap)) {
        ActionTile(AppIcon.IMPORT, stringResource(R.string.proxycheck_paste), Modifier.weight(1f)) { model.paste() }
        ActionTile(AppIcon.FILE, stringResource(R.string.proxycheck_file), Modifier.weight(1f), onOpen)
        ActionTile(AppIcon.TRASH, stringResource(R.string.proxycheck_clear), Modifier.weight(1f)) { model.clear() }
    }
    FormatTags()
    if (model.entries.isNotEmpty() || model.skipped > 0) {
        val loaded = stringResource(R.string.proxycheck_loaded, model.entries.size, model.skipped)
        AppText(localDigits(loaded, arabicUi()), style = AppType.small, color = Theme.colors.accentBright)
    }
}

@Composable
private fun ActionTile(icon: AppIcon, text: String, modifier: Modifier, onClick: () -> Unit) {
    val colors = Theme.colors
    Column(
        modifier
            .heightIn(min = 72.dp)
            .clip(AppShape.Button)
            .background(colors.card, AppShape.Button)
            .border(1.dp, colors.cardBorder, AppShape.Button)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        AppIconView(icon, colors.accentBright, size = AppSpace.Icon)
        AppText(text, style = AppType.label, maxLines = 1)
    }
}

@Composable
private fun FormatTags() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FORMATS.forEach {
                AppText(it, Modifier.border(1.dp, Theme.colors.cardBorder, AppShape.Pill).padding(horizontal = 10.dp, vertical = 4.dp), AppType.caption, Theme.colors.textMuted)
            }
        }
    }
}

@Composable
internal fun ProxyCheckOptions(model: ProxyCheckModel, onClose: () -> Unit) {
    BottomSheet(onClose, AppSpace.Margin) {
        AppText(stringResource(R.string.proxycheck_options), Modifier.fillMaxWidth(), AppType.title)
        Choice(R.string.proxycheck_opt_timeout, ProxyCheckModel.TIMEOUTS, model.timeoutIdx) { model.timeoutIdx = it }
        Choice(R.string.proxycheck_opt_workers, ProxyCheckModel.WORKERS, model.workersIdx) { model.workersIdx = it }
        Choice(R.string.proxycheck_opt_rounds, ProxyCheckModel.ROUNDS, model.roundsIdx) { model.roundsIdx = it }
        Choice(R.string.proxycheck_opt_fast, ProxyCheckModel.FASTS, model.fastIdx) {
            model.fastIdx = it
            model.refresh()
        }
        HubButton(stringResource(R.string.common_done), onClose, Modifier.fillMaxWidth(), icon = AppIcon.CHECK)
    }
}

@Composable
private fun Choice(label: Int, values: IntArray, selected: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GroupLabel(stringResource(label))
        val arabic = arabicUi()
        ChipGrid(values.map { localDigits(it.toString(), arabic) }, selected, onSelect, columns = values.size)
    }
}
