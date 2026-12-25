package com.zerox00.browser

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal class CardSlide {
    var grid: LayoutCoordinates? = null
    private val moves = mutableStateMapOf<String, Animatable<Offset, *>>()

    fun shift(key: String): Offset = moves[key]?.value ?: Offset.Zero

    fun move(scope: CoroutineScope, key: String, delta: Offset) {
        if (delta == Offset.Zero) return
        val anim = moves.getOrPut(key) { Animatable(Offset.Zero, Offset.VectorConverter) }
        scope.launch {
            anim.snapTo(anim.value + delta)
            anim.animateTo(Offset.Zero, tween(250))
        }
    }

    fun forget(key: String) {
        moves.remove(key)
    }
}

internal fun Modifier.slideFrom(
    slide: CardSlide,
    key: String,
    places: MutableMap<String, Rect>,
    scope: CoroutineScope,
    motion: Boolean,
): Modifier = onGloballyPositioned {
    val grid = slide.grid?.takeIf { g -> g.isAttached } ?: return@onGloballyPositioned
    val rect = grid.localBoundingBoxOf(it, clipBounds = false)
    val old = places.put(key, rect)
    if (motion && old != null) slide.move(scope, key, old.topLeft - rect.topLeft)
}.graphicsLayer {
    val shift = slide.shift(key)
    translationX = shift.x
    translationY = shift.y
}
