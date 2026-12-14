package com.umbra.browser.cameraui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.umbra.browser.LocalDockInset
import com.umbra.browser.R
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.GlassCard
import com.umbra.browser.designsystem.components.ToggleSwitch
import com.umbra.browser.designsystem.components.dashedOutline
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.icons.AppIconView
import com.umbra.browser.designsystem.theme.AppShape
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.press
import com.umbra.browser.sound.ImportCard
import com.umbra.browser.sound.ProblemCard

@Composable
fun CameraPanel(ui: CameraUi) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 19.dp, end = 19.dp, top = 16.dp, bottom = 16.dp + LocalDockInset.current),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        if (ui.busy) ImportCard(ui.importName)
        ui.problem?.let { ProblemCard(it, null, ui::dismissProblem) }
        Thumbs(ui)
        CameraActions(ui)
        UseRow(ui)
    }
}

@Composable
private fun Thumbs(ui: CameraUi) {
    val state = ui.state
    val remove = stringResource(R.string.camera_remove)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        state.entries.forEach { item ->
            CameraThumb(
                state, item, item.id == state.entry?.id,
                Modifier.press({ state.select(item.id) }, { ui.deleting = item.id }, remove),
            )
        }
        AddCell(ui::add)
    }
}

@Composable
private fun AddCell(onAdd: () -> Unit) {
    val colors = Theme.colors
    val add = stringResource(R.string.media_add)
    Box(
        Modifier.size(54.dp).dashedOutline(colors.textMuted.copy(alpha = 0.4f), 14.dp).semantics { contentDescription = add }.press(onAdd),
        Alignment.Center,
    ) {
        AppIconView(AppIcon.ADD, colors.textSecondary, size = 22.dp)
    }
}

@Composable
private fun UseRow(ui: CameraUi) {
    val state = ui.state
    val label = stringResource(R.string.camera_toggle)
    val has = state.entry != null
    GlassCard(Modifier.fillMaxWidth().alpha(if (has) 1f else 0.45f), active = state.enabled, shape = AppShape.Bar) {
        Row(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = 66.dp).padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppText(label, Modifier.weight(1f).padding(start = 4.dp), AppType.heading, maxLines = 2)
            ToggleSwitch(state.enabled, { if (has) state.switch(it) }, label)
        }
    }
}
