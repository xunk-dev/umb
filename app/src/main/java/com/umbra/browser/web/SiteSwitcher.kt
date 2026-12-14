package com.umbra.browser.web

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
import com.umbra.browser.DiscStyle
import com.umbra.browser.OpenCount
import com.umbra.browser.Physical
import com.umbra.browser.R
import com.umbra.browser.SiteDisc
import com.umbra.browser.arabicUi
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.CountBadge
import com.umbra.browser.designsystem.components.GlassButton
import com.umbra.browser.designsystem.components.Mascot
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.theme.AppShape
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Palette
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.press
import com.umbra.browser.sites.Site
import com.umbra.browser.sites.SiteStore
import com.umbra.browser.sites.label

@Composable
internal fun SiteSwitcher(
    currentId: String,
    refresh: Int,
    micFraction: Float,
    onSwitch: (String) -> Unit,
    onHome: () -> Unit,
    onReload: () -> Unit,
    onOpenList: () -> Unit,
) {
    val context = LocalContext.current
    var bar by remember { mutableStateOf(false) }
    val count = OpenSites.accountCount()
    val ids = remember(refresh, bar, count) { OpenSites.ids() }
    val sites = remember(ids) {
        val byId = SiteStore(context.applicationContext).load().associateBy { it.id }
        ids.mapNotNull { byId[it] }
    }
    BackHandler(bar) { bar = false }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val left = GhostSide.onLeft(micFraction, rtl)
    Box(Modifier.fillMaxSize()) {
        if (bar) QuickLayer(sites, currentId, { bar = false }, onSwitch, onHome, onReload, onOpenList)
        Physical(Modifier.fillMaxSize()) {
            val side = if (left) Alignment.BottomStart else Alignment.BottomEnd
            GhostButton(count, left, { onOpenList() }, { bar = !bar }, Modifier.align(side).padding(horizontal = 16.dp).padding(bottom = 110.dp))
        }
    }
}

@Composable
private fun GhostButton(count: Int, onLeft: Boolean, onTap: () -> Unit, onHold: () -> Unit, modifier: Modifier) {
    val digits = OpenCount.badge(count, arabicUi())
    val description = stringResource(R.string.switcher_chip, OpenCount.digits(count, arabicUi()))
    Box(modifier.size(60.dp)) {
        Box(
            Modifier.size(60.dp)
                .drawBehind {
                    val reach = size.minDimension / 2f + 16.dp.toPx()
                    val center = this.center.copy(y = this.center.y + 8.dp.toPx())
                    drawCircle(Brush.radialGradient(listOf(Palette.EmberHalo, Color.Transparent), center, reach), reach, center)
                }
                .background(Palette.GhostFill, AppShape.Round)
                .border(1.dp, Palette.GhostRim, AppShape.Round)
                .semantics { contentDescription = description }
                .press(onTap, onHold),
            contentAlignment = Alignment.Center,
        ) {
            Mascot(Modifier.size(52.dp))
        }
        if (digits != null) {
            val corner = if (onLeft) Alignment.TopEnd else Alignment.TopStart
            val shift = if (onLeft) 4.dp else (-4).dp
            CountBadge(digits, Modifier.align(corner).offset(shift, (-4).dp), size = 22.dp)
        }
    }
}

@Composable
private fun QuickLayer(
    sites: List<Site>,
    currentId: String,
    onClose: () -> Unit,
    onSwitch: (String) -> Unit,
    onHome: () -> Unit,
    onReload: () -> Unit,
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
            QuickActions(onHome, onReload, onClose)
            QuickBar(sites, currentId, onClose, onSwitch, onOpenList)
        }
    }
}

@Composable
private fun QuickActions(onHome: () -> Unit, onReload: () -> Unit, onClose: () -> Unit) {
    val back = Modifier.background(Theme.colors.surface, AppShape.Pill)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassButton(
            stringResource(R.string.switcher_reload), { onClose(); onReload() }, back,
            icon = AppIcon.RETRY, iconOnly = true,
        )
        GlassButton(
            stringResource(R.string.switcher_home), { onClose(); onHome() }, back,
            icon = AppIcon.HOME, iconOnly = true,
        )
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
