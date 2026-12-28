package com.zerox00.browser

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.zerox00.browser.designsystem.theme.AppFont
import com.zerox00.browser.designsystem.theme.Palette

private const val HEIGHT_SHARE = 0.47f
private val MAX_UNIT = 430.dp

internal object HeroGeometry {
    const val PANEL_TOP = 1.074f
    const val NAME_SIZE = 0.264f
    const val NAME_BASELINE = 0.287f
    const val MASCOT_SIZE = 0.87f
    const val MASCOT_TOP = 0.306f
    const val HALO_CENTER = 0.616f
    const val HALO_RADIUS = 0.815f

    fun unit(width: Dp, height: Dp): Dp = min(min(width, height * HEIGHT_SHARE), MAX_UNIT)
}

private class Glow(val alpha: Float, val blur: Float)

private val GLOWS = listOf(Glow(1f, 0.044f), Glow(0.9f, 0.021f), Glow(0.6f, 0.009f))

@Composable
fun Modifier.homeHalo(): Modifier {
    val statusBars = WindowInsets.statusBars
    return drawBehind {
        val top = statusBars.getTop(this).toFloat()
        val shown = Intro.ghostLight()
        val unit = HeroGeometry.unit(size.width.toDp(), (size.height - top).toDp()).toPx()
        val center = Offset(size.width / 2f, top + unit * HeroGeometry.HALO_CENTER)
        val radius = unit * HeroGeometry.HALO_RADIUS * (1f + 0.03f * Life.breath())
        val brush = Brush.radialGradient(
            0f to Palette.HeroHalo, 0.42f to Palette.HeroHaloMid, 0.75f to Palette.HeroHaloSoft, 1f to Palette.HeroHaloEdge,
            center = center, radius = radius,
        )
        drawCircle(brush, radius, center, alpha = shown)
    }
}

@Composable
fun HeroWordmark(unit: Dp, modifier: Modifier = Modifier) {
    val name = stringResource(R.string.home_brand)
    val text = buildAnnotatedString {
        withStyle(SpanStyle(fontFeatureSettings = "zero")) { append(name.dropLast(1)) }
        append(name.takeLast(1))
    }
    val density = LocalDensity.current
    val fontSize = with(density) { (unit * HeroGeometry.NAME_SIZE).toSp() }
    val style = TextStyle(color = Palette.Snow, fontFamily = AppFont.Brand, fontWeight = FontWeight.Bold, fontSize = fontSize)
    val baseline = with(density) { (unit * HeroGeometry.NAME_BASELINE).roundToPx() }
    Box(
        modifier.fillMaxSize().clearAndSetSemantics { contentDescription = name }.graphicsLayer { alpha = Intro.nameAlpha() },
    ) { NameLayers(text, style, baseline, unit) }
}

@Composable
private fun NameLayers(text: AnnotatedString, style: TextStyle, baseline: Int, unit: Dp) {
    val density = LocalDensity.current
    GLOWS.forEach { glow ->
        val shadow = Shadow(Palette.HeroGlow.copy(alpha = glow.alpha), blurRadius = with(density) { (unit * glow.blur).toPx() })
        BasicText(text, Modifier.onBaseline(baseline), style.copy(shadow = shadow), maxLines = 1, softWrap = false)
    }
    BasicText(text, Modifier.onBaseline(baseline), style, maxLines = 1, softWrap = false)
}

private fun Modifier.onBaseline(baseline: Int): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(Constraints())
    layout(constraints.maxWidth, constraints.maxHeight) {
        placeable.place((constraints.maxWidth - placeable.width) / 2, baseline - placeable[FirstBaseline])
    }
}
