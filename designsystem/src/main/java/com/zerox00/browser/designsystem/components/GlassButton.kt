package com.zerox00.browser.designsystem.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppType

@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    description: String? = null,
    icon: AppIcon? = null,
    iconOnly: Boolean = false,
) {
    val tone = if (primary) ObsidianTone.Lit else ObsidianTone.Dim
    val label = if (iconOnly && icon != null) description ?: text else description
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .obsidian(tone, pressScale(source))
            .clickable(
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { label?.let { contentDescription = it } }
            .padding(horizontal = if (iconOnly && icon != null) 12.dp else 20.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { AppIconView(it, tone.ink, size = 18.dp) }
        if (!(iconOnly && icon != null)) AppText(text = text, style = AppType.label.copy(fontWeight = FontWeight.SemiBold), color = tone.ink)
    }
}
