package com.zerox00.browser.designsystem.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.theme.AppSpace

@Composable
fun ToggleSwitch(
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val view = LocalView.current
    Box(
        modifier
            .width(EyeWidth + 8.dp)
            .height(AppSpace.Touch)
            .semantics { contentDescription = label }
            .toggleable(
                value = checked,
                enabled = enabled,
                interactionSource = source,
                indication = null,
                role = Role.Switch,
                onValueChange = {
                    view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                    onChange(it)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        EyeSwitch(checked, pressed)
    }
}
