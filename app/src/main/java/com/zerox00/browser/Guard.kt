package com.zerox00.browser

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import com.zerox00.browser.designsystem.components.EyePose
import com.zerox00.browser.designsystem.components.MascotEyes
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
import kotlin.math.sin
import com.zerox00.browser.designsystem.R as Art

@Composable
internal fun PeekingGhost(finger: () -> Offset?) {
    var middle by remember { mutableStateOf(Offset.Zero) }
    Box(Modifier.size(200.dp).onGloballyPositioned { middle = it.boundsInRoot().center }) {
        Image(painterResource(Art.drawable.zerox_mascot_blind), null, Modifier.fillMaxSize())
        MascotEyes(Modifier.fillMaxSize()) {
            val to = finger()?.let { it - middle } ?: Offset.Zero
            EyePose(alert = 1f, look = Offset((to.x / 40f).coerceIn(-10f, 10f), (to.y / 70f).coerceIn(-6f, 10f)))
        }
    }
    Spacer(Modifier.size(0.dp))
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
