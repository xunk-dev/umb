package com.zerox00.browser.replay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.GlassButton
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.components.GlassCard
import com.zerox00.browser.designsystem.components.GlassField
import com.zerox00.browser.designsystem.components.GlassToggle
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme

private class Pending(val id: Int, val delete: Boolean)

@Composable
internal fun RequestEditor(macro: Macro, onChange: (Macro) -> Unit) {
    var open by remember { mutableStateOf(-1) }
    val req = macro.reqs.firstOrNull { it.id == open }
    if (req != null) RequestDetail(macro, req, onChange) { open = -1 } else RequestList(macro, onChange) { open = it }
}

@Composable
private fun RequestList(macro: Macro, onChange: (Macro) -> Unit, onOpen: (Int) -> Unit) {
    var pending by remember { mutableStateOf<Pending?>(null) }
    var gap by remember { mutableStateOf(macro.minGap.toString()) }
    AppText(stringResource(R.string.replay_reqs_note), style = AppType.caption, color = Theme.colors.textSecondary, maxLines = 3)
    AppText(stringResource(R.string.replay_gap_label), style = AppType.caption, color = Theme.colors.textSecondary)
    GlassField(
        value = gap,
        onValueChange = { value ->
            gap = value.filter { it.isDigit() }.take(5)
            gap.toIntOrNull()?.let { onChange(ReplayReqOps.setGap(macro, it)) }
        },
        hint = stringResource(R.string.replay_delay_hint),
        modifier = Modifier.width(120.dp),
        ltr = true,
        keyboardType = KeyboardType.Number,
    )
    pending?.let { PendingWarn(macro, it, { next -> onChange(next) }) { pending = null } }
    LazyColumn(Modifier.heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(macro.reqs, key = { it.id }) { req ->
            RequestRow(macro, req, onOpen, { pending = it }, onChange)
        }
    }
}

@Composable
private fun PendingWarn(macro: Macro, ask: Pending, onChange: (Macro) -> Unit, onDone: () -> Unit) {
    val names = ReplayReqOps.requiredBy(macro.reqs, ask.id).joinToString(", ") { (it + 1).toString() }
    AppText(stringResource(R.string.replay_req_warn, names), style = AppType.label, color = Theme.colors.accentBright, maxLines = 3)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val label = if (ask.delete) R.string.replay_delete else R.string.replay_req_off_anyway
        GlassButton(stringResource(label), {
            onChange(if (ask.delete) ReplayReqOps.delete(macro, ask.id) else ReplayReqOps.setEnabled(macro, ask.id, false))
            onDone()
        }, primary = true)
        GlassButton(stringResource(R.string.replay_cancel), onDone, icon = AppIcon.CROSS)
    }
}

@Composable
private fun RequestRow(macro: Macro, req: ReplayReq, onOpen: (Int) -> Unit, onAsk: (Pending) -> Unit, onChange: (Macro) -> Unit) {
    val status = ReplayReqOps.status(req, macro.steps.size)
    val needed = ReplayReqOps.requiredBy(macro.reqs, req.id).isNotEmpty()
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                MethodChip(chipText(req))
                AppText(ReplayReqOps.path(req), Modifier.weight(1f), style = AppType.caption, maxLines = 1)
                AppText(req.status.toString(), style = AppType.caption, color = Theme.colors.textSecondary)
            }
            GlassToggle(stringResource(R.string.replay_req_item, req.id + 1, reqStateLabel(status.state)), req.enabled, { on ->
                if (!on && needed) onAsk(Pending(req.id, false)) else onChange(ReplayReqOps.setEnabled(macro, req.id, on))
            })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton(stringResource(R.string.replay_req_open), { onOpen(req.id) }, icon = AppIcon.CHEVRON)
                GlassButton(stringResource(R.string.replay_delete), {
                    if (needed) onAsk(Pending(req.id, true)) else onChange(ReplayReqOps.delete(macro, req.id))
                }, icon = AppIcon.TRASH, iconOnly = true)
            }
        }
    }
}

@Composable
private fun chipText(req: ReplayReq): String = when {
    !ReplayDyn.isFrame(req.data) -> req.method
    req.data.optString("dir") == "in" -> stringResource(R.string.replay_ws_in)
    else -> stringResource(R.string.replay_ws_out)
}

@Composable
private fun MethodChip(method: String) {
    AppText(
        method,
        Modifier.background(Theme.colors.glassFillActive, AppShape.Field).padding(horizontal = 8.dp, vertical = 2.dp),
        style = AppType.caption,
        maxLines = 1,
    )
}
