package com.zerox00.browser.designsystem.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

internal fun DrawScope.drawServer(color: Color, stroke: Stroke) {
    box(color, stroke, 0.160f, 0.160f, 0.680f, 0.280f, 0.060f)
    box(color, stroke, 0.160f, 0.560f, 0.680f, 0.280f, 0.060f)
    dot(color, 0.320f, 0.300f, 0.045f)
    dot(color, 0.320f, 0.700f, 0.045f)
}

internal fun DrawScope.drawPlug(color: Color, stroke: Stroke) {
    poly(color, stroke, false, 0.380f, 0.120f, 0.380f, 0.330f)
    poly(color, stroke, false, 0.620f, 0.120f, 0.620f, 0.330f)
    shape(color, stroke, false) { m(0.250f, 0.330f); l(0.750f, 0.330f); l(0.750f, 0.460f); a(0.500f, 0.460f, 0.250f, 0.0f, 180.0f); z() }
    poly(color, stroke, false, 0.500f, 0.710f, 0.500f, 0.880f)
}

internal fun DrawScope.drawUser(color: Color, stroke: Stroke) {
    ring(color, stroke, 0.500f, 0.330f, 0.170f)
    arc(color, stroke, 0.500f, 0.880f, 0.340f, 0.340f, 180.0f, 180.0f)
}

internal fun DrawScope.drawKey(color: Color, stroke: Stroke) {
    ring(color, stroke, 0.330f, 0.670f, 0.170f)
    poly(color, stroke, false, 0.460f, 0.540f, 0.840f, 0.160f)
    poly(color, stroke, false, 0.680f, 0.320f, 0.800f, 0.440f)
}

internal fun DrawScope.drawClock(color: Color, stroke: Stroke) {
    ring(color, stroke, 0.500f, 0.500f, 0.360f)
    poly(color, stroke, false, 0.500f, 0.280f, 0.500f, 0.500f, 0.660f, 0.600f)
}

internal fun DrawScope.drawLang(color: Color, stroke: Stroke) {
    shape(color, stroke, false) { m(0.220f, 0.160f); l(0.780f, 0.160f); l(0.880f, 0.260f); l(0.880f, 0.560f); l(0.780f, 0.660f); l(0.500f, 0.660f); l(0.320f, 0.860f); l(0.320f, 0.660f); l(0.220f, 0.660f); l(0.120f, 0.560f); l(0.120f, 0.260f); z() }
    poly(color, stroke, false, 0.300f, 0.360f, 0.700f, 0.360f)
    poly(color, stroke, false, 0.300f, 0.480f, 0.560f, 0.480f)
}

internal fun DrawScope.drawPhone(color: Color, stroke: Stroke) {
    box(color, stroke, 0.290f, 0.120f, 0.420f, 0.760f, 0.100f)
    poly(color, stroke, false, 0.440f, 0.760f, 0.560f, 0.760f)
}

internal fun DrawScope.drawEye(color: Color, stroke: Stroke) {
    arc(color, stroke, 0.500f, 0.709f, 0.469f, 0.469f, 206.4f, 127.2f)
    arc(color, stroke, 0.500f, 0.291f, 0.469f, 0.469f, 26.4f, 127.2f)
    ring(color, stroke, 0.500f, 0.500f, 0.130f)
}

internal fun DrawScope.drawLayers(color: Color, stroke: Stroke) {
    poly(color, stroke, true, 0.500f, 0.140f, 0.880f, 0.340f, 0.500f, 0.540f, 0.120f, 0.340f)
    poly(color, stroke, false, 0.120f, 0.520f, 0.500f, 0.720f, 0.880f, 0.520f)
    poly(color, stroke, false, 0.120f, 0.700f, 0.500f, 0.900f, 0.880f, 0.700f)
}

internal fun DrawScope.drawDoor(color: Color, stroke: Stroke) {
    shape(color, stroke, false) { m(0.250f, 0.880f); l(0.250f, 0.380f); a(0.500f, 0.380f, 0.250f, 180.0f, 180.0f); l(0.750f, 0.880f) }
    poly(color, stroke, false, 0.160f, 0.880f, 0.840f, 0.880f)
    dot(color, 0.620f, 0.640f, 0.040f)
}

internal fun DrawScope.drawSelfCheck(color: Color, stroke: Stroke) {
    poly(color, stroke, false, 0.080f, 0.300f, 0.080f, 0.080f, 0.300f, 0.080f)
    poly(color, stroke, false, 0.700f, 0.080f, 0.920f, 0.080f, 0.920f, 0.300f)
    poly(color, stroke, false, 0.920f, 0.700f, 0.920f, 0.920f, 0.700f, 0.920f)
    poly(color, stroke, false, 0.300f, 0.920f, 0.080f, 0.920f, 0.080f, 0.700f)
    shape(color, stroke, false) { m(0.500f, 0.230f); a(0.500f, 0.480f, 0.230f, 320.0f, 75.0f); l(0.500f, 0.780f); a(0.500f, 0.480f, 0.230f, 145.0f, 75.0f); z() }
    poly(color, stroke, false, 0.420f, 0.440f, 0.420f, 0.510f)
    poly(color, stroke, false, 0.580f, 0.440f, 0.580f, 0.510f)
}

internal fun DrawScope.drawPin(color: Color, stroke: Stroke) {
    shape(color, stroke, false) { m(0.500f, 0.900f); a(0.500f, 0.400f, 0.300f, 150.0f, 240.0f); l(0.500f, 0.900f); z() }
    ring(color, stroke, 0.500f, 0.400f, 0.100f)
}

internal fun DrawScope.drawCall(color: Color, stroke: Stroke) {
    poly(color, stroke, true, 0.220f, 0.140f, 0.380f, 0.140f, 0.460f, 0.340f, 0.350f, 0.430f, 0.570f, 0.650f, 0.660f, 0.540f, 0.860f, 0.620f, 0.860f, 0.780f, 0.780f, 0.860f, 0.520f, 0.800f, 0.200f, 0.480f, 0.140f, 0.220f)
}

internal fun DrawScope.drawFingerprint(color: Color, stroke: Stroke) {
    arc(color, stroke, 0.500f, 0.460f, 0.340f, 0.340f, 180.0f, 180.0f)
    poly(color, stroke, false, 0.840f, 0.460f, 0.840f, 0.600f)
    arc(color, stroke, 0.500f, 0.480f, 0.190f, 0.190f, 180.0f, 180.0f)
    poly(color, stroke, false, 0.310f, 0.480f, 0.310f, 0.660f, 0.220f, 0.780f)
    poly(color, stroke, false, 0.690f, 0.480f, 0.690f, 0.660f, 0.620f, 0.840f)
    poly(color, stroke, false, 0.500f, 0.480f, 0.500f, 0.660f, 0.400f, 0.880f)
}
