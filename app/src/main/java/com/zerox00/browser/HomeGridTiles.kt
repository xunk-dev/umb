package com.zerox00.browser

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.rememberMotionAllowed
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.Palette
import com.zerox00.browser.sites.Site
import com.zerox00.browser.sites.label

@Composable
internal fun SiteTile(
    site: Site,
    index: Int,
    editing: Boolean,
    lifted: Boolean,
    cellW: Dp, cellH: Dp,
    modifier: Modifier,
) {
    val name = site.label(LocalContext.current)
    val motion = rememberMotionAllowed()
    val sway by animateFloatAsState(if (editing && !lifted && motion) 1f else 0f, tween(220), label = "sway")
    val tilt = jiggle(sway > 0f, index) * sway
    val scale by animateFloatAsState(
        targetValue = if (lifted) 1.14f else if (editing) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 380f),
        label = "scale",
    )
    val glow by animateFloatAsState(if (lifted) 1f else 0f, tween(200), label = "glow")
    val badge by animateFloatAsState(
        targetValue = if (editing) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "badge",
    )
    Box(modifier.size(cellW, cellH)) {
        Column(
            Modifier
                .width(cellW)
                .graphicsLayer {
                    rotationZ = tilt
                    scaleX = scale
                    scaleY = scale
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(LABEL_GAP),
        ) {
            TileFace(site, name, glow, badge)
            AppText(name, Modifier.padding(horizontal = 2.dp), style = HomeType.cell, color = Palette.Pearl, maxLines = 1)
        }
    }
}

@Composable
private fun TileFace(site: Site, name: String, glow: Float, badge: Float) {
    Box(
        Modifier.size(SLOT).drawBehind { if (glow > 0f) halo(glow) },
        contentAlignment = Alignment.Center,
    ) {
        OpenableDisc(site, name)
        if (badge > 0.01f) {
            EditBadge(
                Modifier.align(Alignment.TopEnd).graphicsLayer {
                    scaleX = badge
                    scaleY = badge
                    alpha = badge.coerceIn(0f, 1f)
                },
            )
        }
    }
}

@Composable
private fun jiggle(on: Boolean, index: Int): Float {
    if (!on) return 0f
    val angle by rememberInfiniteTransition(label = "jiggle").animateFloat(
        initialValue = -1.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(116 + (index * 13) % 44, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset((index * 29) % 110),
        ),
        label = "jiggleAngle",
    )
    return angle
}

private fun DrawScope.halo(strength: Float) {
    val reach = size.minDimension / 2f + 6.dp.toPx()
    val brush = Brush.radialGradient(listOf(Palette.EmberDot.copy(alpha = 0.5f * strength), Color.Transparent), center, reach)
    drawCircle(brush, reach)
}

@Composable
private fun EditBadge(modifier: Modifier) {
    Box(
        modifier
            .size(BADGE)
            .background(Brush.verticalGradient(listOf(Palette.Ember, Palette.Crimson)), AppShape.Round)
            .border(BorderStroke(1.5.dp, Palette.Ink), AppShape.Round),
        contentAlignment = Alignment.Center,
    ) { AppIconView(AppIcon.EDIT, Palette.White, size = 12.dp) }
}

@Composable
private fun OpenableDisc(site: Site, name: String) {
    val open = accountOf(site).open
    Box {
        SiteDisc(site, name, DISC, ring = if (open) Palette.EmberDot else Palette.DiscRing)
        if (open) OpenDot(Modifier.align(Alignment.TopStart).offset(2.dp, 2.dp))
    }
}

@Composable
internal fun AddTile(editing: Boolean, cellW: Dp, cellH: Dp, modifier: Modifier) {
    val shown by animateFloatAsState(if (editing) 0f else 1f, tween(220), label = "addShown")
    if (shown <= 0.01f && editing) return
    Box(
        modifier.size(cellW, cellH).graphicsLayer {
            alpha = shown
            scaleX = 0.9f + 0.1f * shown
            scaleY = 0.9f + 0.1f * shown
        },
    ) {
        Column(
            Modifier.width(cellW),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(LABEL_GAP),
        ) {
            Box(Modifier.size(SLOT), contentAlignment = Alignment.Center) { AddDisc() }
            AppText(stringResource(R.string.home_add_cell), Modifier.padding(horizontal = 2.dp), style = HomeType.cell, color = Palette.Pearl, maxLines = 1)
        }
    }
}

@Composable
private fun AddDisc() {
    Box(Modifier.size(DISC).drawBehind { dashedRing() }, contentAlignment = Alignment.Center) {
        AppText("+", style = HomeType.plus, color = Palette.Snow)
    }
}

private fun DrawScope.dashedRing() {
    val width = 1.dp.toPx()
    val dash = PathEffect.dashPathEffect(floatArrayOf(width * 4f, width * 3f))
    drawCircle(Palette.DiscRing, size.minDimension / 2f - width / 2f, style = Stroke(width, pathEffect = dash))
}
