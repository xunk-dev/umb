package com.zerox00.browser

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.sites.Site

private val CardShape = RoundedCornerShape(22.dp)

@Composable
internal fun OpenCard(
    entry: OpenEntry,
    site: Site,
    active: Boolean,
    pinned: Boolean,
    onOpen: () -> Unit,
    onPin: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Theme.colors
    val fill = if (active) colors.accent.copy(alpha = 0.22f) else colors.glassFill
    val line = if (active) colors.accentLine else colors.glassBorderActive
    Box(
        modifier.height(112.dp).clip(CardShape).background(fill, CardShape).border(1.dp, line, CardShape)
            .press(onOpen, onPin, stringResource(R.string.open_pin_toggle)),
    ) {
        Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
            val style = if (active) DiscStyle.CRIMSON else DiscStyle.SMOKE
            SiteDisc(site, entry.name, 42.dp, style = style, ring = line, letter = AppType.badgeSmall)
            Column(Modifier.padding(end = if (pinned) 48.dp else 0.dp)) {
                AppText(entry.name, style = AppType.rowTitle.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
                AppText(entry.account, style = AppType.caption, color = colors.textSecondary, maxLines = 1)
            }
        }
        CloseButton(entry.name, onClose, Modifier.align(Alignment.TopEnd).padding(4.dp))
        if (pinned) {
            AppText(
                stringResource(R.string.open_pinned),
                Modifier.align(Alignment.BottomEnd).padding(12.dp),
                style = AppType.caption,
                color = colors.accentLine,
            )
        }
    }
}

@Composable
private fun CloseButton(name: String, onClose: () -> Unit, modifier: Modifier) {
    val description = stringResource(R.string.open_close_account, name)
    Box(modifier.size(44.dp).semantics { contentDescription = description }.press(onClose), contentAlignment = Alignment.Center) {
        AppIconView(AppIcon.CROSS, Theme.colors.textSecondary, size = 14.dp)
    }
}
