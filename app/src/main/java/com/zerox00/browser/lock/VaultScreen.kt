package com.zerox00.browser.lock

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.BackHeader
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme

class VaultFace(val title: String, val note: String, val alert: Boolean, val open: Boolean, val done: Boolean, val misses: Int, val frozen: Boolean = false)

@Composable
fun VaultScreen(face: VaultFace, pin: String, onChange: (String) -> Unit, onSubmit: () -> Unit, onBack: (() -> Unit)? = null) {
    val sink = remember { MutableInteractionSource() }
    BoxWithConstraints(Modifier.fillMaxSize().background(Theme.colors.background).clickable(sink, null) {}.systemBarsPadding()) {
        val tall = maxHeight >= 700.dp
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            VaultTop(face, pin.length, if (tall) 220 else 140, onBack)
            PinPad(pin, onChange, onSubmit, Modifier.alpha(if (face.frozen) 0.35f else 1f))
        }
    }
}

@Composable
private fun VaultTop(face: VaultFace, length: Int, side: Int, onBack: (() -> Unit)?) {
    val colors = Theme.colors
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (onBack != null) BackHeader("", stringResource(R.string.common_back), onBack)
        AppText(face.title, style = AppType.brand, align = TextAlign.Center)
        AppText(face.note, style = AppType.label, color = if (face.alert) colors.accentBright else colors.textMuted, align = TextAlign.Center)
        VaultDial(length, face.open, face.done, side)
        VaultDots(length, shaking(face.misses))
    }
}

@Composable
private fun shaking(misses: Int): Modifier {
    val shift = remember { Animatable(0f) }
    LaunchedEffect(misses) {
        if (misses > 0) {
            listOf(-14f, 14f, -10f, 10f, 0f).forEach { shift.animateTo(it) }
        }
    }
    return Modifier.graphicsLayer { translationX = shift.value.dp.toPx() }
}
