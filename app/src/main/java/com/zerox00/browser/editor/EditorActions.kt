package com.zerox00.browser.editor

import com.zerox00.browser.CapsuleConfirm
import com.zerox00.browser.CapsuleIcon
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.bounceScale
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.press
import com.zerox00.browser.sites.SitesState
import com.zerox00.browser.sites.label
import com.zerox00.browser.web.SiteCleanup
import kotlinx.coroutines.delay

@Composable
internal fun SaveButton(enabled: Boolean, onClick: () -> Unit) {
    val colors = Theme.colors
    val source = remember { MutableInteractionSource() }
    val scale by bounceScale(source, if (enabled) 0.92f else 1f)
    val shade by animateFloatAsState(if (enabled) 1f else 0.45f, tween(200), label = "saveAlpha")
    Box(
        Modifier
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .fillMaxWidth()
            .height(54.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = shade
            }
            .background(Brush.verticalGradient(listOf(colors.accent, lerp(colors.accent, Color.Black, 0.3f))), AppShape.Pill)
            .semantics { role = Role.Button }
            .clickable(interactionSource = source, indication = null) { if (enabled) onClick() },
        contentAlignment = Alignment.Center,
    ) {
        AppText(stringResource(R.string.editor_save), style = AppType.heading, color = colors.onAccent)
    }
}

private const val CONFIRM_WINDOW_MS = 8000L

@Composable
internal fun DeleteZone(sites: SitesState, id: String, onClose: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    val context = LocalContext.current.applicationContext
    DeletePill(false) { confirm = true }
    if (confirm) {
        CapsuleConfirm(
            CapsuleIcon.TRASH, stringResource(R.string.editor_delete) + ": " + sites.find(id)?.name.orEmpty(), stringResource(R.string.editor_delete_warning),
            stringResource(R.string.editor_delete),
            onYes = {
                confirm = false
                val gone = sites.find(id)
                sites.delete(id)
                com.zerox00.browser.web.SiteSeen.forget(id)
                gone?.let { SiteCleanup.run(context, it, sites.list) }
                onClose()
            },
            onNo = { confirm = false },
        )
    }
}

@Composable
private fun DeletePill(confirm: Boolean, onClick: () -> Unit) {
    val colors = Theme.colors
    val source = remember { MutableInteractionSource() }
    val fade = tween<Color>(240)
    val fill by animateColorAsState(if (confirm) colors.accent else colors.accent.copy(alpha = 0.08f), fade, label = "fill")
    val rim by animateColorAsState(if (confirm) colors.accentBright else colors.accent.copy(alpha = 0.40f), fade, label = "rim")
    val ink by animateColorAsState(if (confirm) colors.onAccent else colors.accentBright, fade, label = "ink")
    val scale by bounceScale(source, 0.92f)
    Row(
        Modifier
            .padding(top = 10.dp)
            .fillMaxWidth()
            .height(52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .background(fill, AppShape.Pill)
            .border(1.dp, rim, AppShape.Pill)
            .semantics { role = Role.Button }
            .clickable(interactionSource = source, indication = null, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIconView(AppIcon.TRASH, ink, size = 20.dp)
        DeleteLabel(confirm, ink)
    }
}

@Composable
private fun DeleteLabel(confirm: Boolean, ink: Color) {
    AnimatedContent(
        targetState = confirm,
        transitionSpec = { (fadeIn(tween(180, 60)) + slideInVertically(tween(220)) { it / 2 }) togetherWith fadeOut(tween(100)) },
        label = "deleteText",
    ) { asking ->
        AppText(
            stringResource(if (asking) R.string.editor_delete_confirm else R.string.editor_delete),
            style = AppType.label.copy(fontWeight = FontWeight.SemiBold),
            color = ink,
            maxLines = 1,
        )
    }
}
