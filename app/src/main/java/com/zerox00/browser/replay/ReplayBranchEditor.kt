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
import org.json.JSONObject

@Composable
internal fun BranchEditor(req: ReplayReq, onChange: (JSONObject?) -> Unit) {
    val saved = req.data.optJSONObject("br")
    var open by remember { mutableStateOf(false) }
    val label = if (saved == null) R.string.replay_branch_none else R.string.replay_branch_set
    GlassButton(stringResource(label), { open = !open })
    if (!open) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BranchForm(req.id, saved, onChange)
        if (saved != null) {
            GlassButton(stringResource(R.string.replay_branch_clear), {
                onChange(null)
                open = false
            }, icon = AppIcon.TRASH)
        }
    }
}

@Composable
private fun BranchForm(id: Int, saved: JSONObject?, onChange: (JSONObject?) -> Unit) {
    var condition by remember { mutableStateOf(saved) }
    var action by remember { mutableStateOf(saved?.optString("do") ?: "run") }
    var number by remember { mutableStateOf(saved?.takeIf { it.has("to") }?.let { it.optInt("to") + 1 } ?: 0) }
    AppText(stringResource(R.string.replay_branch_when), style = AppType.label)
    RuleForm(saved) { condition = it }
    AppText(stringResource(R.string.replay_branch_then), style = AppType.label)
    ActionRow(action) { action = it }
    if (action != "stop") TextRow(R.string.replay_branch_number, number.toString()) { number = it.toIntOrNull() ?: 0 }
    val draft = condition?.let { JSONObject(it.toString()).put("do", action).put("to", number - 1) }
    if (ReplayBranch.clean(draft, id) != null) {
        GlassButton(stringResource(R.string.replay_extract_apply), { onChange(draft) }, primary = true)
    }
}

@Composable
private fun ActionRow(action: String, onPick: (String) -> Unit) {
    val labels = listOf(R.string.replay_branch_run, R.string.replay_branch_skip, R.string.replay_branch_stop)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ReplayBranch.ACTIONS.zip(labels).forEach { (value, label) ->
            GlassButton(stringResource(label), { onPick(value) }, primary = action == value)
        }
    }
}
