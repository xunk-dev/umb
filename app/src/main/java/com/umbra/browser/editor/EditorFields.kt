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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.umbra.browser.R
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.theme.AppShape
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.designsystem.theme.pinned
import com.umbra.browser.press

@Composable
fun LinkCard(draft: SiteDraft, phase: FetchPhase, onChange: (SiteDraft) -> Unit) {
    val colors = Theme.colors
    val clipboard = LocalClipboardManager.current
    val paste = stringResource(R.string.editor_paste)
    Column(
        Modifier
            .fillMaxWidth()
            .background(colors.card, AppShape.Card)
            .border(1.dp, colors.cardBorder, AppShape.Card),
    ) {
        FieldRow(R.string.editor_url) {
            Input(draft.url, { onChange(draft.copy(url = it)) }, "example.com/chat", Modifier.weight(1f), link = true)
            Box(
                Modifier
                    .size(44.dp)
                    .semantics { contentDescription = paste }
                    .press({
                        clipboard.getText()?.text?.trim()?.takeIf { it.isNotEmpty() }?.let { onChange(draft.copy(url = it)) }
                    }),
                contentAlignment = Alignment.Center,
            ) { GlyphView(EditorGlyph.PASTE, colors.accentBright) }
        }
        Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(1.dp).background(colors.cardBorder))
        FieldRow(R.string.editor_name) {
            if (phase == FetchPhase.NAME && draft.wantsName()) {
                Box(Modifier.weight(1f)) { Skeleton() }
            } else {
                Input(draft.name, { onChange(draft.typedName(it)) }, stringResource(R.string.editor_name), Modifier.weight(1f))
                if (draft.filled) {
                    AppText(stringResource(R.string.editor_auto), style = AppType.caption, color = colors.accentBright)
                }
            }
        }
    }
}

@Composable
private fun FieldRow(label: Int, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 54.dp).padding(start = 16.dp, end = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppText(stringResource(label), Modifier.width(72.dp), AppType.small, Theme.colors.textMuted, maxLines = 2)
        content()
    }
}

@Composable
private fun Input(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier, link: Boolean = false) {
    val colors = Theme.colors
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val align = if (rtl) TextAlign.Right else TextAlign.Left
    val direction = if (link) TextDirection.Ltr else TextDirection.Content
    BasicTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier,
        singleLine = true,
        textStyle = AppType.body.copy(color = colors.textPrimary, textDirection = direction, textAlign = align).pinned(),
        cursorBrush = SolidColor(colors.accentBright),
        keyboardOptions = KeyboardOptions(keyboardType = if (link) KeyboardType.Uri else KeyboardType.Text),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) AppText(hint, Modifier.fillMaxWidth(), color = colors.textMuted, align = align)
                inner()
            }
        },
    )
}

@Composable
private fun Skeleton() {
    val colors = Theme.colors
    Box(
        Modifier
            .width(110.dp)
            .height(12.dp)
            .background(Brush.horizontalGradient(listOf(colors.glassFill, colors.accentGlow, colors.glassFill)), AppShape.Pill),
    )
}
