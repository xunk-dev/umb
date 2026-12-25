package com.zerox00.browser.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.zerox00.browser.DiscStyle
import com.zerox00.browser.R
import com.zerox00.browser.SiteDisc
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.fieldKeyboard
import com.zerox00.browser.designsystem.components.rememberLoop
import com.zerox00.browser.designsystem.components.rememberMotionAllowed
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.designsystem.theme.pinned
import com.zerox00.browser.press
import com.zerox00.browser.sites.IconStore
import com.zerox00.browser.sites.Site

@Composable
internal fun SiteMark(draft: SiteDraft, preview: Site, phase: FetchPhase) {
    val colors = Theme.colors
    val context = LocalContext.current.applicationContext
    val logo = remember(preview.id, preview.url, IconStore.version) {
        IconStore.load(context, preview) != null || IconStore.vector(context, preview) != null
    }
    when {
        logo && draft.url.isNotBlank() ->
            SiteDisc(preview, draft.name.ifBlank { "؟" }, 38.dp, style = DiscStyle.SMOKE, ring = Color(preview.color))
        phase == FetchPhase.NAME || phase == FetchPhase.ICON -> Ring()
        else -> Box(Modifier.size(38.dp).background(colors.background, AppShape.Round), contentAlignment = Alignment.Center) {
            GlyphView(if (draft.url.isBlank()) EditorGlyph.GLOBE else EditorGlyph.LINK, colors.textSecondary, size = 20.dp)
        }
    }
}

@Composable
internal fun PasteOrb(onPaste: (String) -> Unit) {
    val colors = Theme.colors
    val clipboard = LocalClipboardManager.current
    val paste = stringResource(R.string.editor_paste)
    val top = lerp(colors.accent, colors.accentBright, 0.45f)
    Box(
        Modifier
            .size(50.dp)
            .background(Brush.verticalGradient(listOf(top, colors.accent)), AppShape.Round)
            .border(1.dp, Brush.verticalGradient(listOf(colors.onAccent.copy(alpha = 0.4f), Color.Transparent)), AppShape.Round)
            .semantics { contentDescription = paste }
            .press({ clipboard.getText()?.text?.trim()?.takeIf { it.isNotEmpty() }?.let(onPaste) }),
        contentAlignment = Alignment.Center,
    ) { GlyphView(EditorGlyph.PASTE, colors.onAccent) }
}

@Composable
internal fun Input(
    value: String,
    onChange: (String) -> Unit,
    style: TextStyle,
    hint: String,
    hintStyle: TextStyle,
    modifier: Modifier,
    link: Boolean = false,
) {
    val colors = Theme.colors
    val focus = LocalFocusManager.current
    val keyboard = fieldKeyboard(if (link) KeyboardType.Uri else KeyboardType.Text, link)
    BasicTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier,
        singleLine = true,
        textStyle = style.copy(color = colors.textPrimary).pinned(),
        cursorBrush = SolidColor(colors.accentBright),
        keyboardOptions = if (link) keyboard.copy(imeAction = ImeAction.Next) else keyboard,
        keyboardActions = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Down) }),
        decorationBox = { inner ->
            Box(Modifier.fillMaxWidth().heightIn(min = 44.dp), contentAlignment = Alignment.Center) {
                if (value.isEmpty()) AppText(hint, Modifier.fillMaxWidth(), hintStyle, colors.textMuted, maxLines = 1)
                Box(Modifier.fillMaxWidth(), propagateMinConstraints = true) { inner() }
            }
        },
    )
}

@Composable
internal fun ClearButton(onClear: () -> Unit) {
    val clear = stringResource(R.string.editor_clear)
    Box(
        Modifier.size(44.dp).semantics { contentDescription = clear }.press(onClear),
        contentAlignment = Alignment.Center,
    ) { AppIconView(AppIcon.CROSS, Theme.colors.textMuted, size = 16.dp) }
}

@Composable
internal fun AutoBadge() {
    val colors = Theme.colors
    AppText(
        stringResource(R.string.editor_auto),
        Modifier.background(colors.accent.copy(alpha = 0.18f), AppShape.Pill).padding(horizontal = 10.dp, vertical = 3.dp),
        AppType.caption,
        colors.accentBright,
    )
}

@Composable
internal fun FieldError(message: Int) {
    AppText(
        stringResource(message),
        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
        AppType.small,
        Theme.colors.accentBright,
    )
}

@Composable
internal fun Ring() {
    val colors = Theme.colors
    val turn by rememberLoop(rememberMotionAllowed(), 1000, to = 360f)
    Canvas(Modifier.size(38.dp).padding(2.dp)) {
        val stroke = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(colors.outline, style = stroke)
        drawArc(colors.accentBright, turn - 90f, 90f, false, style = stroke)
    }
}

@Composable
internal fun Skeleton() {
    val colors = Theme.colors
    Box(
        Modifier
            .width(110.dp)
            .height(12.dp)
            .background(Brush.horizontalGradient(listOf(colors.glassFill, colors.accentGlow, colors.glassFill)), AppShape.Pill),
    )
}
