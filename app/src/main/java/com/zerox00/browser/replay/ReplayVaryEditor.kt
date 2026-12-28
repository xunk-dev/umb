package com.zerox00.browser.replay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.GlassButton
import com.zerox00.browser.designsystem.components.GlassField
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import org.json.JSONArray

@Composable
internal fun VaryEditor(macro: Macro, req: ReplayReq, onChange: (Macro) -> Unit) {
    AppText(stringResource(R.string.replay_vary_title), style = AppType.label)
    ReplayDynOps.varyList(req).forEachIndexed { at, item ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppText(ReplayDynOps.varyLine(item), Modifier.weight(1f), style = AppType.caption, maxLines = 2)
            GlassButton(stringResource(R.string.replay_vary_remove), { onChange(ReplayDynOps.removeVary(macro, req.id, at)) }, icon = AppIcon.TRASH, iconOnly = true)
        }
    }
    VaryForm(macro, req, onChange)
}

@Composable
private fun VaryForm(macro: Macro, req: ReplayReq, onChange: (Macro) -> Unit) {
    var where by remember(req.id) { mutableStateOf("j") }
    var mode by remember(req.id) { mutableStateOf("list") }
    var name by remember(req.id) { mutableStateOf("") }
    val parts = remember(req.id) { mutableStateOf(listOf("", "", "", "")) }
    var bad by remember(req.id) { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("j", "q", "f").forEach { GlassButton(whereLabel(it), { where = it }, primary = where == it) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassButton(stringResource(R.string.replay_vary_list), { mode = "list" }, primary = mode == "list")
        GlassButton(stringResource(R.string.replay_vary_range), { mode = "range" }, primary = mode == "range")
        GlassButton(stringResource(R.string.replay_vary_rule), { mode = "rule" }, primary = mode == "rule")
    }
    GlassField(name, { name = it.take(NAME_MAX) }, stringResource(R.string.replay_vary_name), Modifier.fillMaxWidth(), ltr = true)
    val hints = hintsFor(mode)
    hints.forEachIndexed { at, hint ->
        GlassField(parts.value[at], { text -> parts.value = parts.value.toMutableList().also { it[at] = text.take(VALUE_MAX) } }, hint, Modifier.fillMaxWidth(), ltr = true)
    }
    if (bad) AppText(stringResource(R.string.replay_vary_bad), style = AppType.caption, color = Theme.colors.accentBright, maxLines = 3)
    GlassButton(stringResource(R.string.replay_vary_add), {
        val p = parts.value
        val item = ReplayDynOps.varyItem(where, name, mode, p[0], p[1], p[2], p[3])
        bad = ReplayDyn.vary(JSONArray().put(item)).length() == 0
        if (!bad) {
            onChange(ReplayDynOps.addVary(macro, req.id, item))
            name = ""
            parts.value = listOf("", "", "", "")
        }
    }, icon = AppIcon.ADD)
}

@Composable
private fun hintsFor(mode: String): List<String> = when (mode) {
    "list" -> listOf(stringResource(R.string.replay_vary_values))
    "range" -> listOf(stringResource(R.string.replay_vary_lo), stringResource(R.string.replay_vary_hi))
    else -> listOf(
        stringResource(R.string.replay_loop_sel),
        stringResource(R.string.replay_vary_has),
        stringResource(R.string.replay_vary_yes),
        stringResource(R.string.replay_vary_no),
    )
}

private const val NAME_MAX = 200
private const val VALUE_MAX = 400
