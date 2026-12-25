package com.zerox00.browser.web

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme

internal class BarActions(
    val home: () -> Unit,
    val tabs: () -> Unit,
    val quick: () -> Unit,
    val media: () -> Unit,
    val more: () -> Unit,
    val inject: () -> Unit,
)

@Composable
internal fun BrowserBar(state: MicState, calling: Boolean, count: String, actions: BarActions) {
    val colors = Theme.colors
    Row(
        Modifier.fillMaxWidth().background(colors.background).padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Slot(stringResource(R.string.switcher_home), actions.home) { AppIconView(AppIcon.HOME, colors.textPrimary, size = 24.dp) }
        TabsSlot(count, actions.tabs, actions.quick)
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { InjectButton(state, actions.inject) }
        Slot(stringResource(R.string.media_panel), actions.media) {
            AppIconView(AppIcon.SOUNDS, if (calling) colors.accentBright else colors.textPrimary, size = 24.dp)
        }
        Slot(stringResource(R.string.bar_more), actions.more) { Dots() }
    }
}

@Composable
private fun RowScope.Slot(label: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.weight(1f).height(52.dp).semantics { contentDescription = label }.clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun Dots() {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(3) { Box(Modifier.size(4.dp).background(Theme.colors.textPrimary, AppShape.Round)) }
    }
}

@Composable
private fun RowScope.TabsSlot(count: String, onTap: () -> Unit, onHold: () -> Unit) {
    val tap by rememberUpdatedState(onTap)
    val hold by rememberUpdatedState(onHold)
    val label = stringResource(R.string.bar_tabs)
    Box(
        Modifier.weight(1f).height(52.dp)
            .semantics { contentDescription = label; onClick { tap(); true } }
            .pointerInput(Unit) { detectTapGestures(onTap = { tap() }, onLongPress = { hold() }) },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.defaultMinSize(minWidth = 24.dp, minHeight = 24.dp).border(2.dp, Theme.colors.textPrimary, AppShape.Tile),
            contentAlignment = Alignment.Center,
        ) { AppText(count, style = AppType.caption) }
    }
}

@Composable
internal fun InjectButton(state: MicState, onClick: () -> Unit) {
    val colors = Theme.colors
    val icon = when (state) {
        MicState.PLAYING -> AppIcon.STOP
        MicState.ENDED -> AppIcon.CHECK
        MicState.FAILED -> AppIcon.WARN
        else -> AppIcon.SEND
    }
    val label = stringResource(if (state == MicState.PLAYING) R.string.sound_stop else R.string.bar_inject)
    Box(
        Modifier.size(width = 56.dp, height = 40.dp).clip(AppShape.Tile).background(colors.accent, AppShape.Tile)
            .semantics { contentDescription = label }.clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AppIconView(icon, colors.onAccent, size = 22.dp)
    }
}
