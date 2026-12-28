package com.zerox00.browser

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.rememberMotionAllowed
import com.zerox00.browser.designsystem.theme.AppColors
import com.zerox00.browser.designsystem.theme.Theme
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private const val HOME_LAT = 20f
private const val HOME_LON = 10f
private const val SPIN_MS = 900
private const val RAD = (Math.PI / 180.0).toFloat()
private const val PIN = "M0 0C-3 -5 -9 -9 -9 -16a9 9 0 0 1 18 0c0 7 -6 11 -9 16z"

private val SpinEase = Easing { 1f - (1f - it) * (1f - it) * (1f - it) }

private class Land(val lat: Float, val lon: Float)

private class GlobeView(val lat: Float, val lon: Float, val center: Offset, val radius: Float)

@Composable
internal fun GhostGlobe(target: Pair<Double, Double>?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val land = remember {
        context.resources.openRawResource(R.raw.globe_land).bufferedReader().useLines { lines ->
            lines.map { Land(it.substringBefore(',').toFloat(), it.substringAfter(',').toFloat()) }.toList()
        }
    }
    val pin = remember { PathParser().parsePathString(PIN).toPath() }
    val motion = rememberMotionAllowed()
    val lat = remember { Animatable(HOME_LAT) }
    val lon = remember { Animatable(HOME_LON) }
    LaunchedEffect(target, motion) {
        val toLat = target?.first?.toFloat() ?: HOME_LAT
        val toLon = target?.second?.toFloat() ?: HOME_LON
        spin(lat, lon, toLat, lon.value + ((toLon - lon.value) % 360f + 540f) % 360f - 180f, motion)
    }
    val colors = Theme.colors
    val on = target != null
    Canvas(modifier) {
        val view = GlobeView(lat.value, lon.value, Offset(size.width / 2f, size.height / 2f + 6.dp.toPx()), size.height * 0.43f)
        drawSphere(view, colors, on)
        drawLand(view, land, if (on) lerp(colors.textPrimary, colors.accentBright, 0.3f) else colors.textMuted)
        drawOrbit(view, colors.outline)
        if (on) drawPin(view.center, pin, colors)
    }
}

private suspend fun spin(lat: Animatable<Float, *>, lon: Animatable<Float, *>, toLat: Float, toLon: Float, motion: Boolean) {
    if (!motion) {
        lat.snapTo(toLat)
        lon.snapTo(toLon)
        return
    }
    coroutineScope {
        launch { lat.animateTo(toLat, tween(SPIN_MS, easing = SpinEase)) }
        launch { lon.animateTo(toLon, tween(SPIN_MS, easing = SpinEase)) }
    }
}

private fun DrawScope.drawSphere(view: GlobeView, colors: AppColors, on: Boolean) {
    val r = view.radius
    val glow = if (on) colors.accent.copy(alpha = 0.33f) else colors.outline.copy(alpha = 0.08f)
    drawRect(Brush.radialGradient(0.55f to glow, 1f to Color.Transparent, center = view.center, radius = r * 1.45f))
    val top = if (on) lerp(colors.card, colors.accent, 0.32f) else colors.surfaceRaised
    val light = view.center - Offset(r * 0.4f, r * 0.5f)
    drawCircle(Brush.radialGradient(listOf(top, colors.card), light, r * 1.6f), r, view.center)
    val rim = if (on) colors.accentBright.copy(alpha = 0.4f) else colors.outline
    drawCircle(rim, r, view.center, style = Stroke(1.dp.toPx()))
}

private fun DrawScope.drawLand(view: GlobeView, land: List<Land>, color: Color) {
    val tilt = view.lat * RAD
    val sinTilt = sin(tilt)
    val cosTilt = cos(tilt)
    land.forEach { point ->
        val la = point.lat * RAD
        val d = (point.lon - view.lon) * RAD
        val z = sinTilt * sin(la) + cosTilt * cos(la) * cos(d)
        if (z > 0f) {
            val x = view.center.x + view.radius * cos(la) * sin(d)
            val y = view.center.y - view.radius * (cosTilt * sin(la) - sinTilt * cos(la) * cos(d))
            drawCircle(color, (0.6f + 0.8f * z).dp.toPx(), Offset(x, y), alpha = (0.2f + 0.75f * z).coerceAtMost(1f))
        }
    }
}

private fun DrawScope.drawOrbit(view: GlobeView, color: Color) {
    val half = Size(view.radius * 1.55f, view.radius * 0.38f)
    rotate(-0.25f / RAD, view.center) {
        val corner = view.center - Offset(half.width, half.height)
        drawOval(color.copy(alpha = color.alpha * 0.45f), corner, half * 2f, style = Stroke(1.dp.toPx()))
    }
}

private fun DrawScope.drawPin(at: Offset, pin: Path, colors: AppColors) {
    drawCircle(colors.accentBright.copy(alpha = 0.25f), 13.dp.toPx(), at)
    translate(at.x, at.y) {
        scale(density, density, Offset.Zero) {
            drawPath(pin, colors.accentBright)
            drawPath(pin, colors.onAccent, style = Stroke(1.5f))
            drawCircle(colors.onAccent, 3.2f, Offset(0f, -16f))
        }
    }
}
