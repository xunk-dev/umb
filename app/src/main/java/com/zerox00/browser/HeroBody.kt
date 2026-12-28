package com.zerox00.browser

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.zerox00.browser.designsystem.components.EYES_CENTER_X
import com.zerox00.browser.designsystem.components.EYES_CENTER_Y
import com.zerox00.browser.designsystem.components.LivingArt
import com.zerox00.browser.designsystem.components.MASCOT_ART
import com.zerox00.browser.designsystem.components.RIM_PAD
import com.zerox00.browser.designsystem.components.rememberMascotArt
import com.zerox00.browser.designsystem.components.rememberMascotRim
import com.zerox00.browser.designsystem.theme.Palette
import kotlin.math.abs
import kotlin.math.sin

private const val HEM_FROM = 0.675f
private const val HEM_TO = 0.803f
private const val EMBERS = 26
private const val EMBER_FLOOR = 1.1f
private const val EMBER_TRAVEL = 0.8f

@Composable
fun HeroMascot(unit: Dp, modifier: Modifier = Modifier) {
    val size = unit * HeroGeometry.MASCOT_SIZE
    val art = rememberMascotArt()
    val unitPx = with(LocalDensity.current) { unit.toPx() }
    Box(modifier.offset(y = unit * HeroGeometry.MASCOT_TOP)) {
        val reveal = Modifier.requiredSize(size).bodyReveal({ unitPx }) { box ->
            Offset(box.width * EYES_CENTER_X / MASCOT_ART, box.height * EYES_CENTER_Y / MASCOT_ART)
        }
        LivingArt(art, reveal.hemFade(), warp = Life::warp)
        HeroRim(size)
    }
}

@Composable
private fun HeroRim(size: Dp) {
    val art = rememberMascotArt()
    val rim = rememberMascotRim(art)
    val sector = remember { Path() }
    val layer = Modifier.requiredSize(size).drawWithContent {
        val traced = Intro.trace()
        if (traced <= 0f) return@drawWithContent
        if (traced >= 1f) return@drawWithContent drawContent()
        val face = Offset(this.size.width * EYES_CENTER_X / MASCOT_ART, this.size.height * EYES_CENTER_Y / MASCOT_ART)
        sector.reset()
        sector.moveTo(face.x, face.y)
        sector.arcTo(Rect(face, this.size.width * 2f), 90f - 180f * traced, 359.9f * traced, false)
        sector.close()
        clipPath(sector) { this@drawWithContent.drawContent() }
    }.graphicsLayer {
        val dim = Intro.smooth(2.6f, 3.5f)
        compositingStrategy = CompositingStrategy.ModulateAlpha
        alpha = 1f - dim * (0.82f + 0.1f * sin(Life.time * 1.7f))
    }
    LivingArt(rim, layer, RIM_PAD, Life::warp)
}

private fun Modifier.hemFade(): Modifier = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val brush = Brush.verticalGradient(
            listOf(Color.Black, Color.Transparent),
            startY = size.height * HEM_FROM,
            endY = size.height * HEM_TO,
        )
        drawRect(brush, blendMode = BlendMode.DstIn)
    }

private fun noise(seed: Int): Float = abs(sin(seed * 91.7f) * 43758.5f) % 1f

@Composable
fun HeroEmbers(unit: Dp) {
    Canvas(Modifier.fillMaxSize()) {
        val shown = Intro.smooth(2.8f, 3.8f) * 0.35f
        if (shown <= 0f) return@Canvas
        val step = unit.toPx()
        repeat(EMBERS) { index ->
            val life = (Life.time * (0.09f + noise(index) * 0.08f) + noise(index + 40)) % 1f
            val x = noise(index + 9) * size.width + sin(Life.time * 0.7f + index) * step * 0.04f
            val y = step * (EMBER_FLOOR - life * EMBER_TRAVEL)
            val radius = step * (0.002f + noise(index + 3) * 0.004f)
            val alpha = shown * sin(life * Math.PI.toFloat()).coerceAtLeast(0f)
            drawCircle(Palette.Ember, radius, Offset(x, y), alpha = alpha, blendMode = BlendMode.Plus)
        }
    }
}
