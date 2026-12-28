package com.zerox00.browser

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.zerox00.browser.web.PageShots

private val CardShape = RoundedCornerShape(24.dp)
private val ShotShape = RoundedCornerShape(16.dp)

@Composable
internal fun OpenCard(
    group: List<OpenEntry>,
    site: Site,
    current: String?,
    pinned: Set<String>,
    onOpen: (OpenEntry) -> Unit,
    onPin: (String) -> Unit,
    onClose: (OpenEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Theme.colors
    val active = group.any { it.key == current }
    val fill = if (active) colors.accent.copy(alpha = 0.3f) else colors.glassFill
    val line = if (active) colors.accentLine else colors.glassBorder
    Column(
        modifier.height(262.dp).clip(CardShape).background(fill, CardShape).border(if (active) 2.dp else 1.dp, line, CardShape).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val name = group.first().name
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            SiteDisc(site, name, 28.dp, style = DiscStyle.SMOKE, ring = line, letter = AppType.badgeSmall)
            AppText(name, Modifier.weight(1f), style = AppType.rowTitle.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
            if (group.any { it.key in pinned }) AppIconView(AppIcon.PIN, colors.accentLine, size = 14.dp)
            if (group.size == 1) CloseButton(name, { onClose(group.first()) }, Modifier.size(32.dp))
        }
        if (group.size == 1) {
            val entry = group.first()
            Shot(entry, { onOpen(entry) }, { onPin(entry.key) }, Modifier.weight(1f).fillMaxWidth())
        } else {
            group.chunked(2).forEach { row ->
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { entry ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.weight(1f).fillMaxWidth()) {
                                Shot(entry, { onOpen(entry) }, { onPin(entry.key) }, Modifier.fillMaxSize())
                                CloseButton(
                                    "${entry.name} ${entry.account}",
                                    { onClose(entry) },
                                    Modifier.align(Alignment.TopEnd).padding(2.dp).size(28.dp).background(colors.surface, CircleShape),
                                )
                            }
                            AppText(entry.account, style = AppType.caption, color = colors.textSecondary, maxLines = 1)
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun Shot(entry: OpenEntry, onOpen: () -> Unit, onPin: () -> Unit, modifier: Modifier) {
    val context = LocalContext.current.applicationContext
    val image = remember(entry.key, PageShots.version) { PageShots.load(context, entry.key)?.asImageBitmap() }
    val description = "${entry.name} ${entry.account}"
    Box(
        modifier.clip(ShotShape).background(Theme.colors.surface)
            .semantics { contentDescription = description }
            .press(onOpen, onPin, stringResource(R.string.open_pin_toggle)),
        contentAlignment = Alignment.Center,
    ) {
        if (image != null) {
            Image(image, null, Modifier.fillMaxSize(), alignment = Alignment.TopCenter, contentScale = ContentScale.Crop)
        } else {
            AppText(entry.account, style = AppType.caption, color = Theme.colors.textMuted)
        }
    }
}

@Composable
private fun CloseButton(name: String, onClose: () -> Unit, modifier: Modifier) {
    val description = stringResource(R.string.open_close_account, name)
    Box(modifier.semantics { contentDescription = description }.press(onClose), contentAlignment = Alignment.Center) {
        AppIconView(AppIcon.CROSS, Theme.colors.textSecondary, size = 14.dp)
    }
}
