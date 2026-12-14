package com.umbra.browser.cameraui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.umbra.browser.camera.CameraEntry
import com.umbra.browser.camera.CameraState
import com.umbra.browser.designsystem.theme.AppShape
import com.umbra.browser.designsystem.theme.Theme

@Composable
fun CameraThumb(state: CameraState, item: CameraEntry, selected: Boolean, modifier: Modifier = Modifier, size: Dp = 54.dp) {
    val colors = Theme.colors
    val frame by produceState<Bitmap?>(null, item.id) { value = state.frame(item) }
    val ring = if (selected) Modifier.border(1.5.dp, colors.accentLine, AppShape.Tile) else Modifier.border(1.dp, colors.glassBorder, AppShape.Tile)
    Box(modifier.size(size).clip(AppShape.Tile).background(colors.glassFill).then(ring)) {
        frame?.let {
            Image(it.asImageBitmap(), null, Modifier.size(size), contentScale = ContentScale.Crop)
        }
    }
}
