package com.zerox00.browser.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.GlassField
import com.zerox00.browser.designsystem.components.HubRow
import com.zerox00.browser.designsystem.components.HubRows
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.ghost.GhostHints
import com.zerox00.browser.press
import com.zerox00.browser.sites.AgentKind
import com.zerox00.browser.sites.BlockRules

@Composable
private fun Caption(label: Int) {
    AppText(stringResource(label), style = AppType.small, color = Theme.colors.textMuted)
}

@Composable
fun AgentRow(draft: SiteDraft, onChange: (SiteDraft) -> Unit) {
    val colors = Theme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Caption(R.string.editor_agent)
        Row(
            Modifier.fillMaxWidth().background(colors.card, AppShape.Segment).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(
                Triple(AgentKind.MOBILE, R.string.agent_mobile, EditorGlyph.PHONE),
                Triple(AgentKind.DESKTOP, R.string.agent_desktop, EditorGlyph.DESKTOP),
                Triple(AgentKind.CUSTOM, R.string.agent_custom, EditorGlyph.CUSTOM),
            ).forEach { (kind, label, glyph) ->
                AgentChoice(label, glyph, draft.agent == kind) { onChange(draft.copy(agent = kind)) }
            }
        }
        AnimatedVisibility(
            visible = draft.agent == AgentKind.CUSTOM,
            enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = 400f)) + fadeIn(tween(220)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
        ) {
            CustomAgentField(draft, onChange)
        }
    }
}

@Composable
private fun CustomAgentField(draft: SiteDraft, onChange: (SiteDraft) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        GlassField(
            value = draft.customAgent,
            onValueChange = { onChange(draft.copy(customAgent = it)) },
            hint = stringResource(R.string.editor_custom_agent),
            ltr = true,
        )
        if (draft.customAgent.isNotBlank() && !GhostHints.chromium(draft.customAgent)) {
            AppText(stringResource(R.string.editor_agent_mismatch), style = AppType.small, color = Theme.colors.accentBright)
        }
    }
}

@Composable
private fun RowScope.AgentChoice(label: Int, glyph: EditorGlyph, chosen: Boolean, onClick: () -> Unit) {
    val colors = Theme.colors
    val fill by animateColorAsState(if (chosen) colors.glassFillActive else Color.Transparent, tween(200), label = "agent")
    val ink by animateColorAsState(if (chosen) colors.accentBright else colors.textMuted, tween(200), label = "agentInk")
    Row(
        Modifier
            .weight(1f)
            .height(44.dp)
            .background(fill, AppShape.Tile)
            .semantics { selected = chosen }
            .press(onClick),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlyphView(glyph, ink)
        AppText(stringResource(label), style = AppType.label, maxLines = 1)
    }
}

@Composable
fun BlockSection(block: BlockRules, onChange: (BlockRules) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        var open by rememberSaveable { mutableStateOf(false) }
        BlockHeader(block, open) { open = !open }
        AnimatedVisibility(open) { BlockTiles(block, onChange) }
    }
}

@Composable
private fun BlockHeader(block: BlockRules, open: Boolean, onToggle: () -> Unit) {
    val chosen = listOfNotNull(
        if (block.images) stringResource(R.string.block_images) else null,
        if (block.video) stringResource(R.string.block_video) else null,
        if (block.feed) stringResource(R.string.block_feed) else null,
        if (block.ads) stringResource(R.string.block_ads) else null,
    )
    HubRows {
        HubRow(
            icon = AppIcon.SHIELD,
            title = stringResource(R.string.editor_blocking),
            subtitle = chosen.joinToString(" · ").ifEmpty { stringResource(R.string.editor_blocking_none) },
            divider = false,
            onClick = onToggle,
            trailing = { AppIconView(if (open) AppIcon.MINUS else AppIcon.ADD, Theme.colors.textMuted, size = 18.dp) },
        )
    }
}

@Composable
private fun BlockTiles(block: BlockRules, onChange: (BlockRules) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val tile = Modifier.weight(1f)
        BlockTile(R.string.block_images, EditorGlyph.IMAGES, block.images, tile) { onChange(block.copy(images = !block.images)) }
        BlockTile(R.string.block_video, EditorGlyph.VIDEO, block.video, tile) { onChange(block.copy(video = !block.video)) }
        BlockTile(R.string.block_feed, EditorGlyph.FEED, block.feed, tile) { onChange(block.copy(feed = !block.feed)) }
        BlockTile(R.string.block_ads, EditorGlyph.ADS, block.ads, tile) { onChange(block.copy(ads = !block.ads)) }
    }
}

@Composable
private fun BlockTile(label: Int, glyph: EditorGlyph, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = Theme.colors
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val fade = tween<Color>(220)
    val fill by animateColorAsState(if (on) colors.accent.copy(alpha = 0.18f) else colors.card, fade, label = "fill")
    val rim by animateColorAsState(if (on) colors.accent.copy(alpha = 0.55f) else colors.cardBorder, fade, label = "rim")
    val ink by animateColorAsState(if (on) colors.accentBright else colors.textMuted, fade, label = "ink")
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 520f),
        label = "scale",
    )
    Column(
        modifier
            .height(74.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .background(fill, AppShape.Segment)
            .border(1.dp, rim, AppShape.Segment)
            .semantics { selected = on }
            .clickable(interactionSource = source, indication = null, role = Role.Switch, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BlockTileContent(label, glyph, on, ink)
    }
}

@Composable
private fun BlockTileContent(label: Int, glyph: EditorGlyph, on: Boolean, ink: Color) {
    val lift by animateFloatAsState(
        targetValue = if (on) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = 380f),
        label = "lift",
    )
    GlyphView(
        glyph,
        ink,
        Modifier.graphicsLayer {
            scaleX = lift
            scaleY = lift
        },
    )
    AppText(stringResource(label), style = AppType.small, color = if (on) Theme.colors.textPrimary else Theme.colors.textSecondary, maxLines = 1)
}
