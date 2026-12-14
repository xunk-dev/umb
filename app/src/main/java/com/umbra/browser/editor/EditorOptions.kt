package com.umbra.browser.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.umbra.browser.R
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.GlassField
import com.umbra.browser.designsystem.theme.AppShape
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.press
import com.umbra.browser.sites.AgentKind
import com.umbra.browser.sites.BlockRules
import com.umbra.browser.sites.SiteColors
import com.umbra.browser.sites.SiteList

@Composable
fun ColorRow(selected: Int, onPick: (Int) -> Unit) {
    val colors = Theme.colors
    Row(Modifier.fillMaxWidth()) {
        SiteColors.All.forEach { color ->
            val chosen = color == selected
            val name = stringResource(colorName(color))
            Box(
                Modifier
                    .weight(1f)
                    .height(44.dp)
                    .semantics {
                        contentDescription = name
                        this.selected = chosen
                    }
                    .press({ onPick(color) }),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(32.dp).border(1.5.dp, if (chosen) colors.textPrimary else Color.Transparent, AppShape.Round),
                    contentAlignment = Alignment.Center,
                ) { Box(Modifier.size(22.dp).background(Color(color), AppShape.Round)) }
            }
        }
    }
}

private fun colorName(color: Int): Int = when (color) {
    SiteColors.Crimson -> R.string.color_crimson
    SiteColors.Wine -> R.string.color_wine
    SiteColors.Rust -> R.string.color_rust
    SiteColors.Slate -> R.string.color_slate
    SiteColors.Steel -> R.string.color_steel
    SiteColors.Moss -> R.string.color_moss
    SiteColors.Plum -> R.string.color_plum
    else -> R.string.color_ash
}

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
                val chosen = draft.agent == kind
                Row(
                    Modifier
                        .weight(1f)
                        .height(44.dp)
                        .background(if (chosen) colors.glassFillActive else Color.Transparent, AppShape.Tile)
                        .semantics { selected = chosen }
                        .press({ onChange(draft.copy(agent = kind)) }),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlyphView(glyph, if (chosen) colors.accentBright else colors.textMuted)
                    AppText(stringResource(label), style = AppType.label, maxLines = 1)
                }
            }
        }
        if (draft.agent == AgentKind.CUSTOM) {
            GlassField(
                value = draft.customAgent,
                onValueChange = { onChange(draft.copy(customAgent = it)) },
                hint = stringResource(R.string.editor_custom_agent),
                ltr = true,
            )
        }
    }
}

@Composable
fun BlockSection(block: BlockRules, onChange: (BlockRules) -> Unit) {
    var advanced by remember { mutableStateOf(block.hideCss.isNotEmpty()) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Caption(R.string.editor_blocking)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val tile = Modifier.weight(1f)
            BlockTile(R.string.block_images, EditorGlyph.IMAGES, block.images, tile) { onChange(block.copy(images = !block.images)) }
            BlockTile(R.string.block_video, EditorGlyph.VIDEO, block.video, tile) { onChange(block.copy(video = !block.video)) }
            BlockTile(R.string.block_feed, EditorGlyph.FEED, block.feed, tile) { onChange(block.copy(feed = !block.feed)) }
            BlockTile(R.string.block_ads, EditorGlyph.ADS, block.ads, tile) { onChange(block.copy(ads = !block.ads)) }
        }
        Box(Modifier.heightIn(min = 44.dp).press({ advanced = !advanced }), contentAlignment = Alignment.CenterStart) {
            Caption(R.string.editor_advanced)
        }
        if (advanced) {
            GlassField(
                value = block.hideCss,
                onValueChange = { onChange(block.copy(hideCss = SiteList.cleanSelectors(it))) },
                hint = stringResource(R.string.editor_hide_css),
                ltr = true,
            )
        }
    }
}

@Composable
private fun BlockTile(label: Int, glyph: EditorGlyph, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = Theme.colors
    Column(
        modifier
            .height(74.dp)
            .background(if (on) colors.accent.copy(alpha = 0.18f) else colors.card, AppShape.Segment)
            .border(1.dp, if (on) colors.accent.copy(alpha = 0.55f) else colors.cardBorder, AppShape.Segment)
            .semantics { selected = on }
            .press(onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        GlyphView(glyph, if (on) colors.accentBright else colors.textMuted)
        AppText(stringResource(label), style = AppType.small, maxLines = 1)
    }
}
