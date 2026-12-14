package com.umbra.browser

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.umbra.browser.designsystem.components.SegmentedControl
import com.umbra.browser.designsystem.components.glassSheet
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.cameraui.CameraHero
import com.umbra.browser.cameraui.CameraPanel
import com.umbra.browser.cameraui.CameraSheets
import com.umbra.browser.cameraui.rememberCameraUi
import com.umbra.browser.sound.SoundHero
import com.umbra.browser.sound.SoundList
import com.umbra.browser.sound.SoundSheets
import com.umbra.browser.sound.rememberSoundsUi

private val HERO_TOP = 94.dp
private val CAMERA_TOP = 86.dp
private val PANEL_TOP = 332.dp

@Composable
fun MediaScreen() {
    var camera by rememberSaveable { mutableStateOf(false) }
    val sounds = rememberSoundsUi()
    val cameras = rememberCameraUi()
    Box(Modifier.fillMaxSize()) {
        if (camera) CameraHero(cameras, Modifier.padding(top = CAMERA_TOP)) else SoundHero(sounds, Modifier.padding(top = HERO_TOP))
        MediaPanel(camera, { camera = it }, Modifier.padding(top = PANEL_TOP)) {
            if (camera) CameraPanel(cameras) else SoundList(sounds)
        }
        TitleBar(
            stringResource(R.string.nav_media),
            stringResource(R.string.media_add),
            { if (camera) cameras.add() else sounds.add() },
            Modifier.padding(start = 22.dp, end = 22.dp, top = 16.dp),
        )
        SoundSheets(sounds)
        CameraSheets(cameras)
    }
}

@Composable
private fun MediaPanel(camera: Boolean, onSelect: (Boolean) -> Unit, modifier: Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxSize().glassSheet()) {
        SegmentedControl(
            options = listOf(stringResource(R.string.nav_sounds), stringResource(R.string.nav_camera)),
            selected = if (camera) 1 else 0,
            onSelect = { onSelect(it == 1) },
            modifier = Modifier.padding(start = 19.dp, end = 19.dp, top = 18.dp),
            icons = listOf(AppIcon.SOUNDS, AppIcon.CAMERA),
        )
        Box(Modifier.weight(1f)) { content() }
    }
}
