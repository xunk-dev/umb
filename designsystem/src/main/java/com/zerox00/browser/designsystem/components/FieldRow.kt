package com.zerox00.browser.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppSpace
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.designsystem.theme.pinned

@Composable
fun FieldRow(
    icon: AppIcon,
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    hint: String = "",
    divider: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    password: Boolean = false,
    ltr: Boolean = true,
) {
    val colors = Theme.colors
    val line = colors.cardBorder
    val direction = fieldDirection(ltr)
    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = AppSpace.Touch)
            .drawBehind {
                if (divider) drawLine(line, Offset(0f, size.height - 0.5.dp.toPx()), Offset(size.width, size.height - 0.5.dp.toPx()), 1.dp.toPx())
            },
        horizontalArrangement = Arrangement.spacedBy(AppSpace.Gap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIconView(icon, colors.accentBright, size = AppSpace.Icon)
        AppText(label, Modifier.weight(1f), AppType.label, colors.textMuted, maxLines = 2)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.width(150.dp),
            textStyle = AppType.body.copy(color = colors.textPrimary, textDirection = direction).pinned(),
            singleLine = true,
            cursorBrush = SolidColor(colors.accentBright),
            keyboardOptions = fieldKeyboard(if (password) KeyboardType.Password else keyboardType, ltr || password || keyboardType != KeyboardType.Text),
            visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
            decorationBox = { inner ->
                Box(Modifier.heightIn(min = AppSpace.Touch), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) AppText(hint, style = AppType.body.copy(textDirection = direction), color = colors.textMuted, maxLines = 1)
                    inner()
                }
            },
        )
    }
}
