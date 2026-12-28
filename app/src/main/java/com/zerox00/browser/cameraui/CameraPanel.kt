package com.zerox00.browser.cameraui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.zerox00.browser.LocalDockInset
import com.zerox00.browser.R
import com.zerox00.browser.camera.CameraEntry
import com.zerox00.browser.camera.CameraWarning
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.GlassCard
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.press
import com.zerox00.browser.shake
import com.zerox00.browser.sound.ImportCard
import com.zerox00.browser.sound.ProblemCard

@Composable
fun CameraPanel(ui: CameraUi) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 19.dp, end = 19.dp, top = 16.dp, bottom = 16.dp + LocalDockInset.current),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        if (ui.busy) ImportCard(ui.importName, ui::cancelImport)
        ui.problem?.let { ProblemCard(it, null, ui::dismissProblem) }
        ui.removed?.let { UndoCard(it.entry.name, ui::undo, ui::keepRemoved) }
        ui.state.entry?.let { Warnings(ui, it) }
        LibraryStrip(ui)
        val entry = ui.state.entry
        if (entry == null) Hint(R.string.camera_toggle_hint) else SourceTools(ui, entry)
    }
}

@Composable
private fun Hint(text: Int) {
    AppText(stringResource(text), style = AppType.small, color = Theme.colors.textMuted)
}

@Composable
private fun UndoCard(name: String, onUndo: () -> Unit, onClose: () -> Unit) {
    val colors = Theme.colors
    val dismiss = stringResource(R.string.sounds_dismiss)
    GlassCard(Modifier.fillMaxWidth().shake(name), shape = AppShape.Bar) {
        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            AppText(stringResource(R.string.camera_removed, name), Modifier.weight(1f).padding(vertical = 14.dp), AppType.body, maxLines = 1)
            Box(Modifier.height(44.dp).press(onUndo).padding(horizontal = 12.dp), Alignment.Center) {
                AppText(stringResource(R.string.camera_undo), style = AppType.label, color = colors.accentBright)
            }
            Box(Modifier.size(44.dp).semantics { contentDescription = dismiss }.press(onClose), Alignment.Center) {
                AppIconView(AppIcon.CROSS, colors.textSecondary, size = 16.dp)
            }
        }
    }
}

@Composable
private fun Warnings(ui: CameraUi, entry: CameraEntry) {
    val found = key(entry.id) { produceState(emptyList<CameraWarning>()) { value = ui.state.warnings(entry) }.value }
    found.forEach {
        val text = if (it == CameraWarning.HEVC) R.string.camera_warn_hevc else R.string.camera_warn_large
        AppText(stringResource(text), style = AppType.small, color = Theme.colors.accentBright)
    }
}
