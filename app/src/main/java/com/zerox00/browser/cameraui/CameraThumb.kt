package com.zerox00.browser.cameraui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.camera.CameraKind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zerox00.browser.camera.CameraEntry
import com.zerox00.browser.camera.CameraState
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.Theme

@Composable
fun CameraThumb(state: CameraState, item: CameraEntry, selected: Boolean, modifier: Modifier = Modifier, size: Dp = 54.dp) {
    val colors = Theme.colors
    val frame = key(item.id) { produceState<Bitmap?>(null) { value = state.frame(item) }.value }
    val ring = if (selected) Modifier.border(1.5.dp, colors.accentLine, AppShape.Tile) else Modifier.border(1.dp, colors.glassBorder, AppShape.Tile)
    Box(modifier.size(size).clip(AppShape.Tile).background(colors.glassFill).then(ring)) {
        frame?.let {
            Image(it.asImageBitmap(), null, Modifier.size(size), contentScale = ContentScale.Crop)
        }
        if (item.kind == CameraKind.VIDEO) {
            Box(Modifier.align(Alignment.BottomStart).padding(4.dp).size(20.dp).background(Color(0xB3000000), AppShape.Round), Alignment.Center) {
                AppIconView(AppIcon.PLAY, Color.White, size = 10.dp)
            }
        }
    }
}
