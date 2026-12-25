package com.zerox00.browser

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.SegmentedControl
import com.zerox00.browser.designsystem.components.glassSheet
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.cameraui.CameraHero
import com.zerox00.browser.cameraui.CameraPanel
import com.zerox00.browser.cameraui.CameraSheets
import com.zerox00.browser.cameraui.CameraUi
import com.zerox00.browser.cameraui.rememberCameraUi
import com.zerox00.browser.sound.SoundHero
import com.zerox00.browser.sound.SoundList
import com.zerox00.browser.sound.SoundSheets
import com.zerox00.browser.sound.SoundsUi
import com.zerox00.browser.sound.rememberSoundsUi

private val HERO_TOP = 94.dp
private val CAMERA_TOP = 86.dp
private val PANEL_TOP = 332.dp

@Composable
fun MediaScreen() {
    var camera by rememberSaveable { mutableStateOf(false) }
    val sounds = rememberSoundsUi()
    val cameras = rememberCameraUi()
    val select = { next: Boolean ->
        if (next != camera) sounds.preview.stop()
        camera = next
    }
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    Box(Modifier.fillMaxSize()) {
        if (landscape) {
            WideMedia(camera, select, sounds, cameras)
        } else {
            TallMedia(camera, select, sounds, cameras)
        }
        SoundSheets(sounds)
        CameraSheets(cameras)
    }
}

@Composable
private fun TallMedia(camera: Boolean, onSelect: (Boolean) -> Unit, sounds: SoundsUi, cameras: CameraUi) {
    Box(Modifier.fillMaxSize()) {
        MediaHero(camera, sounds, cameras, Modifier.padding(top = if (camera) CAMERA_TOP else HERO_TOP))
        MediaPanel(camera, onSelect, Modifier.padding(top = PANEL_TOP)) { MediaContent(camera, sounds, cameras) }
        MediaTitle(camera, sounds, cameras)
    }
}

@Composable
private fun WideMedia(camera: Boolean, onSelect: (Boolean) -> Unit, sounds: SoundsUi, cameras: CameraUi) {
    Row(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = LocalDockInset.current),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            MediaTitle(camera, sounds, cameras)
            MediaHero(camera, sounds, cameras, Modifier)
        }
        MediaPanel(camera, onSelect, Modifier.weight(1f).padding(top = 12.dp)) { MediaContent(camera, sounds, cameras) }
    }
}

@Composable
private fun MediaHero(camera: Boolean, sounds: SoundsUi, cameras: CameraUi, modifier: Modifier) {
    if (camera) CameraHero(cameras, modifier) else SoundHero(sounds, modifier)
}

@Composable
private fun MediaContent(camera: Boolean, sounds: SoundsUi, cameras: CameraUi) {
    if (camera) CameraPanel(cameras) else SoundList(sounds)
}

@Composable
private fun MediaTitle(camera: Boolean, sounds: SoundsUi, cameras: CameraUi) {
    TitleBar(
        stringResource(R.string.nav_media),
        stringResource(R.string.media_add),
        { if (camera) cameras.add() else sounds.add() },
        Modifier.padding(start = 22.dp, end = 22.dp, top = 16.dp),
    )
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
            stretch = true,
        )
        Box(Modifier.weight(1f)) { content() }
    }
}
