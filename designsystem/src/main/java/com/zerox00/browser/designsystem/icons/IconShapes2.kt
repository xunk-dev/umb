package com.zerox00.browser.designsystem.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

internal fun DrawScope.drawMoon(color: Color, stroke: Stroke) {
    shape(color, stroke, false) { m(0.795f, 0.294f); a(0.500f, 0.500f, 0.360f, -35.0f, -290.0f); a(0.680f, 0.500f, 0.236f, 60.9f, 238.2f); z() }
}

internal fun DrawScope.drawLock(color: Color, stroke: Stroke) {
    box(color, stroke, 0.200f, 0.440f, 0.600f, 0.420f, 0.080f)
    shape(color, stroke, false) { m(0.330f, 0.440f); l(0.330f, 0.320f); a(0.500f, 0.320f, 0.170f, 180.0f, 180.0f); l(0.670f, 0.440f) }
    dot(color, 0.500f, 0.620f, 0.050f)
    poly(color, stroke, false, 0.500f, 0.620f, 0.500f, 0.720f)
}

internal fun DrawScope.drawMove(color: Color, stroke: Stroke) {
    poly(color, stroke, false, 0.500f, 0.140f, 0.500f, 0.860f)
    poly(color, stroke, false, 0.140f, 0.500f, 0.860f, 0.500f)
    poly(color, stroke, false, 0.400f, 0.240f, 0.500f, 0.140f, 0.600f, 0.240f)
    poly(color, stroke, false, 0.400f, 0.760f, 0.500f, 0.860f, 0.600f, 0.760f)
    poly(color, stroke, false, 0.240f, 0.400f, 0.140f, 0.500f, 0.240f, 0.600f)
    poly(color, stroke, false, 0.760f, 0.400f, 0.860f, 0.500f, 0.760f, 0.600f)
}

internal fun DrawScope.drawBell(color: Color, stroke: Stroke) {
    shape(color, stroke, false) { m(0.280f, 0.620f); l(0.280f, 0.420f); a(0.500f, 0.420f, 0.220f, 180.0f, 180.0f); l(0.720f, 0.620f); l(0.800f, 0.720f); l(0.200f, 0.720f); z() }
    arc(color, stroke, 0.500f, 0.800f, 0.080f, 0.070f, 0.0f, 180.0f)
    poly(color, stroke, false, 0.500f, 0.140f, 0.500f, 0.200f)
}

internal fun DrawScope.drawShield(color: Color, stroke: Stroke) {
    poly(color, stroke, true, 0.500f, 0.120f, 0.820f, 0.240f, 0.820f, 0.500f, 0.500f, 0.880f, 0.180f, 0.500f, 0.180f, 0.240f)
    poly(color, stroke, false, 0.360f, 0.500f, 0.460f, 0.600f, 0.640f, 0.400f)
}

internal fun DrawScope.drawGlobe(color: Color, stroke: Stroke) {
    ring(color, stroke, 0.500f, 0.500f, 0.360f)
    arc(color, stroke, 0.500f, 0.500f, 0.160f, 0.360f, 0.0f, 360.0f)
    poly(color, stroke, false, 0.140f, 0.500f, 0.860f, 0.500f)
}

internal fun DrawScope.drawGauge(color: Color, stroke: Stroke) {
    arc(color, stroke, 0.500f, 0.600f, 0.360f, 0.360f, 180.0f, 180.0f)
    poly(color, stroke, false, 0.500f, 0.600f, 0.680f, 0.400f)
    dot(color, 0.500f, 0.600f, 0.050f)
    poly(color, stroke, false, 0.140f, 0.600f, 0.220f, 0.600f)
    poly(color, stroke, false, 0.780f, 0.600f, 0.860f, 0.600f)
}

internal fun DrawScope.drawDownload(color: Color, stroke: Stroke) {
    poly(color, stroke, false, 0.500f, 0.120f, 0.500f, 0.620f)
    poly(color, stroke, false, 0.300f, 0.440f, 0.500f, 0.640f, 0.700f, 0.440f)
    poly(color, stroke, false, 0.200f, 0.840f, 0.800f, 0.840f)
}

internal fun DrawScope.drawArchive(color: Color, stroke: Stroke) {
    box(color, stroke, 0.120f, 0.160f, 0.760f, 0.200f, 0.050f)
    poly(color, stroke, false, 0.180f, 0.360f, 0.180f, 0.820f, 0.820f, 0.820f, 0.820f, 0.360f)
    poly(color, stroke, false, 0.400f, 0.540f, 0.600f, 0.540f)
}

internal fun DrawScope.drawCookie(color: Color, stroke: Stroke) {
    shape(color, stroke, false) { m(0.826f, 0.652f); a(0.500f, 0.500f, 0.360f, 25.0f, 295.0f); l(0.660f, 0.460f); z() }
    dot(color, 0.360f, 0.400f, 0.040f)
    dot(color, 0.440f, 0.660f, 0.040f)
    dot(color, 0.620f, 0.680f, 0.035f)
    dot(color, 0.300f, 0.580f, 0.030f)
}

internal fun DrawScope.drawImage(color: Color, stroke: Stroke) {
    box(color, stroke, 0.120f, 0.180f, 0.760f, 0.640f, 0.080f)
    dot(color, 0.340f, 0.380f, 0.060f)
    poly(color, stroke, false, 0.120f, 0.720f, 0.400f, 0.500f, 0.580f, 0.660f, 0.700f, 0.560f, 0.880f, 0.720f)
}

