package com.zerox00.browser.web

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.zerox00.browser.DiscStyle
import com.zerox00.browser.OpenCount
import com.zerox00.browser.Physical
import com.zerox00.browser.R
import com.zerox00.browser.SiteDisc
import com.zerox00.browser.arabicUi
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.CountBadge
import com.zerox00.browser.designsystem.components.Mascot
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Palette
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.press
import com.zerox00.browser.sites.Site
import com.zerox00.browser.sites.SiteStore
import com.zerox00.browser.sites.label

@Composable
internal fun SiteSwitcher(
    currentId: String,
    refresh: Int,
    bar: Boolean,
    onClose: () -> Unit,
    onSwitch: (String) -> Unit,
    onOpenList: () -> Unit,
) {
    val context = LocalContext.current
    val count = OpenSites.accountCount()
    val ids = remember(refresh, bar, count) { OpenSites.ids() }
    val sites = remember(ids) {
        val byId = SiteStore(context.applicationContext).load().associateBy { it.id }
        ids.mapNotNull { byId[it] }
    }
    BackHandler(bar, onClose)
    if (bar) QuickLayer(sites, currentId, onClose, onSwitch, onOpenList)
}

@Composable
private fun QuickLayer(
    sites: List<Site>,
    currentId: String,
    onClose: () -> Unit,
    onSwitch: (String) -> Unit,
    onOpenList: () -> Unit,
) {
    val scrim = remember { MutableInteractionSource() }
    Box(Modifier.fillMaxSize().clickable(scrim, indication = null, onClick = onClose))
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.align(Alignment.BottomCenter).padding(start = 12.dp, end = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.End,
        ) {
            QuickBar(sites, currentId, onClose, onSwitch, onOpenList)
        }
    }
}

@Composable
private fun QuickBar(sites: List<Site>, currentId: String, onClose: () -> Unit, onSwitch: (String) -> Unit, onOpenList: () -> Unit) {
    val context = LocalContext.current
    val colors = Theme.colors
    val pick = QuickPick.of(sites.map { it.id }, currentId)
    val description = stringResource(R.string.switcher_bar)
    Row(
        Modifier.fillMaxWidth().semantics { contentDescription = description }
            .background(colors.surface.copy(alpha = 0.9f), AppShape.Dock).border(1.dp, colors.glassBorderActive, AppShape.Dock)
            .padding(8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        pick.visible.mapNotNull { id -> sites.firstOrNull { it.id == id } }.forEach { site ->
            val name = site.label(context)
            val here = site.id == currentId
            val style = if (here) DiscStyle.CRIMSON else DiscStyle.SMOKE
            val ring = if (here) colors.accentLine else colors.glassBorderActive
            Box(
                Modifier.semantics { contentDescription = name }.press({ onClose(); if (!here) onSwitch(site.id) }),
            ) { SiteDisc(site, name, 48.dp, style = style, ring = ring, letter = AppType.badgeSmall) }
        }
        if (pick.rest > 0) MoreChip(pick.rest) { onClose(); onOpenList() }
    }
}

@Composable
private fun MoreChip(rest: Int, onClick: () -> Unit) {
    val colors = Theme.colors
    val description = stringResource(R.string.switcher_all)
    Box(
        Modifier.size(48.dp).background(Palette.Smoke, AppShape.Round).border(1.dp, colors.glassBorderActive, AppShape.Round)
            .semantics { contentDescription = description }.press(onClick),
        contentAlignment = Alignment.Center,
    ) {
        AppText("+" + OpenCount.digits(rest, arabicUi()), style = AppType.badgeSmall, color = Palette.Snow)
    }
}
