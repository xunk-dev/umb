package com.zerox00.browser.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.fieldDirection
import com.zerox00.browser.designsystem.components.fieldKeyboard
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.designsystem.theme.pinned
import com.zerox00.browser.press

@Composable
internal fun HeroName(name: String, onChange: (String) -> Unit) {
    val colors = Theme.colors
    val label = stringResource(R.string.editor_display_name)
    val requester = remember { FocusRequester() }
    Row(
        Modifier.heightIn(min = 44.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp))
        NameText(name, label, onChange, Modifier.focusRequester(requester))
        Box(
            Modifier.size(44.dp).semantics { contentDescription = label }.press({ requester.requestFocus() }),
            contentAlignment = Alignment.Center,
        ) { AppIconView(AppIcon.EDIT, colors.textSecondary, size = 16.dp) }
    }
}

@Composable
private fun NameText(name: String, label: String, onChange: (String) -> Unit, modifier: Modifier) {
    val colors = Theme.colors
    val focus = LocalFocusManager.current
    val style = AppType.heading.copy(color = colors.textPrimary, textDirection = fieldDirection(false), textAlign = TextAlign.Center)
    BasicTextField(
        value = name,
        onValueChange = onChange,
        modifier = modifier.width(IntrinsicSize.Min).widthIn(min = 48.dp, max = 220.dp).semantics { contentDescription = label },
        singleLine = true,
        textStyle = style.pinned(),
        cursorBrush = SolidColor(colors.accentBright),
        keyboardOptions = fieldKeyboard(KeyboardType.Text, false).copy(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.Center) {
                if (name.isEmpty()) AppText(label, style = AppType.body, color = colors.textMuted, maxLines = 1)
                inner()
            }
        },
    )
}
