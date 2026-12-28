package com.zerox00.browser.designsystem.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

internal fun DrawScope.drawHome(color: Color, stroke: Stroke) {
    box(color, stroke, 0.120f, 0.120f, 0.340f, 0.340f, 0.080f)
    box(color, stroke, 0.540f, 0.120f, 0.340f, 0.340f, 0.080f)
    box(color, stroke, 0.120f, 0.540f, 0.340f, 0.340f, 0.080f)
    box(color, stroke, 0.540f, 0.540f, 0.340f, 0.340f, 0.080f)
}

internal fun DrawScope.drawSounds(color: Color, stroke: Stroke) {
    poly(color, stroke, true, 0.604f, 0.146f, 0.854f, 0.292f, 0.604f, 0.438f)
    poly(color, stroke, false, 0.167f, 0.667f, 0.167f, 0.750f)
    poly(color, stroke, false, 0.333f, 0.604f, 0.333f, 0.813f)
    poly(color, stroke, false, 0.500f, 0.542f, 0.500f, 0.875f)
    poly(color, stroke, false, 0.667f, 0.604f, 0.667f, 0.813f)
    poly(color, stroke, false, 0.833f, 0.667f, 0.833f, 0.750f)
}

internal fun DrawScope.drawSettings(color: Color, stroke: Stroke) {
    poly(color, stroke, false, 0.120f, 0.220f, 0.550f, 0.220f)
    poly(color, stroke, false, 0.750f, 0.220f, 0.880f, 0.220f)
    ring(color, stroke, 0.650f, 0.220f, 0.070f)
    poly(color, stroke, false, 0.120f, 0.500f, 0.250f, 0.500f)
    poly(color, stroke, false, 0.450f, 0.500f, 0.880f, 0.500f)
    ring(color, stroke, 0.350f, 0.500f, 0.070f)
    poly(color, stroke, false, 0.120f, 0.780f, 0.500f, 0.780f)
    poly(color, stroke, false, 0.700f, 0.780f, 0.880f, 0.780f)
    ring(color, stroke, 0.600f, 0.780f, 0.070f)
}

internal fun DrawScope.drawSearch(color: Color, stroke: Stroke) {
    ring(color, stroke, 0.440f, 0.440f, 0.280f)
    poly(color, stroke, false, 0.640f, 0.640f, 0.860f, 0.860f)
}

internal fun DrawScope.drawAdd(color: Color, stroke: Stroke) {
    poly(color, stroke, false, 0.500f, 0.180f, 0.500f, 0.820f)
    poly(color, stroke, false, 0.180f, 0.500f, 0.820f, 0.500f)
}

internal fun DrawScope.drawMic(color: Color, stroke: Stroke) {
    box(color, stroke, 0.370f, 0.100f, 0.260f, 0.460f, 0.130f)
    arc(color, stroke, 0.500f, 0.480f, 0.260f, 0.220f, 0.0f, 180.0f)
    poly(color, stroke, false, 0.500f, 0.700f, 0.500f, 0.880f)
    poly(color, stroke, false, 0.360f, 0.880f, 0.640f, 0.880f)
}

internal fun DrawScope.drawCamera(color: Color, stroke: Stroke) {
    box(color, stroke, 0.100f, 0.260f, 0.800f, 0.560f, 0.100f)
    poly(color, stroke, false, 0.340f, 0.260f, 0.400f, 0.160f, 0.600f, 0.160f, 0.660f, 0.260f)
    ring(color, stroke, 0.500f, 0.540f, 0.150f)
}

internal fun DrawScope.drawEdit(color: Color, stroke: Stroke) {
    poly(color, stroke, false, 0.200f, 0.800f, 0.280f, 0.580f)
    poly(color, stroke, false, 0.200f, 0.800f, 0.420f, 0.720f)
    poly(color, stroke, false, 0.280f, 0.580f, 0.620f, 0.240f)
    poly(color, stroke, false, 0.420f, 0.720f, 0.760f, 0.380f)
    poly(color, stroke, false, 0.620f, 0.240f, 0.760f, 0.380f)
}

internal fun DrawScope.drawCheck(color: Color, stroke: Stroke) {
    poly(color, stroke, false, 0.200f, 0.540f, 0.420f, 0.740f, 0.800f, 0.280f)
}

internal fun DrawScope.drawCross(color: Color, stroke: Stroke) {
    poly(color, stroke, false, 0.240f, 0.240f, 0.760f, 0.760f)
    poly(color, stroke, false, 0.760f, 0.240f, 0.240f, 0.760f)
}

internal fun DrawScope.drawGhost(color: Color, stroke: Stroke) {
    shape(color, stroke, false) { m(0.200f, 0.420f); a(0.500f, 0.420f, 0.300f, 180.0f, 180.0f); l(0.800f, 0.860f); l(0.650f, 0.750f); l(0.500f, 0.860f); l(0.350f, 0.750f); l(0.200f, 0.860f); z() }
    dot(color, 0.400f, 0.440f, 0.050f)
    dot(color, 0.600f, 0.440f, 0.050f)
}

