package com.zerox00.browser

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.EYES_CENTER_Y
import com.zerox00.browser.designsystem.components.LEFT_EYE_X
import com.zerox00.browser.designsystem.components.RIGHT_EYE_X
import com.zerox00.browser.designsystem.R as Art

private const val HEX = "0123456789ABCDEF"

internal fun decrypt(text: String, t: Float): String {
    if (t >= 1f) return text
    val frame = (t * 12).toInt()
    return text.mapIndexed { i, c ->
        if (c == ' ' || t > (i + 1f) / text.length) c else HEX[(i * 7 + frame * 5) % HEX.length]
    }.joinToString("")
}

internal fun Modifier.alarmDrop(state: CapsuleState, fill: Color, rim: Color): Modifier = drawBehind {
    val p = state.progress.value
    if (p <= 0f) return@drawBehind
    val fall = (p / 0.55f).coerceIn(0f, 1f)
    val open = ((p - 0.55f) / 0.45f).coerceIn(0f, 1f)
    val r = 22.dp.toPx()
    val width = r * 2 + (size.width - r * 2) * open
    val height = r * 2 + (size.height - r * 2) * open
    val start = -r * 2
    val y = start + (size.height / 2 - start) * fall * fall
    if (fall < 0.7f) drawLine(rim, Offset(center.x, start), Offset(center.x, y), r * (0.7f - fall), StrokeCap.Round)
    val corner = CornerRadius(minOf(height / 2, 30.dp.toPx()))
    val at = Offset(center.x - width / 2, y - height / 2)
    drawRoundRect(fill, at, Size(width, height), corner)
    drawRoundRect(rim, at, Size(width, height), corner, Stroke(1.dp.toPx()))
}

@Composable
internal fun SleepingGhost() {
    Image(
        painterResource(Art.drawable.zerox_mascot_blind), null,
        Modifier.size(52.dp).drawWithContent {
            drawContent()
            val k = size.width / 640f
            listOf(LEFT_EYE_X, RIGHT_EYE_X).forEach { x ->
                val corner = Offset((x - 24f) * k, (EYES_CENTER_Y - 14f) * k)
                drawArc(Color(0xFFFFD7DC), 0f, 180f, false, corner, Size(48f * k, 28f * k), style = Stroke(1.3.dp.toPx()))
            }
        },
    )
}
