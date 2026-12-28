package com.zerox00.browser.proxycheck

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zerox00.browser.R
import com.zerox00.browser.arabicUi
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.localDigits
import com.zerox00.browser.press

@Composable
internal fun ProxyCheckInput(model: ProxyCheckModel, onOpen: () -> Unit) {
    val colors = Theme.colors
    Column(Modifier.fillMaxWidth().clip(AppShape.Hero).background(colors.card).border(1.dp, colors.cardBorder, AppShape.Hero)) {
        ListTitle(model)
        ListField(model)
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.cardBorder))
        Row(Modifier.fillMaxWidth()) {
            Tool(AppIcon.IMPORT, stringResource(R.string.proxycheck_paste), Modifier.weight(1f)) { model.paste() }
            Tool(AppIcon.FILE, stringResource(R.string.proxycheck_file), Modifier.weight(1f), onOpen)
            Tool(AppIcon.TRASH, stringResource(R.string.proxycheck_clear), Modifier.weight(1f)) { model.clear() }
        }
    }
}

@Composable
private fun ListTitle(model: ProxyCheckModel) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 18.dp), Arrangement.SpaceBetween) {
        AppText(stringResource(R.string.proxycheck_list), style = AppType.label)
        if (model.entries.isNotEmpty() || model.skipped > 0) {
            val loaded = stringResource(R.string.proxycheck_count, model.entries.size)
            AppText(localDigits(loaded, arabicUi()), style = AppType.small, color = Theme.colors.accentBright)
        }
    }
}

@Composable
private fun ListField(model: ProxyCheckModel) {
    val colors = Theme.colors
    val style = AppType.small.copy(color = colors.textPrimary, textDirection = TextDirection.Ltr, lineHeight = 28.sp)
    BasicTextField(
        value = model.text,
        onValueChange = { model.text = it.take(20000) },
        modifier = Modifier.fillMaxWidth().height(220.dp).padding(horizontal = 20.dp, vertical = 10.dp),
        textStyle = style,
        cursorBrush = SolidColor(colors.accentBright),
        decorationBox = { field ->
            Box(Modifier.fillMaxSize()) {
                if (model.text.isEmpty()) {
                    AppText(stringResource(R.string.proxycheck_example), Modifier.fillMaxWidth(), style.copy(color = colors.textMuted), colors.textMuted, maxLines = 4)
                }
                field()
            }
        },
    )
}

@Composable
private fun Tool(icon: AppIcon, text: String, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(54.dp).press(onClick),
        Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        Alignment.CenterVertically,
    ) {
        AppIconView(icon, Theme.colors.accentBright, size = 18.dp)
        AppText(text, style = AppType.label, maxLines = 1)
    }
}

@Composable
internal fun OptionStrip(model: ProxyCheckModel, onClick: () -> Unit) {
    val colors = Theme.colors
    val label = stringResource(R.string.proxycheck_options)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(AppShape.Card)
            .background(colors.card)
            .border(1.dp, colors.cardBorder, AppShape.Card)
            .semantics { contentDescription = label }
            .press(onClick)
            .padding(vertical = 14.dp),
    ) {
        Value(R.string.proxycheck_opt_timeout, ProxyCheckModel.TIMEOUTS[model.timeoutIdx], Modifier.weight(1f))
        Value(R.string.proxycheck_opt_workers, ProxyCheckModel.WORKERS[model.workersIdx], Modifier.weight(1f))
        Value(R.string.proxycheck_opt_rounds, ProxyCheckModel.ROUNDS[model.roundsIdx], Modifier.weight(1f))
    }
}

@Composable
private fun Value(label: Int, value: Int, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        AppText(stringResource(label), style = AppType.caption, color = Theme.colors.textMuted, maxLines = 1)
        AppText(localDigits(value.toString(), arabicUi()), style = AppType.title, maxLines = 1)
    }
}
