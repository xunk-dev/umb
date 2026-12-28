package com.zerox00.browser.replay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.GlassButton
import com.zerox00.browser.designsystem.components.GlassCard
import com.zerox00.browser.designsystem.components.GlassToggle
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme

@Composable
internal fun ReplayCompareCard(report: CompareReport, wire: ReplayWire) {
    var picked by remember(report) {
        mutableStateOf(report.findings.indices.filter { report.findings[it].advised }.toSet())
    }
    Box(Modifier.fillMaxSize().padding(12.dp), contentAlignment = Alignment.Center) {
        GlassCard(Modifier.fillMaxWidth().background(Theme.colors.background, AppShape.Tile), active = true) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Header(report)
                LazyColumn(Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(report.findings) { at, finding ->
                        FindingRow(report.macro, finding, at in picked) { on -> picked = if (on) picked + at else picked - at }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (picked.isNotEmpty()) {
                        GlassButton(stringResource(R.string.replay_compare_apply, picked.size), {
                            wire.applyCompare(report.findings.filterIndexed { at, _ -> at in picked })
                        }, primary = true, icon = AppIcon.CHECK)
                    }
                    GlassButton(stringResource(R.string.replay_close), wire::dismiss, icon = AppIcon.CROSS)
                }
            }
        }
    }
}

@Composable
private fun Header(report: CompareReport) {
    AppText(stringResource(R.string.replay_compare_title), style = AppType.heading, maxLines = 2)
    AppText(stringResource(R.string.replay_compare_summary, report.matched, report.total), color = Theme.colors.textSecondary)
    val note = when {
        report.matched == 0 -> R.string.replay_compare_none
        report.findings.isEmpty() -> R.string.replay_compare_clean
        else -> return
    }
    AppText(stringResource(note), style = AppType.label, color = Theme.colors.accentBright, maxLines = 4)
}

@Composable
private fun FindingRow(macro: Macro, finding: Finding, on: Boolean, onToggle: (Boolean) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        val req = macro.reqs.firstOrNull { it.id == finding.id }
        val line = req?.let { (finding.id + 1).toString() + ". " + it.method + " " + ReplayReqOps.path(it) }.orEmpty()
        AppText(line, style = AppType.caption, color = Theme.colors.textSecondary, maxLines = 1)
        val field = if (finding.where == "p") stringResource(R.string.replay_compare_path, finding.name) else finding.name
        if (finding.second.isNotEmpty()) {
            AppText("$field: ${finding.first} → ${finding.second}", style = AppType.caption, maxLines = 3)
        } else if (finding.kind == FindKind.ADOPT) {
            AppText("$field: ${finding.first}", style = AppType.caption, maxLines = 2)
        }
        if (finding.fixable) {
            GlassToggle(explain(finding), on, onToggle)
        } else {
            AppText(explain(finding), style = AppType.label, color = Theme.colors.accentBright, maxLines = 3)
        }
    }
}

@Composable
private fun explain(finding: Finding): String = when (finding.kind) {
    FindKind.LINK -> stringResource(R.string.replay_compare_link, (finding.source?.optInt("i") ?: 0) + 1)
    FindKind.ADOPT -> stringResource(R.string.replay_compare_adopt)
    FindKind.GENERATE -> stringResource(R.string.replay_compare_generate)
    FindKind.RULE -> stringResource(R.string.replay_compare_rule, finding.name, finding.first)
    FindKind.SKIP -> stringResource(R.string.replay_compare_skip)
    FindKind.TYPED -> stringResource(R.string.replay_compare_typed)
    FindKind.UNKNOWN -> stringResource(R.string.replay_compare_unknown)
}
