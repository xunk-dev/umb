package com.zerox00.browser

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.bounceScale
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Palette
import com.zerox00.browser.sites.Site

private val CARD_TUCK = 6.dp

@Composable
fun SitesPanel(
    sites: List<Site>,
    onOpen: (Site) -> Unit,
    onEdit: (String) -> Unit,
    onReorder: (List<String>) -> Unit,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var editing by remember { mutableStateOf(false) }
    BackHandler(enabled = editing) { editing = false }
    Box(modifier.fillMaxSize().padding(start = 8.dp, end = 8.dp, bottom = LocalDockInset.current - CARD_TUCK)) {
        Column(Modifier.fillMaxWidth().siteCard().padding(horizontal = 10.dp)) {
            AnimatedVisibility(visible = editing) { PanelTitle { editing = false } }
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(top = 16.dp, bottom = 12.dp)) {
                if (sites.isEmpty()) EmptySites(onRestore)
                SiteGrid(sites, editing, { editing = it }, onOpen, onEdit, onReorder)
            }
        }
    }
}

@Composable
private fun PanelTitle(onDone: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 36.dp).padding(start = 8.dp, end = 8.dp, top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppText(stringResource(R.string.home_arrange), Modifier.weight(1f), style = AppType.small, color = Palette.Fog)
        DonePill(onDone)
    }
}

@Composable
private fun DonePill(onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val scale by bounceScale(source)
    Row(
        Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = 36.dp)
            .background(Palette.Crimson.copy(alpha = 0.24f), AppShape.Pill)
            .border(1.dp, Palette.EmberLine.copy(alpha = 0.5f), AppShape.Pill)
            .semantics { role = Role.Button }
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIconView(AppIcon.CHECK, Palette.Ember, size = 16.dp)
        AppText(stringResource(R.string.home_done), style = AppType.label, color = Palette.Snow, maxLines = 1)
    }
}
