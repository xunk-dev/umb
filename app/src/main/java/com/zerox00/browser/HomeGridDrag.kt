package com.zerox00.browser

import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.State
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.zerox00.browser.sites.Site
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal class GridSnapshot(
    val ids: List<String>,
    val byId: Map<String, Site>,
    val editing: Boolean,
    val geo: GridGeo,
    val onEditing: (Boolean) -> Unit,
    val onOpen: (Site) -> Unit,
    val onEdit: (String) -> Unit,
    val onReorder: (List<String>) -> Unit,
)

internal class GridDrag(
    val now: State<GridSnapshot>,
    private val scope: CoroutineScope,
    private val haptics: HapticFeedback,
) {
    val held = GridDragState()

    fun begin(list: List<String>, index: Int) {
        held.settle?.cancel()
        held.settle = null
        held.order = list
        held.id = list[index]
        held.pos = now.value.geo.origin(index)
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun move(delta: Offset) {
        val id = held.id ?: return
        val g = now.value.geo
        val next = Offset(
            (held.pos.x + delta.x).coerceIn(-g.cellW * 0.25f, g.width - g.cellW * 0.75f),
            (held.pos.y + delta.y).coerceIn(-g.cellH * 0.3f, g.height - g.cellH * 0.7f),
        )
        held.pos = next
        val from = held.order.indexOf(id)
        val to = g.nearest(next, held.order.lastIndex)
        if (from >= 0 && to != from) {
            held.order = held.order.toMutableList().apply { add(to, removeAt(from)) }
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    fun end() {
        val id = held.id ?: return
        now.value.onReorder(held.order)
        val target = now.value.geo.origin(held.order.indexOf(id).coerceAtLeast(0))
        held.settle = scope.launch {
            animate(
                typeConverter = Offset.VectorConverter,
                initialValue = held.pos,
                targetValue = target,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
            ) { value, _ -> held.pos = value }
            held.id = null
        }
    }

    fun shift(id: String, delta: Int) {
        val list = now.value.ids.toMutableList()
        val from = list.indexOf(id)
        val to = from + delta
        if (from < 0 || to < 0 || to >= list.size) return
        list.add(to, list.removeAt(from))
        now.value.onReorder(list)
    }
}
