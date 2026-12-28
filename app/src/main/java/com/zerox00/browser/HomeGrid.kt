package com.zerox00.browser

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.zIndex
import com.zerox00.browser.sites.Site
import com.zerox00.browser.sites.label
import kotlin.math.roundToInt

@Composable
fun SiteGrid(
    sites: List<Site>,
    editing: Boolean,
    onEditing: (Boolean) -> Unit,
    onOpen: (Site) -> Unit,
    onEdit: (String) -> Unit,
    onReorder: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val geo = rememberGridGeo(maxWidth, sites.size)
        val snapshot = GridSnapshot(sites.map { it.id }, sites.associateBy { it.id }, editing, geo, onEditing, onOpen, onEdit, onReorder)
        val now = rememberUpdatedState(snapshot)
        val scope = rememberCoroutineScope()
        val haptics = LocalHapticFeedback.current
        val drag = remember(now, scope, haptics) { GridDrag(now, scope, haptics) }
        GridContent(drag, snapshot, maxWidth / COLUMNS)
    }
}

@Composable
private fun rememberGridGeo(maxWidth: Dp, count: Int): GridGeo {
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val label = with(density) { maxOf(HomeType.cell.lineHeight.toDp(), MIN_LABEL_HEIGHT) }
    val cellH = SLOT + LABEL_GAP + label
    val rows = (count + 1 + COLUMNS - 1) / COLUMNS
    val totalH = cellH * rows + ROW_GAP * (rows - 1)
    val cellW = maxWidth / COLUMNS
    return remember(maxWidth, rtl, density.density, density.fontScale, rows, cellH) {
        with(density) {
            GridGeo(
                cellW = cellW.toPx(), cellH = cellH.toPx(), gap = ROW_GAP.toPx(), slot = SLOT.toPx(),
                badge = BADGE.toPx(), reach = BADGE_REACH.toPx(), width = maxWidth.toPx(), height = totalH.toPx(), rtl = rtl,
            )
        }
    }
}

@Composable
private fun GridContent(drag: GridDrag, snapshot: GridSnapshot, cellW: Dp) {
    val density = LocalDensity.current
    val cellH = with(density) { snapshot.geo.cellH.toDp() }
    val totalH = with(density) { snapshot.geo.height.toDp() }
    val order = if (drag.held.id != null) drag.held.order else snapshot.ids
    Box(
        Modifier
            .fillMaxWidth()
            .height(totalH)
            .pointerInput(drag) { gridGestures(drag) },
        contentAlignment = AbsoluteAlignment.TopLeft,
    ) {
        order.forEachIndexed { index, id ->
            val site = snapshot.byId[id] ?: return@forEachIndexed
            key(id) { PlacedSite(drag, snapshot, site, index, cellW, cellH) }
        }
        PlacedAdd(snapshot, order.size, cellW, cellH)
    }
}

@Composable
private fun PlacedSite(drag: GridDrag, snapshot: GridSnapshot, site: Site, index: Int, cellW: Dp, cellH: Dp) {
    val lifted = drag.held.id == site.id
    val settled by animateSlot(snapshot.geo.origin(index), "slot")
    val labels = tileLabels()
    SiteTile(
        site = site,
        index = index,
        editing = snapshot.editing,
        lifted = lifted,
        cellW = cellW,
        cellH = cellH,
        modifier = Modifier
            .absoluteOffset { if (lifted) IntOffset(drag.held.pos.x.roundToInt(), drag.held.pos.y.roundToInt()) else settled }
            .zIndex(if (lifted) 1f else 0f)
            .introDeal(index)
            .tileSemantics(drag, snapshot, site, labels),
    )
}

private class TileLabels(val open: String, val arrange: String, val edit: String, val earlier: String, val later: String)

@Composable
private fun tileLabels() = TileLabels(
    open = stringResource(R.string.home_open_action),
    arrange = stringResource(R.string.home_arrange),
    edit = stringResource(R.string.editor_title_edit),
    earlier = stringResource(R.string.editor_move_earlier),
    later = stringResource(R.string.editor_move_later),
)

private fun Modifier.tileSemantics(drag: GridDrag, snapshot: GridSnapshot, site: Site, labels: TileLabels): Modifier {
    val editing = snapshot.editing
    return semantics(mergeDescendants = true) {
        role = Role.Button
        onClick(label = if (editing) labels.edit else labels.open) {
            if (editing) snapshot.onEdit(site.id) else snapshot.onOpen(site)
            true
        }
        onLongClick(label = labels.arrange) {
            snapshot.onEditing(true)
            true
        }
        if (editing) {
            customActions = listOf(
                CustomAccessibilityAction(labels.earlier) { drag.shift(site.id, -1); true },
                CustomAccessibilityAction(labels.later) { drag.shift(site.id, 1); true },
            )
        }
    }
}

@Composable
private fun PlacedAdd(snapshot: GridSnapshot, index: Int, cellW: Dp, cellH: Dp) {
    val slot by animateSlot(snapshot.geo.origin(index), "addSlot")
    AddTile(
        editing = snapshot.editing,
        cellW = cellW,
        cellH = cellH,
        modifier = Modifier
            .absoluteOffset { slot }
            .introDeal(index)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                onClick { snapshot.onEdit(NEW_SITE); true }
            },
    )
}

@Composable
private fun animateSlot(target: Offset, label: String): State<IntOffset> = animateIntOffsetAsState(
    targetValue = IntOffset(target.x.roundToInt(), target.y.roundToInt()),
    animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
    label = label,
)
