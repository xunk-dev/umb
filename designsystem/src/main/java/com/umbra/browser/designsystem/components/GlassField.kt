package com.umbra.browser.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.umbra.browser.designsystem.theme.AppShape
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.designsystem.theme.pinned

@Composable
fun GlassField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    ltr: Boolean = false,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    password: Boolean = false,
    pill: Boolean = false,
) {
    val colors = Theme.colors
    val direction = if (ltr) TextDirection.Ltr else TextDirection.Content
    val shape = if (pill) AppShape.Pill else AppShape.Field
    val inset = if (pill) PaddingValues(horizontal = 18.dp, vertical = 13.dp) else PaddingValues(horizontal = 12.dp, vertical = 11.dp)
    val line = if (pill) colors.glassBorderActive else colors.glassBorder
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.glassFill, shape)
            .border(1.dp, line, shape)
            .padding(inset),
        textStyle = AppType.body.copy(color = colors.textPrimary, textDirection = direction).pinned(),
        singleLine = singleLine,
        cursorBrush = SolidColor(colors.accentBright),
        keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else keyboardType),
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) AppText(hint, color = colors.textMuted)
                inner()
            }
        },
    )
}
