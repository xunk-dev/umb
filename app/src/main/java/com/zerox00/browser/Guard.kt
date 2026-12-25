package com.zerox00.browser

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.graphics.drawscope.withTransform
import com.zerox00.browser.web.softEye
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.*
import com.zerox00.browser.designsystem.theme.Palette
import kotlin.math.sin
import com.zerox00.browser.designsystem.R as Art

@Composable
internal fun PeekingGhost(finger: () -> Offset?) {
    var middle by remember { mutableStateOf(Offset.Zero) }
    Image(
        painterResource(Art.drawable.zerox_mascot_blind), null,
        Modifier.size(200.dp).onGloballyPositioned { middle = it.boundsInRoot().center },
    )
    val eyes = ImageBitmap.imageResource(Art.drawable.zerox_eyes)
    Canvas(Modifier.size(0.dp)) {
        val to = finger()?.let { it - middle } ?: Offset.Zero
        val look = Offset((to.x / 22f).coerceIn(-8f, 8f), (to.y / 40f).coerceIn(-5f, 9f))
        val k = 200.dp.toPx() / 640f
        listOf(Triple(350f, 275f, 76f), Triple(422f, 271f, 68f)).forEach { (x, y, w) ->
            val at = Offset((x - 320f) * k, -200.dp.toPx() + y * k) + look
            withTransform({ translate(at.x, at.y); scale(k, k, Offset.Zero) }) { softEye(eyes, x, y, w, 1f) }
        }
    }
}

@Composable
internal fun ParticleShield(progress: () -> Float) {
    val outline = listOf(12f to 3f, 20f to 6f, 20f to 12f, 16f to 19f, 12f to 21f, 8f to 19f, 4f to 12f, 4f to 6f)
    Canvas(Modifier.size(84.dp)) {
        val k = size.width / 24f
        val t = progress()
        val left = (1f - t) * (1f - t)
        repeat(outline.size * 10) { n ->
            val (ax, ay) = outline[n / 10]
            val (bx, by) = outline[(n / 10 + 1) % outline.size]
            val u = (n % 10) / 10f
            val home = Offset(ax + (bx - ax) * u, ay + (by - ay) * u) * k
            val far = Offset(sin(n * 12.9f), sin(n * 78.2f)) * size.width * left
            drawCircle(Color(0xFFE6183A), 0.45f * k, home + far, alpha = t.coerceIn(0f, 1f))
        }
    }
}
