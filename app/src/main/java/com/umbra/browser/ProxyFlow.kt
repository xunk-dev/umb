package com.umbra.browser

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.HeroPanel
import com.umbra.browser.designsystem.components.MotionBox
import com.umbra.browser.designsystem.components.rememberLoop
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.icons.AppIconView
import com.umbra.browser.designsystem.theme.AppShape
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme

@Composable
fun ProxyFlow(on: Boolean, kind: String, modifier: Modifier = Modifier) {
    val hidden = stringResource(if (on) R.string.proxy_node_hidden else R.string.proxy_node_visible)
    val seen = stringResource(if (on) R.string.proxy_node_sees_proxy else R.string.proxy_node_sees_you)
    HeroPanel(modifier, glow = on) {
        Row(Modifier.fillMaxWidth()) {
            FlowNode(AppIcon.PHONE, stringResource(R.string.proxy_node_phone), hidden, on)
            FlowLine(on, Modifier.weight(1f).padding(top = 26.dp))
            FlowNode(AppIcon.GLOBE, stringResource(R.string.proxy_title), kind, on)
            FlowLine(on, Modifier.weight(1f).padding(top = 26.dp))
            FlowNode(AppIcon.DOOR, stringResource(R.string.proxy_node_site), seen, on)
        }
    }
}

@Composable
private fun FlowNode(icon: AppIcon, title: String, state: String, on: Boolean) {
    val colors = Theme.colors
    val fill = if (on) colors.accent.copy(alpha = 0.16f) else colors.glassFill
    val line = if (on) colors.accent else colors.cardBorder
    Column(Modifier.width(84.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            Modifier.size(54.dp).background(fill, AppShape.Bar).border(1.dp, line, AppShape.Bar),
            contentAlignment = Alignment.Center,
        ) {
            AppIconView(icon, if (on) colors.textPrimary else colors.textMuted, size = 24.dp)
        }
        AppText(title, style = AppType.small, maxLines = 1)
        AppText(state, style = AppType.caption, color = colors.textMuted, maxLines = 2)
    }
}

@Composable
private fun FlowLine(on: Boolean, modifier: Modifier) {
    val colors = Theme.colors
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val tint = if (on) colors.accentBright else colors.glassBorderActive
    MotionBox(modifier.height(4.dp)) { running ->
        val phase = rememberLoop(running && on, millis = 1200)
        Canvas(Modifier.fillMaxSize()) {
            val dash = 6.dp.toPx()
            val shift = phase.value * dash * 4f * (if (rtl) 1f else -1f)
            drawLine(
                color = tint,
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash), shift),
            )
        }
    }
}
