package com.umbra.browser

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.theme.AppShape
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Palette
import com.umbra.browser.sites.Site

@Composable
fun HomeHeader(onAdd: () -> Unit, modifier: Modifier = Modifier) {
    TitleBar(stringResource(R.string.home_brand), stringResource(R.string.home_add), onAdd, modifier)
}

@Composable
fun TitleBar(title: String, addLabel: String, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        AppText(title, style = AppType.brand, color = Palette.Snow)
        Box(
            Modifier.size(44.dp).background(Palette.AddFill, AppShape.Round).border(1.dp, Palette.AddRim, AppShape.Round)
                .semantics { contentDescription = addLabel }.press(onAdd),
            contentAlignment = Alignment.Center,
        ) {
            AppText("+", style = HomeType.plus, color = Palette.Snow)
        }
    }
}

@Composable
fun MascotHalo(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val rx = size.width / 2f
        val ry = size.height / 2f
        val brush = Brush.radialGradient(
            0f to Palette.MascotHalo, 0.55f to Palette.MascotHaloMid, 1f to Palette.MascotHaloEdge,
            center = center, radius = rx,
        )
        scale(1f, ry / rx, center) { drawCircle(brush, rx, center) }
    }
}

@Composable
fun ContinueBlock(site: Site, name: String, resumed: Boolean, onOpen: () -> Unit, onEdit: () -> Unit, modifier: Modifier = Modifier) {
    val label = if (resumed) R.string.home_continue else R.string.home_start
    Column(
        modifier.width(150.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        Column(Modifier.press(onOpen, onEdit), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            AppText(stringResource(label), style = AppType.small, color = Palette.Ash)
            AppText(name, style = HeroName.style(name), color = Palette.Snow, maxLines = 1)
            AppText(accountText(site), style = AppType.small, color = Palette.Ash, maxLines = 1)
        }
        Spacer(Modifier.height(8.dp))
        OpenPill(stringResource(R.string.home_open_action), onOpen)
    }
}

@Composable
private fun OpenPill(text: String, onClick: () -> Unit) {
    Box(
        Modifier.height(46.dp).background(Palette.Crimson, AppShape.Pill).padding(horizontal = 34.dp).press(onClick),
        contentAlignment = Alignment.Center,
    ) {
        AppText(text, style = AppType.label.copy(fontWeight = FontWeight.SemiBold), color = Palette.White, maxLines = 1)
    }
}
