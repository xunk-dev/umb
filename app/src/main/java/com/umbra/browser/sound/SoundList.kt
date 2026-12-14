package com.umbra.browser.sound

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.umbra.browser.LocalDockInset
import com.umbra.browser.R
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.dashedOutline
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.press

@Composable
fun SoundList(ui: SoundsUi) {
    val state = ui.state
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 19.dp, end = 19.dp, top = 16.dp, bottom = 16.dp + LocalDockInset.current),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (ui.busy) item(key = "importing") { ImportCard(ui.importName) }
        ui.problem?.let { problem ->
            item(key = "problem") { ProblemCard(problem, problemHint(problem), ui::dismissProblem) }
        }
        if (state.items.isEmpty() && !ui.busy) item(key = "drop") { DropBox(ui::add) }
        items(state.items, key = { it.id }) { entry ->
            SoundRow(entry, entry.id == state.activeId, { state.activate(entry.id) }, { ui.editing = entry.id })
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
