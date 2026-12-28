package com.zerox00.browser.replay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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

@Composable
internal fun RequestDetail(macro: Macro, req: ReplayReq, onChange: (Macro) -> Unit, onBack: () -> Unit) {
    val status = ReplayReqOps.status(req, macro.steps.size)
    val data = req.data
    Column(
        Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        GlassButton(stringResource(R.string.replay_req_back), onBack, icon = AppIcon.ARROW_LEFT)
        AppText(stringResource(R.string.replay_req_item, req.id + 1, ReplayReqOps.line(req)), style = AppType.label, maxLines = 3)
        Section(R.string.replay_req_url, req.url)
        AppText(reqStateLabel(status.state) + " " + reqReason(status), style = AppType.label, color = Theme.colors.accentBright, maxLines = 3)
        AppText(stringResource(R.string.replay_req_recorded, req.status, data.optInt("ms")), style = AppType.caption, color = Theme.colors.textSecondary)
        val cause = data.optInt("c", -1)
        AppText(
            if (cause >= 0) stringResource(R.string.replay_req_cause, cause + 1) else stringResource(R.string.replay_req_cause_auto),
            style = AppType.caption,
            color = Theme.colors.textSecondary,
        )
        val needed = ReplayReqOps.requiredBy(macro.reqs, req.id)
        if (needed.isNotEmpty()) {
            AppText(stringResource(R.string.replay_req_required, needed.joinToString(", ") { (it + 1).toString() }), style = AppType.caption)
        }
        Section(R.string.replay_req_headers, headerText(req))
        BodyField(macro, req, onChange)
        if (data.optString("pv").isNotEmpty()) Section(R.string.replay_req_preview, data.optString("pv"))
        Bindings(req)
        if (data.optBoolean("ok", true) && !ReplayDyn.isFrame(data)) ExtractEditor(macro, req, onChange)
        if (!ReplayDyn.isFrame(data)) {
            RuleEditor(data.optJSONObject("ex"), data.optString("pv")) { onChange(ReplayDynOps.setReqRule(macro, req.id, it)) }
        }
        if (!ReplayDyn.isFrame(data)) {
            BranchEditor(req) { onChange(ReplayDynOps.setReqBranch(macro, req.id, it)) }
        }
        WaitEditor(data.optJSONObject("wu")) { onChange(ReplayDynOps.setReqWait(macro, req.id, it)) }
        CondEditor(data.optJSONObject("cd")) { onChange(ReplayDynOps.setReqCond(macro, req.id, it)) }
        if (data.optBoolean("ok", true)) VaryEditor(macro, req, onChange)
    }
}

@Composable
private fun BodyField(macro: Macro, req: ReplayReq, onChange: (Macro) -> Unit) {
    val editable = req.data.optString("bk") != "none" && req.data.optBoolean("ok", true)
    var text by remember(req.id) { mutableStateOf(req.data.optString("bd")) }
    AppText(stringResource(R.string.replay_req_body), style = AppType.label)
    if (editable) {
        GlassField(
            value = text,
            onValueChange = { value ->
                text = value.take(ReplayOps.MAX_BODY)
                onChange(ReplayReqOps.setBody(macro, req.id, text))
            },
            hint = stringResource(R.string.replay_req_body),
            modifier = Modifier.fillMaxWidth(),
            ltr = true,
            singleLine = false,
        )
    } else {
        AppText(text, style = AppType.caption, color = Theme.colors.textSecondary, maxLines = 6)
    }
}

@Composable
private fun Bindings(req: ReplayReq) {
    AppText(stringResource(R.string.replay_req_binds), style = AppType.label)
    val views = ReplayReqOps.bindingViews(req)
    if (views.isEmpty()) AppText(stringResource(R.string.replay_req_nobinds), style = AppType.caption, color = Theme.colors.textSecondary)
    views.forEach { view ->
        AppText(
            whereLabel(view.where) + " " + view.name + " = " + view.source + " (" + bindLabel(view.state) + ")",
            Modifier.padding(start = 6.dp),
            style = AppType.caption,
            maxLines = 3,
        )
    }
}

@Composable
private fun Section(title: Int, text: String) {
    AppText(stringResource(title), style = AppType.label)
    AppText(text.ifEmpty { "-" }, style = AppType.caption, color = Theme.colors.textSecondary, maxLines = 8)
}

private fun headerText(req: ReplayReq): String {
    val headers = req.data.optJSONObject("h") ?: return ""
    return headers.keys().asSequence().toList().joinToString("\n") { it + ": " + headers.optString(it) }
}