internal fun DrawScope.drawSites(color: Color, stroke: Stroke) {
    poly(color, stroke, false, 0.300f, 0.340f, 0.300f, 0.160f, 0.880f, 0.160f, 0.880f, 0.580f, 0.740f, 0.580f)
    box(color, stroke, 0.120f, 0.340f, 0.620f, 0.520f, 0.080f)
    poly(color, stroke, false, 0.120f, 0.500f, 0.740f, 0.500f)
    dot(color, 0.230f, 0.420f, 0.040f)
}

internal fun DrawScope.drawReplay(color: Color, stroke: Stroke) {
    arc(color, stroke, 0.500f, 0.500f, 0.340f, 0.340f, -50.0f, 285.0f)
    poly(color, stroke, false, 0.305f, 0.221f, 0.220f, 0.403f)
    poly(color, stroke, false, 0.305f, 0.221f, 0.106f, 0.239f)
    poly(color, stroke, true, 0.430f, 0.380f, 0.630f, 0.500f, 0.430f, 0.620f)
}

internal fun DrawScope.drawRetry(color: Color, stroke: Stroke) {
    arc(color, stroke, 0.500f, 0.500f, 0.340f, 0.340f, -50.0f, 285.0f)
    poly(color, stroke, false, 0.305f, 0.221f, 0.220f, 0.403f)
    poly(color, stroke, false, 0.305f, 0.221f, 0.106f, 0.239f)
}

internal fun DrawScope.drawRecord(color: Color, stroke: Stroke) {
    ring(color, stroke, 0.500f, 0.500f, 0.360f)
    dot(color, 0.500f, 0.500f, 0.160f)
}

internal fun DrawScope.drawPlay(color: Color, stroke: Stroke) {
    poly(color, stroke, true, 0.300f, 0.200f, 0.800f, 0.500f, 0.300f, 0.800f)
}

internal fun DrawScope.drawPause(color: Color, stroke: Stroke) {
    poly(color, stroke, false, 0.350f, 0.220f, 0.350f, 0.780f)
    poly(color, stroke, false, 0.650f, 0.220f, 0.650f, 0.780f)
}

internal fun DrawScope.drawStop(color: Color, stroke: Stroke) {
    box(color, stroke, 0.240f, 0.240f, 0.520f, 0.520f, 0.100f)
}

internal fun DrawScope.drawTrash(color: Color, stroke: Stroke) {
    poly(color, stroke, false, 0.160f, 0.260f, 0.840f, 0.260f)
    poly(color, stroke, false, 0.400f, 0.260f, 0.400f, 0.140f, 0.600f, 0.140f, 0.600f, 0.260f)
    poly(color, stroke, false, 0.260f, 0.260f, 0.320f, 0.860f, 0.680f, 0.860f, 0.740f, 0.260f)
    poly(color, stroke, false, 0.440f, 0.420f, 0.440f, 0.700f)
    poly(color, stroke, false, 0.560f, 0.420f, 0.560f, 0.700f)
}

internal fun DrawScope.drawImport(color: Color, stroke: Stroke) {
    poly(color, stroke, false, 0.160f, 0.620f, 0.160f, 0.840f, 0.840f, 0.840f, 0.840f, 0.620f)
    poly(color, stroke, false, 0.500f, 0.140f, 0.500f, 0.660f)
    poly(color, stroke, false, 0.300f, 0.480f, 0.500f, 0.680f, 0.700f, 0.480f)
}

internal fun DrawScope.drawExport(color: Color, stroke: Stroke) {
    poly(color, stroke, false, 0.160f, 0.620f, 0.160f, 0.840f, 0.840f, 0.840f, 0.840f, 0.620f)
    poly(color, stroke, false, 0.500f, 0.680f, 0.500f, 0.160f)
    poly(color, stroke, false, 0.300f, 0.340f, 0.500f, 0.140f, 0.700f, 0.340f)
}

internal fun DrawScope.drawTheme(color: Color, stroke: Stroke) {
    ring(color, stroke, 0.500f, 0.500f, 0.340f)
    shape(color, stroke, true) { m(0.500f, 0.160f); a(0.500f, 0.500f, 0.340f, -90.0f, 180.0f); z() }
}

internal fun DrawScope.drawSun(color: Color, stroke: Stroke) {
    ring(color, stroke, 0.500f, 0.500f, 0.160f)
    poly(color, stroke, false, 0.800f, 0.500f, 0.920f, 0.500f)
    poly(color, stroke, false, 0.712f, 0.712f, 0.797f, 0.797f)
    poly(color, stroke, false, 0.500f, 0.800f, 0.500f, 0.920f)
    poly(color, stroke, false, 0.288f, 0.712f, 0.203f, 0.797f)
    poly(color, stroke, false, 0.200f, 0.500f, 0.080f, 0.500f)
    poly(color, stroke, false, 0.288f, 0.288f, 0.203f, 0.203f)
    poly(color, stroke, false, 0.500f, 0.200f, 0.500f, 0.080f)
    poly(color, stroke, false, 0.712f, 0.288f, 0.797f, 0.203f)
}
