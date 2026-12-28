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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.GlassButton
import com.zerox00.browser.designsystem.components.GlassField
import com.zerox00.browser.designsystem.components.GlassToggle
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import org.json.JSONObject

@Composable
internal fun LoopEditor(macro: Macro, onChange: (Macro) -> Unit) {
    if (ReplayDynOps.size(macro) == 0) return
    val spec = macro.loop
    val on = spec?.optBoolean("on", true) == true
    GlassToggle(stringResource(R.string.replay_loop_toggle), on, { want ->
        val base = JSONObject((spec ?: ReplayDynOps.newLoop(macro)).toString())
        onChange(ReplayDynOps.setLoop(macro, base.put("on", want)))
    })
    if (spec == null || !on) return
    fun edit(change: (JSONObject) -> Unit) {
        val next = ReplayDynOps.setLoop(macro, JSONObject(spec.toString()).also(change))
        if (next.loop != null) onChange(next)
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        AppText(stringResource(R.string.replay_loop_note), style = AppType.caption, color = Theme.colors.textSecondary, maxLines = 4)
        NumRow(R.string.replay_loop_from, spec.optInt("from") + 1) { v -> edit { it.put("from", v - 1) } }
        NumRow(R.string.replay_loop_to, spec.optInt("to") + 1) { v -> edit { it.put("to", v - 1) } }
        NumRow(R.string.replay_loop_max, spec.optInt("max")) { v -> edit { it.put("max", v) } }
        NumRow(R.string.replay_loop_gap, spec.optInt("gap")) { v -> edit { it.put("gap", v) } }
        NumRow(R.string.replay_loop_time, spec.optInt("left") / MS) { v -> edit { it.put("left", v * MS) } }
        StopEditor(spec.optJSONObject("stop"), macro.kind == MacroKind.REQUESTS) { stop ->
            edit { if (stop == null) it.remove("stop") else it.put("stop", stop) }
        }
    }
}

@Composable
private fun NumRow(label: Int, value: Int, onValue: (Int) -> Unit) {
    var text by remember { mutableStateOf(value.toString()) }
    AppText(stringResource(label), style = AppType.caption, color = Theme.colors.textSecondary)
    GlassField(
        value = text,
        onValueChange = { raw ->
            text = raw.filter { it.isDigit() }.take(6)
            text.toIntOrNull()?.let(onValue)
        },
        hint = stringResource(label),
        modifier = Modifier.fillMaxWidth(),
        ltr = true,
        keyboardType = KeyboardType.Number,
    )
}

@Composable
private fun StopEditor(stop: JSONObject?, withResp: Boolean, onStop: (JSONObject?) -> Unit) {
    var kind by remember { mutableStateOf(stop?.optString("k").orEmpty()) }
    val pick = { next: String ->
        kind = next
        onStop(if (next.isEmpty()) null else draft(next))
    }
    AppText(stringResource(R.string.replay_loop_stop), style = AppType.label)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassButton(stringResource(R.string.replay_stop_none), { pick("") }, primary = kind.isEmpty())
        GlassButton(stringResource(R.string.replay_stop_miss), { pick("miss") }, primary = kind == "miss")
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassButton(stringResource(R.string.replay_stop_text), { pick("text") }, primary = kind == "text")
        if (withResp) GlassButton(stringResource(R.string.replay_stop_resp), { pick("resp") }, primary = kind == "resp")
    }
    if (kind.isNotEmpty()) StopFields(stop ?: draft(kind), kind, onStop)
}

private fun draft(kind: String): JSONObject =
    JSONObject().put("k", kind).put("sel", "").put("text", "").put("p", "").put("v", "").put("i", -1)

@Composable
private fun StopFields(stop: JSONObject, kind: String, onStop: (JSONObject?) -> Unit) {
    val put = { key: String, value: String -> onStop(JSONObject(stop.toString()).put(key, value)) }
    if (kind != "resp") TextRow(R.string.replay_loop_sel, stop.optString("sel")) { put("sel", it) }
    if (kind == "text") TextRow(R.string.replay_loop_value, stop.optString("text")) { put("text", it) }
    if (kind == "resp") {
        TextRow(R.string.replay_loop_path, stop.optString("p")) { put("p", it) }
        TextRow(R.string.replay_loop_value, stop.optString("v")) { put("v", it) }
    }
}

@Composable
internal fun TextRow(label: Int, value: String, onValue: (String) -> Unit) {
    var text by remember { mutableStateOf(value) }
    AppText(stringResource(label), style = AppType.caption, color = Theme.colors.textSecondary)
    GlassField(text, { text = it.take(FIELD_MAX); onValue(text) }, stringResource(label), Modifier.fillMaxWidth(), ltr = true)
}

private const val MS = 1000
private const val FIELD_MAX = 200
