package com.zerox00.browser

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.Job

internal const val COLUMNS = 4
internal val DISC = 58.dp
internal val SLOT = 66.dp
internal val BADGE = 22.dp
internal val BADGE_REACH = 22.dp
internal val LABEL_GAP = 3.dp
internal val ROW_GAP = 14.dp
internal val MIN_LABEL_HEIGHT = 16.dp

@Stable
internal class GridDragState {
    var order by mutableStateOf<List<String>>(emptyList())
    var id by mutableStateOf<String?>(null)
    var pos by mutableStateOf(Offset.Zero)
    var settle: Job? = null
}
internal class GridGeo(
    val cellW: Float,
    val cellH: Float,
    val gap: Float,
    val slot: Float,
    val badge: Float,
    val reach: Float,
    val width: Float,
    val height: Float,
    val rtl: Boolean,
) {
    fun origin(index: Int): Offset {
        val row = index / COLUMNS
        val col = index % COLUMNS
        val visual = if (rtl) COLUMNS - 1 - col else col
        return Offset(visual * cellW, row * (cellH + gap))
    }
    fun indexAt(point: Offset, last: Int): Int {
        if (point.x < 0f || point.x >= cellW * COLUMNS || point.y < 0f) return -1
        val rowH = cellH + gap
        val row = (point.y / rowH).toInt()
        if (point.y - row * rowH > cellH) return -1
        val visual = (point.x / cellW).toInt().coerceIn(0, COLUMNS - 1)
        val col = if (rtl) COLUMNS - 1 - visual else visual
        val index = row * COLUMNS + col
        return if (index <= last) index else -1
    }
    fun nearest(topLeft: Offset, last: Int): Int {
        val cx = topLeft.x + cellW / 2f
        val cy = topLeft.y + cellH / 2f
        val visual = (cx / cellW).toInt().coerceIn(0, COLUMNS - 1)
        val col = if (rtl) COLUMNS - 1 - visual else visual
        val row = if (cy <= 0f) 0 else (cy / (cellH + gap)).toInt()
        return (row * COLUMNS + col).coerceIn(0, last)
    }

    fun onBadge(point: Offset, index: Int): Boolean {
        val o = origin(index)
        val left = o.x + (cellW - slot) / 2f
        val cx = if (rtl) left + badge / 2f else left + slot - badge / 2f
        val cy = o.y + badge / 2f
        return abs(point.x - cx) <= reach && abs(point.y - cy) <= reach
    }
}
