package com.zerox00.browser

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

class OverlayHost {
    var layer by mutableStateOf<(@Composable () -> Unit)?>(null)
}

val LocalOverlay = staticCompositionLocalOf<OverlayHost?> { null }

@Composable
fun OverlaySlot(content: @Composable () -> Unit) {
    val host = LocalOverlay.current
    if (host == null) {
        content()
        return
    }
    val latest by rememberUpdatedState(content)
    DisposableEffect(host) {
        host.layer = { latest() }
        onDispose { host.layer = null }
    }
}

@Composable
fun OverlayLayer(host: OverlayHost) {
    host.layer?.invoke()
}
