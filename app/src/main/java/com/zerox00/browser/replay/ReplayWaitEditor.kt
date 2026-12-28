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
internal fun WaitEditor(spec: JSONObject?, onChange: (JSONObject?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val kind = spec?.optString("k").orEmpty()
    val label = if (kind.isEmpty()) stringResource(R.string.replay_wait_none) else stringResource(R.string.replay_wait_set, waitName(kind))
    GlassButton(label, { open = !open })
    if (!open) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (kind == "region") RegionWait(spec, onChange) else WaitForm(spec, onChange)
        if (spec != null) GlassButton(stringResource(R.string.replay_wait_clear), { onChange(null) }, icon = AppIcon.TRASH)
    }
}

@Composable
private fun WaitForm(spec: JSONObject?, onChange: (JSONObject?) -> Unit) {
    var kind by remember { mutableStateOf(spec?.optString("k") ?: "visible") }
    val draft = remember { JSONObject(spec?.toString() ?: "{}") }
    val put = { key: String, value: Any ->
        draft.put("k", kind).put(key, value)
        ReplayDyn.wait(draft)?.let { onChange(it) }
        Unit
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassButton(stringResource(R.string.replay_wait_visible), { kind = "visible" }, primary = kind == "visible")
        GlassButton(stringResource(R.string.replay_wait_text), { kind = "text" }, primary = kind == "text")
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassButton(stringResource(R.string.replay_wait_req), { kind = "req" }, primary = kind == "req")
        GlassButton(stringResource(R.string.replay_wait_resp), { kind = "resp" }, primary = kind == "resp")
    }
    if (kind == "visible" || kind == "text") TextRow(R.string.replay_loop_sel, draft.optString("sel")) { put("sel", it) }
    if (kind == "text") TextRow(R.string.replay_loop_value, draft.optString("text")) { put("text", it) }
    if (kind == "req") TextRow(R.string.replay_wait_path, draft.optString("pt")) { put("pt", it) }
    if (kind == "resp") TextRow(R.string.replay_loop_path, draft.optString("p")) { put("p", it) }
    TextRow(R.string.replay_wait_timeout, draft.optInt("to", DEFAULT_TO).toString()) { text ->
        text.toIntOrNull()?.let { put("to", it) }
    }
}

@Composable
private fun RegionWait(spec: JSONObject?, onChange: (JSONObject?) -> Unit) {
    AppText(stringResource(R.string.replay_wait_region_note), style = AppType.caption, color = Theme.colors.accentBright, maxLines = 4)
    TextRow(R.string.replay_wait_tol, (spec?.optInt("tol") ?: 0).toString()) { text ->
        val tol = text.toIntOrNull() ?: return@TextRow
        spec?.let { onChange(JSONObject(it.toString()).put("tol", tol)) }
    }
}

@Composable
private fun waitName(kind: String): String = stringResource(
    when (kind) {
        "visible" -> R.string.replay_wait_visible
        "text" -> R.string.replay_wait_text
        "req" -> R.string.replay_wait_req
        "resp" -> R.string.replay_wait_resp
        else -> R.string.replay_wait_region
    },
)

private const val DEFAULT_TO = 10_000
