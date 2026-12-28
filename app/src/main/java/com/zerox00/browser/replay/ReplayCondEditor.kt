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
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import org.json.JSONObject

@Composable
internal fun CondEditor(spec: JSONObject?, onChange: (JSONObject?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val kind = spec?.optString("k").orEmpty()
    val label = if (kind.isEmpty()) stringResource(R.string.replay_cond_none) else stringResource(R.string.replay_cond_set, condName(kind))
    GlassButton(label, { open = !open })
    if (!open) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CondForm(spec, onChange)
        if (spec != null) GlassButton(stringResource(R.string.replay_cond_clear), { onChange(null) }, icon = AppIcon.TRASH)
    }
}

@Composable
private fun CondForm(spec: JSONObject?, onChange: (JSONObject?) -> Unit) {
    var kind by remember { mutableStateOf(spec?.optString("k") ?: "visible") }
    val draft = remember { JSONObject(spec?.toString() ?: "{}") }
    val put = { key: String, value: String ->
        draft.put("k", kind).put(key, value)
        onChange(ReplayDyn.cond(draft))
    }
    AppText(stringResource(R.string.replay_cond_note), style = AppType.caption, color = Theme.colors.textSecondary, maxLines = 3)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassButton(stringResource(R.string.replay_cond_visible), { kind = "visible" }, primary = kind == "visible")
        GlassButton(stringResource(R.string.replay_cond_gone), { kind = "gone" }, primary = kind == "gone")
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassButton(stringResource(R.string.replay_cond_text), { kind = "text" }, primary = kind == "text")
        GlassButton(stringResource(R.string.replay_cond_notext), { kind = "notext" }, primary = kind == "notext")
    }
    TextRow(R.string.replay_loop_sel, draft.optString("sel")) { put("sel", it) }
    if (kind == "text" || kind == "notext") TextRow(R.string.replay_loop_value, draft.optString("text")) { put("text", it) }
}

@Composable
private fun condName(kind: String): String = stringResource(
    when (kind) {
        "visible" -> R.string.replay_cond_visible
        "gone" -> R.string.replay_cond_gone
        "text" -> R.string.replay_cond_text
        else -> R.string.replay_cond_notext
    },
)
