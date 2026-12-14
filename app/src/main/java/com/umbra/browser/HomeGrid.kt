package com.umbra.browser

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.theme.Palette
import com.umbra.browser.sites.Site
import com.umbra.browser.sites.label

private const val COLUMNS = 4

@Composable
fun SiteGrid(sites: List<Site>, onOpen: (Site) -> Unit, onEdit: (String) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(22.dp)) {
        (sites + null).chunked(COLUMNS).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { SiteCell(it, Modifier.weight(1f), onOpen, onEdit) }
                repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun SiteCell(site: Site?, modifier: Modifier, onOpen: (Site) -> Unit, onEdit: (String) -> Unit) {
    val name = site?.label(LocalContext.current) ?: stringResource(R.string.home_add_cell)
    val click = if (site == null) modifier.press({ onEdit(NEW_SITE) }) else modifier.press({ onOpen(site) }, { onEdit(site.id) })
    Column(click, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        if (site == null) AddDisc() else OpenableDisc(site, name)
        AppText(name, style = HomeType.cell, color = Palette.Pearl, maxLines = 1)
    }
}

@Composable
private fun OpenableDisc(site: Site, name: String) {
    val open = accountOf(site).open
    Box {
        SiteDisc(site, name, 58.dp, ring = if (open) Palette.EmberDot else Palette.DiscRing)
        if (open) OpenDot(Modifier.align(Alignment.TopStart).offset(2.dp, 2.dp))
    }
}

@Composable
private fun AddDisc() {
    Box(Modifier.size(58.dp).drawBehind { dashedRing() }, contentAlignment = Alignment.Center) {
        AppText("+", style = HomeType.plus, color = Palette.Snow)
    }
}

private fun DrawScope.dashedRing() {
    val width = 1.dp.toPx()
    val dash = PathEffect.dashPathEffect(floatArrayOf(width * 4f, width * 3f))
    drawCircle(Palette.DiscRing, size.minDimension / 2f - width / 2f, style = Stroke(width, pathEffect = dash))
}
