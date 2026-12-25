package com.zerox00.browser.editor

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zerox00.browser.DiscStyle
import com.zerox00.browser.R
import com.zerox00.browser.SiteDisc
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.press
import com.zerox00.browser.sites.IconStore
import com.zerox00.browser.sites.Site

@Composable
fun EditorHero(site: Site, name: String, phase: FetchPhase, onRetry: () -> Unit) {
    val colors = Theme.colors
    val context = LocalContext.current.applicationContext
    val logo = remember(site.id, site.url, IconStore.version) {
        IconStore.load(context, site) != null || IconStore.vector(context, site) != null
    }
    val failed = phase == FetchPhase.FAILED || phase == FetchPhase.BLOCKED
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HeroDisc(site, name, phase, logo)
        Box(
            Modifier.heightIn(min = 44.dp).then(if (failed) Modifier.press(onRetry) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            AppText(
                heroCaption(phase, name, logo),
                style = AppType.label,
                color = if (failed) colors.accentBright else colors.textSecondary,
                maxLines = 2,
                align = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun heroCaption(phase: FetchPhase, name: String, logo: Boolean): String = when {
    phase == FetchPhase.FAILED -> stringResource(R.string.editor_unreachable)
    phase == FetchPhase.BLOCKED -> stringResource(R.string.editor_route_blocked)
    phase == FetchPhase.NAME || phase == FetchPhase.ICON -> stringResource(R.string.editor_fetching)
    phase == FetchPhase.DONE && name.isNotBlank() ->
        stringResource(if (logo) R.string.editor_fetched else R.string.editor_no_logo, name)
    else -> stringResource(R.string.editor_preview)
}

@Composable
private fun HeroDisc(site: Site, name: String, phase: FetchPhase, logo: Boolean) {
    val colors = Theme.colors
    val busy = phase == FetchPhase.NAME || phase == FetchPhase.ICON
    val orbit = orbitAngle(busy)
    Box(
        Modifier.size(124.dp).drawBehind { corona(colors.accent, colors.accentBright, orbit) },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(84.dp).background(colors.surface, AppShape.Round), contentAlignment = Alignment.Center) {
            Crossfade(targetState = !logo && busy, animationSpec = tween(260), label = "heroDisc") { spinning ->
                if (spinning) {
                    Spinner()
                } else {
                    SiteDisc(site, name.ifBlank { "؟" }, 84.dp, style = DiscStyle.SMOKE, ring = Color(site.color), letter = AppType.hero)
                }
            }
        }
    }
}

@Composable
private fun orbitAngle(busy: Boolean): Float {
    if (!busy) return 0f
    val spin by rememberInfiniteTransition(label = "orbit").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing)),
        label = "orbitAngle",
    )
    return spin
}

private fun DrawScope.corona(glow: Color, rim: Color, orbit: Float) {
    drawCircle(
        Brush.radialGradient(
            0.55f to glow.copy(alpha = 0.6f),
            1f to Color.Transparent,
            center = center,
            radius = size.minDimension / 2f,
        ),
    )
    val radius = 42.dp.toPx() + 5.dp.toPx()
    val box = Size(radius * 2, radius * 2)
    val corner = Offset(center.x - radius, center.y - radius)
    drawCircle(rim.copy(alpha = 0.16f), radius, style = Stroke(1.dp.toPx()))
    drawArc(
        rim, 215f + orbit, 110f, false,
        topLeft = corner,
        size = box,
        style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round),
    )
}

@Composable
private fun Spinner() {
    val colors = Theme.colors
    val angle by rememberInfiniteTransition(label = "fetch").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing)),
        label = "angle",
    )
    Canvas(Modifier.size(36.dp)) {
        val stroke = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(colors.outline, style = stroke)
        drawArc(colors.accentBright, angle - 90f, 90f, false, style = stroke)
    }
}