internal fun DrawScope.drawFile(color: Color, stroke: Stroke) {
    poly(color, stroke, true, 0.260f, 0.120f, 0.580f, 0.120f, 0.780f, 0.320f, 0.780f, 0.880f, 0.260f, 0.880f)
    poly(color, stroke, false, 0.580f, 0.120f, 0.580f, 0.320f, 0.780f, 0.320f)
    poly(color, stroke, false, 0.360f, 0.520f, 0.680f, 0.520f)
    poly(color, stroke, false, 0.360f, 0.680f, 0.680f, 0.680f)
}

internal fun DrawScope.drawArrowLeft(color: Color, stroke: Stroke) {
    poly(color, stroke, false, 0.840f, 0.500f, 0.160f, 0.500f)
    poly(color, stroke, false, 0.380f, 0.280f, 0.160f, 0.500f, 0.380f, 0.720f)
}

internal fun DrawScope.drawArrowRight(color: Color, stroke: Stroke) {
    poly(color, stroke, false, 0.160f, 0.500f, 0.840f, 0.500f)
    poly(color, stroke, false, 0.620f, 0.280f, 0.840f, 0.500f, 0.620f, 0.720f)
}

internal fun DrawScope.drawMinus(color: Color, stroke: Stroke) {
    poly(color, stroke, false, 0.180f, 0.500f, 0.820f, 0.500f)
}

internal fun DrawScope.drawOpen(color: Color, stroke: Stroke) {
    poly(color, stroke, false, 0.440f, 0.200f, 0.200f, 0.200f, 0.200f, 0.800f, 0.800f, 0.800f, 0.800f, 0.560f)
    poly(color, stroke, false, 0.500f, 0.500f, 0.840f, 0.160f)
    poly(color, stroke, false, 0.620f, 0.160f, 0.840f, 0.160f, 0.840f, 0.380f)
}

internal fun DrawScope.drawChevron(color: Color, stroke: Stroke) {
    poly(color, stroke, false, 0.380f, 0.200f, 0.660f, 0.500f, 0.380f, 0.800f)
}

internal fun DrawScope.drawSend(color: Color, stroke: Stroke) {
    poly(color, stroke, true, 0.120f, 0.160f, 0.900f, 0.500f, 0.120f, 0.840f, 0.300f, 0.500f)
    poly(color, stroke, false, 0.300f, 0.500f, 0.580f, 0.500f)
}

internal fun DrawScope.drawWarn(color: Color, stroke: Stroke) {
    poly(color, stroke, true, 0.500f, 0.140f, 0.880f, 0.820f, 0.120f, 0.820f)
    poly(color, stroke, false, 0.500f, 0.400f, 0.500f, 0.600f)
    dot(color, 0.500f, 0.720f, 0.040f)
}

internal fun DrawScope.drawShuffle(color: Color, stroke: Stroke) {
    poly(color, stroke, false, 0.120f, 0.300f, 0.340f, 0.300f, 0.660f, 0.700f, 0.840f, 0.700f)
    poly(color, stroke, false, 0.740f, 0.580f, 0.860f, 0.700f, 0.740f, 0.820f)
    poly(color, stroke, false, 0.120f, 0.700f, 0.340f, 0.700f, 0.660f, 0.300f, 0.840f, 0.300f)
    poly(color, stroke, false, 0.740f, 0.180f, 0.860f, 0.300f, 0.740f, 0.420f)
}

internal fun DrawScope.drawWide(color: Color, stroke: Stroke) {
    box(color, stroke, 0.080f, 0.280f, 0.840f, 0.440f, 0.070f)
    dot(color, 0.200f, 0.400f, 0.040f)
}

internal fun DrawScope.drawTall(color: Color, stroke: Stroke) {
    box(color, stroke, 0.280f, 0.080f, 0.440f, 0.840f, 0.070f)
    dot(color, 0.400f, 0.200f, 0.040f)
}

internal fun DrawScope.drawZoom(color: Color, stroke: Stroke) {
    ring(color, stroke, 0.440f, 0.440f, 0.300f)
    poly(color, stroke, false, 0.660f, 0.660f, 0.860f, 0.860f)
    poly(color, stroke, false, 0.320f, 0.440f, 0.560f, 0.440f)
    poly(color, stroke, false, 0.440f, 0.320f, 0.440f, 0.560f)
}

internal fun DrawScope.drawRotate(color: Color, stroke: Stroke) {
    box(color, stroke, 0.180f, 0.460f, 0.480f, 0.380f, 0.080f)
    arc(color, stroke, 0.480f, 0.460f, 0.300f, 0.300f, -90.0f, 75.0f)
    poly(color, stroke, false, 0.660f, 0.360f, 0.770f, 0.400f, 0.830f, 0.290f)
}

internal fun DrawScope.drawMirror(color: Color, stroke: Stroke) {
    poly(color, stroke, false, 0.500f, 0.140f, 0.500f, 0.860f)
    poly(color, stroke, true, 0.400f, 0.320f, 0.400f, 0.680f, 0.140f, 0.680f)
    poly(color, stroke, true, 0.600f, 0.320f, 0.600f, 0.680f, 0.860f, 0.680f)
}

internal fun DrawScope.drawLoop(color: Color, stroke: Stroke) {
    poly(color, stroke, false, 0.220f, 0.460f, 0.220f, 0.360f, 0.320f, 0.260f, 0.760f, 0.260f)
    poly(color, stroke, false, 0.640f, 0.140f, 0.760f, 0.260f, 0.640f, 0.380f)
    poly(color, stroke, false, 0.780f, 0.540f, 0.780f, 0.640f, 0.680f, 0.740f, 0.240f, 0.740f)
    poly(color, stroke, false, 0.360f, 0.620f, 0.240f, 0.740f, 0.360f, 0.860f)
}
