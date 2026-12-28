package com.zerox00.browser.replay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.GlassButton
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme

@Composable
internal fun ExtractEditor(macro: Macro, req: ReplayReq, onChange: (Macro) -> Unit) {
    var open by remember { mutableStateOf(false) }
    var field by remember { mutableStateOf<SendField?>(null) }
    val fields = ReplayExtract.fields(req)
    if (req.id == 0 || fields.isEmpty()) return
    GlassButton(stringResource(R.string.replay_extract), { open = !open })
    if (!open) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        AppText(stringResource(R.string.replay_extract_field), style = AppType.label)
        fields.forEach { item -> GlassButton(whereLabel(item.where) + " " + item.name, { field = item }, primary = field == item) }
        field?.let { ExtractForm(macro, req, it, onChange) }
    }
}

@Composable
private fun ExtractForm(macro: Macro, req: ReplayReq, field: SendField, onChange: (Macro) -> Unit) {
    var from by remember(field) { mutableStateOf(req.id) }
    var path by remember(field) { mutableStateOf("") }
    var before by remember(field) { mutableStateOf("") }
    var after by remember(field) { mutableStateOf("") }
    var pick by remember(field) { mutableStateOf("first") }
    TextRow(R.string.replay_extract_from, from.toString()) { from = it.toIntOrNull() ?: 0 }
    val source = macro.reqs.firstOrNull { it.id == from - 1 }?.data?.optString("pv").orEmpty()
    if (source.isNotEmpty()) AppText(source, style = AppType.caption, color = Theme.colors.textSecondary, maxLines = 6)
    TextRow(R.string.replay_loop_path, path) { path = it }
    TextRow(R.string.replay_extract_before, before) { before = it }
    TextRow(R.string.replay_extract_after, after) { after = it }
    PickRow(pick) { pick = it }
    val rule = ExtractRule(from - 1, path, before, after, pick)
    if (ReplayExtract.valid(req, field, rule)) {
        GlassButton(stringResource(R.string.replay_extract_apply), { onChange(ReplayExtract.set(macro, req.id, field, rule)) }, primary = true)
    }
}

@Composable
private fun PickRow(pick: String, onPick: (String) -> Unit) {
    val labels = listOf(R.string.replay_pick_first, R.string.replay_pick_last, R.string.replay_pick_random)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ReplayExtract.PICKS.zip(labels).forEach { (value, label) ->
            GlassButton(stringResource(label), { onPick(value) }, primary = pick == value)
        }
    }
}
