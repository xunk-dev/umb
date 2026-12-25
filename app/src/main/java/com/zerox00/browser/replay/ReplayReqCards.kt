package com.zerox00.browser.replay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.GlassButton
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.components.GlassCard
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme

@Composable
internal fun ReplayPlanCard(plan: ReqPlan, wire: ReplayWire) {
    CenterCard {
        AppText(stringResource(R.string.replay_plan_title), style = AppType.heading)
        AppText(stringResource(R.string.replay_plan_body, plan.macro.name, plan.total), color = Theme.colors.textSecondary)
        plan.first.forEach { AppText(it, style = AppType.label, color = Theme.colors.accentBright, maxLines = 1) }
        if (plan.total > plan.first.size) {
            AppText(stringResource(R.string.replay_plan_more, plan.total - plan.first.size), style = AppType.caption, color = Theme.colors.textSecondary)
        }
        if (plan.iterations > 0) LoopLines(plan)
        if (plan.changing > 0) AppText(stringResource(R.string.replay_plan_changing, plan.changing), style = AppType.label)
        if (plan.foreign.isNotEmpty()) {
            AppText(stringResource(R.string.replay_plan_foreign), style = AppType.label)
            plan.foreign.forEach { AppText(it, style = AppType.caption, color = Theme.colors.accentBright) }
        }
        AppText(counts(plan), style = AppType.caption, color = Theme.colors.textSecondary, maxLines = 3)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton(stringResource(R.string.replay_plan_send), wire::confirmSend, primary = true, icon = AppIcon.SEND)
            GlassButton(stringResource(R.string.replay_cancel), wire::dismiss, icon = AppIcon.CROSS)
        }
    }
}

@Composable
private fun LoopLines(plan: ReqPlan) {
    AppText(stringResource(R.string.replay_plan_loop, plan.iterations), style = AppType.label)
    AppText(stringResource(R.string.replay_plan_est, plan.estimated), style = AppType.label)
    AppText(stringResource(R.string.replay_plan_gap, plan.gap), style = AppType.caption, color = Theme.colors.textSecondary)
}

@Composable
internal fun ReplayWarnCard(wire: ReplayWire) {
    CenterCard {
        AppText(stringResource(R.string.replay_warn_title), style = AppType.heading)
        AppText(stringResource(R.string.replay_warn_body), color = Theme.colors.textSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton(stringResource(R.string.replay_warn_go), { wire.export(true) }, primary = true, icon = AppIcon.WARN)
            GlassButton(stringResource(R.string.replay_cancel), wire::dismiss, icon = AppIcon.CROSS)
        }
    }
}

@Composable
private fun counts(plan: ReqPlan): String = stringResource(
    R.string.replay_plan_counts,
    plan.counts[ReqState.READY] ?: 0,
    plan.counts[ReqState.LIVE] ?: 0,
    plan.counts[ReqState.NATIVE] ?: 0,
    plan.counts[ReqState.MANUAL] ?: 0,
    plan.counts[ReqState.CANT] ?: 0,
)

@Composable
private fun CenterCard(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
        GlassCard(Modifier.fillMaxWidth().background(Theme.colors.background, AppShape.Tile), active = true) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
        }
    }
}
