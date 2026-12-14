package com.umbra.browser.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.icons.AppIconView
import com.umbra.browser.designsystem.theme.AppShape
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme

enum class PillStyle { Primary, Light, Ember }

private val PillText = AppType.rowTitle.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)

@Composable
private fun Modifier.pillSurface(style: PillStyle, scale: State<Float>): Modifier = when (style) {
    PillStyle.Primary -> obsidian(ObsidianTone.Lit, scale)
    PillStyle.Ember -> obsidian(ObsidianTone.Ember, scale)
    PillStyle.Light -> {
        val colors = Theme.colors
        pressed(scale)
            .clip(AppShape.Pill)
            .background(colors.textPrimary, AppShape.Pill)
            .border(1.dp, colors.textPrimary, AppShape.Pill)
    }
}

@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: PillStyle = PillStyle.Primary,
    icon: AppIcon? = null,
) {
    val ink = when (style) {
        PillStyle.Primary -> ObsidianTone.Lit.ink
        PillStyle.Ember -> ObsidianTone.Ember.ink
        PillStyle.Light -> Theme.colors.background
    }
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .pillSurface(style, pressScale(source))
            .clickable(
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppText(text, style = PillText, color = ink, maxLines = 1)
        icon?.let { AppIconView(it, ink, size = 18.dp) }
    }
}
