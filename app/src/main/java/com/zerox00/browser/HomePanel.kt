package com.zerox00.browser

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.bounceScale
import com.zerox00.browser.designsystem.components.sheetRim
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Palette
import com.zerox00.browser.sites.Site

private val PanelBrush = Brush.verticalGradient(
    0f to Palette.GlassFillActive,
    0.4f to Palette.SheetMid,
    1f to Color.Transparent,
)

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
    Column(
        modifier
            .fillMaxSize()
            .clip(AppShape.Sheet)
            .background(PanelBrush)
            .sheetRim(Palette.GlassOutline)
            .padding(start = 18.dp, end = 18.dp, top = 22.dp),
    ) {
        PanelTitle(editing) { editing = false }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 22.dp + LocalDockInset.current)) {
            if (sites.isEmpty()) EmptySites(onRestore)
            SiteGrid(sites, editing, { editing = it }, onOpen, onEdit, onReorder)
        }
    }
}

@Composable
private fun PanelTitle(editing: Boolean, onDone: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 36.dp).padding(start = 6.dp, end = 6.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedContent(
            targetState = editing,
            modifier = Modifier.weight(1f),
            transitionSpec = { (fadeIn(tween(240, 80)) + slideInVertically(tween(260)) { it / 3 }) togetherWith fadeOut(tween(120)) },
            label = "panelTitle",
        ) { arranging ->
            if (arranging) {
                AppText(stringResource(R.string.home_arrange), style = AppType.small, color = Palette.Fog)
            } else {
                AppText(stringResource(R.string.home_yours), style = AppType.section, color = Palette.Snow)
            }
        }
        AnimatedVisibility(
            visible = editing,
            enter = fadeIn(tween(180)) + scaleIn(spring(dampingRatio = 0.6f, stiffness = 420f), initialScale = 0.7f),
            exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.8f),
        ) { DonePill(onDone) }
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
