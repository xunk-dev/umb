package com.zerox00.browser.cameraui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.zerox00.browser.R
import com.zerox00.browser.camera.CameraEntry
import com.zerox00.browser.camera.CameraKind
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.SmoothEase
import com.zerox00.browser.designsystem.components.dashedOutline
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.press
import com.zerox00.browser.shrinkOut

private val THUMB = 64.dp

@Composable
fun LibraryStrip(ui: CameraUi) {
    val entries = ui.state.entries
    val selected = ui.state.entry?.id
    val list = rememberLazyListState()
    LaunchedEffect(selected, entries.size) {
        val index = entries.indexOfFirst { it.id == selected }
        if (index >= 0 && !list.shows(index)) list.animateScrollToItem(index)
    }
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        Sources(ui, list)
        if (ui.full) AppText(stringResource(R.string.camera_library_full), style = AppType.small, color = Theme.colors.textMuted)
    }
}

@Composable
private fun Sources(ui: CameraUi, list: LazyListState) {
    val entries = ui.state.entries
    val selected = ui.state.entry?.id
    LazyRow(Modifier.fillMaxWidth(), list, PaddingValues(horizontal = 4.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(entries, key = { it.id }) {
            val place = Modifier.animateItem(fadeInSpec = null, placementSpec = tween(260), fadeOutSpec = null)
            Box(place.shrinkOut(ui.leaving == it.id)) { Cell(ui, it, it.id == selected, selected != null && it.id != selected) }
        }
        if (!ui.full) item(key = "add") { AddCell(ui::add) }
    }
}

private fun LazyListState.shows(index: Int): Boolean {
    val item = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index } ?: return false
    return item.offset >= 0 && item.offset + item.size <= layoutInfo.viewportEndOffset
}

@Composable
private fun Cell(ui: CameraUi, item: CameraEntry, selected: Boolean, dimmed: Boolean) {
    val edit = stringResource(R.string.camera_edit)
    val kind = stringResource(if (item.kind == CameraKind.VIDEO) R.string.camera_kind_video else R.string.camera_kind_image)
    val name = item.name.ifBlank { kind }
    val fade = tween<Float>(260, easing = SmoothEase)
    val strength by animateFloatAsState(if (dimmed) 0.3f else 1f, fade, label = "dim")
    val grow by animateFloatAsState(if (selected) 1.1f else if (dimmed) 0.9f else 1f, fade, label = "grow")
    val focus = Modifier.width(THUMB).graphicsLayer {
        alpha = strength
        scaleX = grow
        scaleY = grow
    }
    Column(focus, Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
        Box {
            val tap: () -> Unit = {
                if (selected) {
                    ui.editing = item.id
                } else {
                    ui.state.select(item.id)
                }
            }
            val open = Modifier.semantics { contentDescription = kind + " " + name }
                .press(tap, { ui.editing = item.id }, edit)
            CameraThumb(ui.state, item, selected, open, THUMB)
            if (selected) EditMark(Modifier.align(Alignment.TopEnd))
        }
        val colors = Theme.colors
        AppText(name, style = AppType.small, color = if (selected) colors.textPrimary else colors.textMuted, maxLines = 1)
    }
}

@Composable
private fun EditMark(modifier: Modifier) {
    val colors = Theme.colors
    Box(modifier.padding(3.dp).size(20.dp).background(colors.accent, AppShape.Round), Alignment.Center) {
        AppIconView(AppIcon.EDIT, colors.onAccent, size = 12.dp)
    }
}

@Composable
private fun AddCell(onAdd: () -> Unit) {
    val colors = Theme.colors
    val add = stringResource(R.string.media_add)
    Box(
        Modifier.size(THUMB).dashedOutline(colors.textMuted.copy(alpha = 0.4f), 14.dp).semantics { contentDescription = add }.press(onAdd),
        Alignment.Center,
    ) {
        AppIconView(AppIcon.ADD, colors.textSecondary, size = 22.dp)
    }
}
