package com.zerox00.browser

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Palette
import com.zerox00.browser.sites.IconStore
import com.zerox00.browser.sites.Site
import kotlin.math.hypot

enum class DiscStyle { PEARL, SMOKE, CRIMSON }

internal fun badgeInitial(name: String): String {
    val text = name.trim()
    val bare = if (text.length > 2 && text.startsWith("ال")) text.substring(2) else text
    val first = bare.codePoints().filter { Character.isLetterOrDigit(it) }.findFirst()
    return if (first.isPresent) String(Character.toChars(first.asInt)).uppercase() else text.codePoints().findFirst().let { if (it.isPresent) String(Character.toChars(it.asInt)) else "" }
}

private fun DrawScope.discFill(style: DiscStyle) {
    val radius = size.minDimension / 2f
    when (style) {
        DiscStyle.PEARL -> {
            val reach = hypot(size.width / 2f, size.height)
            val brush = Brush.radialGradient(
                0f to Palette.DiscTop, 0.6f to Palette.DiscMid, 1f to Palette.DiscMid,
                center = Offset(size.width / 2f, 0f), radius = reach,
            )
            drawCircle(brush, radius)
        }
        DiscStyle.SMOKE -> drawCircle(Palette.Smoke, radius)
        DiscStyle.CRIMSON -> drawCircle(Palette.Crimson, radius)
    }
}

@Composable
fun SiteDisc(
    site: Site,
    name: String,
    size: Dp,
    modifier: Modifier = Modifier,
    style: DiscStyle = DiscStyle.PEARL,
    ring: Color = Palette.DiscRing,
    letter: TextStyle = AppType.badge,
) {
    val context = LocalContext.current.applicationContext
    val icon = remember(site.id, site.url, IconStore.version) { IconStore.load(context, site)?.asImageBitmap() }
    val vector = remember(site.id, site.url, IconStore.version) { IconStore.vector(context, site) }
    Box(
        modifier.size(size).drawBehind { discFill(style) }.border(1.dp, ring, AppShape.Round),
        contentAlignment = Alignment.Center,
    ) {
        val inner = Modifier.fillMaxSize().clip(AppShape.Round)
        if (vector != null) {
            VectorIconView(vector, inner)
        } else if (icon != null) {
            Image(icon, contentDescription = null, modifier = inner, contentScale = ContentScale.Crop, filterQuality = FilterQuality.High)
        } else {
            AppText(badgeInitial(name), style = letter, color = Palette.Snow)
        }
    }
}
