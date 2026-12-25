package com.zerox00.browser.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.fieldDirection
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.sites.Site
import com.zerox00.browser.sites.SiteList

private val DockShape = RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp)

@Composable
fun LinkCard(draft: SiteDraft, preview: Site, phase: FetchPhase, error: DraftError?, onChange: (SiteDraft) -> Unit) {
    val badUrl = error == DraftError.URL && SiteList.normalizeUrl(draft.url) == null
    val badName = error == DraftError.NAME && draft.name.isBlank()
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        LinkLens(draft, preview, phase, badUrl, onChange)
        if (badUrl) FieldError(R.string.editor_error_url)
        NameDock(draft, phase, badName, badUrl, onChange)
        if (badName) FieldError(R.string.editor_error_name)
    }
}

@Composable
private fun LinkLens(draft: SiteDraft, preview: Site, phase: FetchPhase, bad: Boolean, onChange: (SiteDraft) -> Unit) {
    val colors = Theme.colors
    var focused by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 70.dp)
            .background(Brush.verticalGradient(listOf(colors.surfaceRaised, colors.surface)), AppShape.Pill)
            .border(if (bad) 1.5.dp else 1.dp, rim(focused, bad), AppShape.Pill)
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SiteMark(draft, preview, phase)
        UrlInput(draft.url, { onChange(draft.copy(url = it)) }, focused, { focused = it }, Modifier.weight(1f))
        if (focused && draft.url.isNotEmpty()) ClearButton { onChange(draft.copy(url = "")) }
        PasteOrb { onChange(draft.copy(url = pastedLink(it))) }
    }
}

@Composable
private fun rim(focused: Boolean, bad: Boolean): Brush {
    val colors = Theme.colors
    return when {
        bad -> SolidColor(colors.accentBright)
        focused -> Brush.verticalGradient(listOf(colors.accentLine, colors.accentBright.copy(alpha = 0.55f)))
        else -> Brush.verticalGradient(
            0f to colors.textPrimary.copy(alpha = 0.22f),
            0.5f to Color.Transparent,
            1f to colors.textPrimary.copy(alpha = 0.05f),
        )
    }
}

@Composable
private fun UrlInput(value: String, onChange: (String) -> Unit, focused: Boolean, onFocus: (Boolean) -> Unit, modifier: Modifier) {
    val label = stringResource(R.string.editor_url)
    val latin = AppType.body.copy(textDirection = fieldDirection(true), textAlign = TextAlign.Left)
    val native = AppType.body.copy(textDirection = fieldDirection(false), textAlign = TextAlign.Start)
    Input(
        value = value,
        onChange = onChange,
        style = latin,
        hint = if (focused) "example.com/chat" else label,
        hintStyle = if (focused) latin else native,
        modifier = modifier.semantics { contentDescription = label }.onFocusChanged { onFocus(it.isFocused) },
        link = true,
    )
}

@Composable
private fun NameDock(draft: SiteDraft, phase: FetchPhase, bad: Boolean, detached: Boolean, onChange: (SiteDraft) -> Unit) {
    val colors = Theme.colors
    var focused by remember { mutableStateOf(false) }
    val shape = if (detached) AppShape.Pill else DockShape
    val line = when {
        bad -> colors.accentBright
        focused -> colors.accentLine
        else -> colors.cardBorder
    }
    Row(
        Modifier
            .fillMaxWidth(0.76f)
            .heightIn(min = 48.dp)
            .background(colors.surface, shape)
            .border(1.dp, line, shape)
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (phase == FetchPhase.NAME && draft.wantsName()) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Skeleton() }
        } else {
            NameInput(draft.name, { onChange(draft.typedName(it)) }, { focused = it }, Modifier.weight(1f))
            if (draft.filled) AutoBadge()
        }
    }
}

@Composable
private fun NameInput(value: String, onChange: (String) -> Unit, onFocus: (Boolean) -> Unit, modifier: Modifier) {
    val label = stringResource(R.string.editor_name)
    val style = AppType.heading.copy(textDirection = fieldDirection(false), textAlign = TextAlign.Center)
    Input(
        value = value,
        onChange = onChange,
        style = style,
        hint = stringResource(R.string.editor_name_hint),
        hintStyle = AppType.label.copy(textDirection = fieldDirection(false), textAlign = TextAlign.Center),
        modifier = modifier.semantics { contentDescription = label }.onFocusChanged { onFocus(it.isFocused) },
    )
}
