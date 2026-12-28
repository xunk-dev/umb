package com.zerox00.browser.replay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import org.json.JSONObject

@Composable
internal fun ReplayEditor(macro: Macro, wire: ReplayWire, onClose: () -> Unit) {
    var draft by remember(macro) { mutableStateOf(macro) }
    var saved by remember(macro) { mutableStateOf(false) }
    var showNet by remember(macro) { mutableStateOf(false) }
    var blocked by remember(macro) { mutableStateOf(false) }
    GlassCard(Modifier.padding(top = 56.dp, start = 8.dp, end = 8.dp).fillMaxWidth().background(Theme.colors.background, AppShape.Tile), active = true) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassField(draft.name, { draft = draft.copy(name = it.take(ReplayOps.MAX_NAME)) }, stringResource(R.string.replay_name_hint))
            GlassToggle(stringResource(R.string.replay_kind_toggle), draft.kind == MacroKind.REQUESTS, { on ->
                val target = if (on) MacroKind.REQUESTS else MacroKind.UI
                blocked = !ReplayReqOps.canSwitch(draft, target)
                draft = ReplayReqOps.switchTo(draft, target)
            })
            if (blocked) AppText(stringResource(R.string.replay_kind_blocked), style = AppType.caption, color = Theme.colors.accentBright)
            if (draft.kind == MacroKind.REQUESTS) {
                RequestEditor(draft) { draft = it }
                SocketToggle(draft) { draft = it }
                CompareButton(draft) {
                    wire.save(ReplayOps.rename(draft, draft.name))
                    onClose()
                    wire.recordAgain(draft.id)
                }
            } else {
                UiSteps(draft, { draft = it }, showNet) { showNet = !showNet }
            }
            LoopEditor(draft) { draft = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton(stringResource(R.string.replay_save), {
                    if (!saved && ReplayReqOps.hasData(draft)) {
                        saved = true
                        wire.save(ReplayOps.rename(draft, draft.name))
                        onClose()
                    }
                }, primary = true, icon = AppIcon.CHECK)
                GlassButton(stringResource(R.string.replay_cancel), onClose, icon = AppIcon.CROSS)
            }
        }
    }
}

@Composable
private fun CompareButton(draft: Macro, onStart: () -> Unit) {
    if (draft.id.isEmpty()) return
    AppText(stringResource(R.string.replay_compare_note), style = AppType.caption, color = Theme.colors.textSecondary, maxLines = 5)
    GlassButton(stringResource(R.string.replay_compare_start), onStart, icon = AppIcon.RETRY)
}

@Composable
private fun UiSteps(draft: Macro, onDraft: (Macro) -> Unit, showNet: Boolean, onToggleNet: () -> Unit) {
    GlassToggle(stringResource(R.string.replay_trusted), draft.trusted, { onDraft(draft.copy(trusted = it)) })
    AppText(stringResource(R.string.replay_steps, draft.steps.size), style = AppType.caption, color = Theme.colors.textSecondary)
    LazyColumn(Modifier.heightIn(max = 240.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        itemsIndexed(draft.steps) { at, step ->
            StepRow(step, { onDraft(ReplayOps.setDelay(draft, at, it)) }, { onDraft(ReplayDynOps.setStepWait(draft, at, it)) }, { onDraft(ReplayDynOps.setStepCond(draft, at, it)) }, { onDraft(ReplayPool.set(draft, at, it)) }, { onDraft(ReplayPool.setSimilar(draft, at, it)) }) {
                onDraft(ReplayOps.deleteStep(draft, at))
            }
        }
    }
    if (draft.net.isNotEmpty()) NetLog(draft.net, showNet, onToggleNet)
}

@Composable
private fun SocketToggle(draft: Macro, onDraft: (Macro) -> Unit) {
    if (draft.reqs.none { ReplayDyn.isFrame(it.data) }) return
    GlassToggle(stringResource(R.string.replay_ws_toggle), draft.ws, { onDraft(ReplayDynOps.setWs(draft, it)) })
    AppText(stringResource(R.string.replay_ws_note), style = AppType.caption, color = Theme.colors.textSecondary, maxLines = 4)
}

@Composable
private fun StepRow(step: ReplayStep, onDelay: (Int) -> Unit, onWait: (JSONObject?) -> Unit, onCond: (JSONObject?) -> Unit, onPool: (List<String>) -> Unit, onSimilar: (Boolean) -> Unit, onRemove: () -> Unit) {
    var text by remember(step) { mutableStateOf(step.delay.toString()) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        StepLine(step, text, { text = it }, onDelay, onRemove)
        PoolEditor(step, onPool)
        if (step.type == "click" || step.type == "tap") {
            GlassToggle(stringResource(R.string.replay_similar), step.data.optBoolean("rn"), onSimilar)
        }
        WaitEditor(step.data.optJSONObject("wu"), onWait)
        CondEditor(step.data.optJSONObject("cd"), onCond)
    }
}

@Composable
private fun StepLine(step: ReplayStep, text: String, onText: (String) -> Unit, onDelay: (Int) -> Unit, onRemove: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        AppText(ReplayOps.summary(step), Modifier.weight(1f), style = AppType.caption, maxLines = 2)
        GlassField(
            value = text,
            onValueChange = { value ->
                val digits = value.filter { it.isDigit() }.take(6)
                onText(digits)
                digits.toIntOrNull()?.let(onDelay)
            },
            hint = stringResource(R.string.replay_delay_hint),
            modifier = Modifier.width(96.dp),
            ltr = true,
            keyboardType = KeyboardType.Number,
        )
        GlassButton(stringResource(R.string.replay_remove), onRemove, icon = AppIcon.TRASH, iconOnly = true)
    }
}

@Composable
private fun NetLog(net: List<NetEntry>, shown: Boolean, onToggle: () -> Unit) {
    val label = if (shown) stringResource(R.string.replay_net_hide) else stringResource(R.string.replay_net_show, net.size)
    GlassButton(label, onToggle)
    if (!shown) return
    AppText(stringResource(R.string.replay_net_note), style = AppType.caption, color = Theme.colors.textSecondary, maxLines = 3)
    LazyColumn(Modifier.heightIn(max = 160.dp)) {
        items(net) { AppText("${it.method} ${it.status} ${it.ms}ms ${it.url}", style = AppType.caption, maxLines = 1) }
    }
}
