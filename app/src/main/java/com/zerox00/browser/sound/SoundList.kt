package com.zerox00.browser.sound

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zerox00.browser.LocalDockInset
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.dashedOutline
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.press
import com.zerox00.browser.riseIn
import com.zerox00.browser.shrinkOut
import kotlinx.coroutines.delay

@Composable
fun SoundList(ui: SoundsUi) {
    val state = ui.state
    var settled by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(700)
        settled = true
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 19.dp, end = 19.dp, top = 16.dp, bottom = 16.dp + LocalDockInset.current),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (ui.busy) item(key = "importing") { ImportCard(ui.importName, ui::cancelImport) }
        ui.problem?.let { problem ->
            item(key = "problem") { ProblemCard(problem, problemHint(problem), ui::dismissProblem) }
        }
        if (state.items.isEmpty() && !ui.busy) item(key = "drop") { DropBox(ui::add) }
        itemsIndexed(state.items, key = { _, it -> it.id }) { index, entry ->
            val actions = SoundRowActions({ state.activate(entry.id) }, { ui.togglePreview(entry) }, { ui.editing = entry.id })
            val place = Modifier.animateItem(fadeInSpec = null, placementSpec = tween(260), fadeOutSpec = null)
                .riseIn(index, !settled)
                .shrinkOut(ui.leaving == entry.id)
            Box(place) { SoundRow(entry, entry.id == state.activeId, ui.preview.playingId == entry.id, actions) }
        }
    }
}

@Composable
private fun DropBox(onClick: () -> Unit) {
    val colors = Theme.colors
    Box(
        Modifier
            .fillMaxWidth()
            .height(66.dp)
            .dashedOutline(colors.textMuted.copy(alpha = 0.4f))
            .press(onClick),
        contentAlignment = Alignment.Center,
    ) {
        AppText(stringResource(R.string.sounds_drop), color = colors.textMuted)
    }
}
