package com.zerox00.browser

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.scale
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
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.BlindMascot
import com.zerox00.browser.designsystem.components.Mascot
import com.zerox00.browser.designsystem.theme.AppFont
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.Palette

private const val HEIGHT_SHARE = 0.52f
private const val BAND_ABOVE = 0.31f
private const val BAND_BELOW = 0.07f
private const val SPLIT = 0.045f
private const val RISE = 0.07f
private val MAX_UNIT = 430.dp

internal object HeroGeometry {
    const val PANEL_TOP = 0.764f
    const val NAME_SIZE = 0.3296f
    const val NAME_BASELINE = 0.3435f
    const val MASCOT_SIZE = 0.770f
    const val MASCOT_TOP = 0.232f
    const val HALO_CENTER = 0.48f
    const val HALO_RADIUS_X = 0.72f
    const val HALO_RADIUS_Y = 0.56f

    fun unit(width: Dp, height: Dp): Dp = min(min(width, height * HEIGHT_SHARE), MAX_UNIT)
}

private class Glow(val alpha: Float, val blur: Float)

private val GLOWS = listOf(Glow(1f, 0.044f), Glow(0.9f, 0.021f), Glow(0.6f, 0.009f))

@Composable
fun Modifier.homeHalo(): Modifier {
    val statusBars = WindowInsets.statusBars
    return drawBehind {
        val top = statusBars.getTop(this).toFloat()
        val shown = Intro.ease(0.95f, 1.9f)
        val unit = HeroGeometry.unit(size.width.toDp(), (size.height - top).toDp()).toPx()
        val center = Offset(size.width / 2f, top + unit * HeroGeometry.HALO_CENTER)
        val radius = unit * HeroGeometry.HALO_RADIUS_X
        val brush = Brush.radialGradient(
            0f to Palette.HeroHalo, 0.5f to Palette.HeroHaloMid, 0.75f to Palette.HeroHaloSoft, 1f to Palette.HeroHaloEdge,
            center = center, radius = radius,
        )
        scale(1f, HeroGeometry.HALO_RADIUS_Y / HeroGeometry.HALO_RADIUS_X, center) { drawCircle(brush, radius, center, alpha = shown) }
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
    val style = TextStyle(color = Palette.Snow, fontFamily = AppFont.Display, fontWeight = FontWeight.Bold, fontSize = fontSize)
    val baseline = with(density) { (unit * HeroGeometry.NAME_BASELINE).roundToPx() }
    val unitPx = with(density) { unit.toPx() }
    Box(
        modifier.fillMaxSize().clearAndSetSemantics { contentDescription = name }.graphicsLayer { alpha = Intro.nameAlpha() },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val height = constraints.maxHeight.toFloat()
            val top = (baseline - unitPx * BAND_ABOVE) / height
            val bottom = (baseline + unitPx * BAND_BELOW) / height
            Box(Modifier.fillMaxSize().introGlitch(top, bottom, Intro::nameGlitch)) {
                GlitchCopy(text, style, baseline, Palette.GlitchRed, -unitPx * SPLIT)
                GlitchCopy(text, style, baseline, Palette.GlitchCyan, unitPx * SPLIT)
                NameLayers(text, style, baseline, unit)
            }
        }
    }
}

@Composable
private fun GlitchCopy(text: AnnotatedString, style: TextStyle, baseline: Int, color: Color, shift: Float) {
    if (!Intro.running) return
    val layer = Modifier.graphicsLayer {
        val strength = Intro.nameGlitch()
        alpha = if (strength > 0.01f) 0.75f else 0f
        translationX = shift * strength
    }
    BasicText(text, layer.onBaseline(baseline), style.copy(color = color), maxLines = 1, softWrap = false)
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

@Composable
fun HeroMascot(unit: Dp, modifier: Modifier = Modifier) {
    val size = unit * HeroGeometry.MASCOT_SIZE
    Box(modifier.offset(y = unit * HeroGeometry.MASCOT_TOP)) {
        if (Intro.running) {
            val rise = Intro.ease(0.95f, 1.6f)
            val light = 0.15f + 0.85f * rise
            val dim = ColorFilter.colorMatrix(ColorMatrix().apply { setToScale(light, light, light, 1f) })
            val layer = Modifier.requiredSize(size).introGlitch(0f, 1f, Intro::burst).graphicsLayer {
                alpha = Intro.seg(0.95f, 1.35f)
                translationY = (1f - rise) * RISE * unit.toPx()
            }
            BlindMascot(layer, dim)
        } else {
            Mascot(Modifier.requiredSize(size))
        }
    }
}

@Composable
fun HeroAddButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.editor_title_new)
    Box(
        modifier.absoluteOffset(x = 18.dp, y = 12.dp).graphicsLayer { alpha = Intro.seg(2.2f, 2.6f) }.size(40.dp)
            .background(Palette.Graphite, AppShape.Round).border(1.dp, Palette.GlassOutline, AppShape.Round)
            .semantics { contentDescription = label }.press(onClick),
        contentAlignment = Alignment.Center,
    ) {
        AppText("+", style = HomeType.plus, color = Palette.Snow)
    }
}
