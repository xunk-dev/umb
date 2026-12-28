package com.zerox00.browser.replay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.GlassButton
import com.zerox00.browser.designsystem.icons.AppIcon
import org.json.JSONObject

@Composable
internal fun RuleEditor(spec: JSONObject?, preview: String, onChange: (JSONObject?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    var round by remember { mutableStateOf(0) }
    val label = if (spec == null) R.string.replay_rule_none else R.string.replay_rule_set
    GlassButton(stringResource(label), { open = !open })
    if (!open) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        key(round) { RuleForm(spec, onChange) }
        ReplayRule.suggest(preview)?.let { found ->
            GlassButton(stringResource(R.string.replay_rule_suggest), {
                onChange(found)
                round++
            })
        }
        if (spec != null) {
            GlassButton(stringResource(R.string.replay_rule_clear), {
                onChange(null)
                round++
            }, icon = AppIcon.TRASH)
        }
    }
}

@Composable
internal fun RuleForm(spec: JSONObject?, onChange: (JSONObject?) -> Unit) {
    var kind by remember { mutableStateOf(spec?.optString("k") ?: "eq") }
    val draft = remember { JSONObject(spec?.toString() ?: "{}") }
    val put = { key: String, value: String ->
        draft.put("k", kind).put(key, value)
        ReplayRule.clean(draft)?.let { onChange(it) }
        Unit
    }
    val pick = { next: String ->
        kind = next
        draft.put("k", next)
        ReplayRule.clean(draft)?.let { onChange(it) }
        Unit
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassButton(stringResource(R.string.replay_rule_eq), { pick("eq") }, primary = kind == "eq")
        GlassButton(stringResource(R.string.replay_rule_ne), { pick("ne") }, primary = kind == "ne")
        GlassButton(stringResource(R.string.replay_rule_has), { pick("has") }, primary = kind == "has")
    }
    if (kind != "has") TextRow(R.string.replay_loop_path, draft.optString("p")) { put("p", it) }
    TextRow(R.string.replay_loop_value, draft.optString("v")) { put("v", it) }
}
