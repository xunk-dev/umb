package com.zerox00.browser

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.size
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.positionChange

internal suspend fun PointerInputScope.gridGestures(drag: GridDrag) {
    awaitEachGesture {
        val down = awaitFirstDown()
        val snapshot = drag.now.value
        val list = snapshot.ids
        val index = snapshot.geo.indexAt(down.position, list.size)
        if (snapshot.editing) {
            editGesture(drag, down, list, index)
        } else {
            browseGesture(drag, down, list, index)
        }
    }
}

private suspend fun AwaitPointerEventScope.editGesture(drag: GridDrag, down: PointerInputChange, list: List<String>, index: Int) {
    if (index < 0 || index >= list.size) {
        if (waitForUpOrCancellation() != null) drag.now.value.onEditing(false)
        return
    }
    val onBadge = drag.now.value.geo.onBadge(down.position, index)
    val slop = awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
    if (slop == null) {
        if (onBadge && released(down.id)) drag.now.value.onEdit(list[index])
        return
    }
    drag.begin(list, index)
    follow(drag, slop.id)
}

private suspend fun AwaitPointerEventScope.browseGesture(drag: GridDrag, down: PointerInputChange, list: List<String>, index: Int) {
    if (index < 0) return
    val long = awaitLongPressOrCancellation(down.id)
    if (long == null) {
        if (released(down.id)) tap(drag.now.value, list, index)
        return
    }
    if (index >= list.size) return
    drag.now.value.onEditing(true)
    drag.begin(list, index)
    follow(drag, long.id)
}

private fun tap(snapshot: GridSnapshot, list: List<String>, index: Int) {
    if (index == list.size) snapshot.onEdit(NEW_SITE) else snapshot.byId[list[index]]?.let(snapshot.onOpen)
}

private suspend fun AwaitPointerEventScope.follow(drag: GridDrag, pointer: PointerId) {
    drag(pointer) { change ->
        change.consume()
        drag.move(change.positionChange())
    }
    drag.end()
}

private fun AwaitPointerEventScope.released(id: PointerId): Boolean =
    currentEvent.changes.firstOrNull { it.id == id }?.pressed == false
