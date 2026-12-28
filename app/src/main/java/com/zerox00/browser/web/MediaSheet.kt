package com.zerox00.browser.web

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zerox00.browser.BottomSheet
import com.zerox00.browser.R
import com.zerox00.browser.camera.CameraKind
import com.zerox00.browser.camera.CameraLook
import com.zerox00.browser.camera.CameraStore
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.GlassButton
import com.zerox00.browser.designsystem.components.SegmentedControl
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.sound.SoundOps
import com.zerox00.browser.sound.SoundStore

private const val GAIN_JUMP = 25

@Composable
internal fun MediaSheet(controller: BrowserController, onSend: () -> Unit, onClose: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    BottomSheet(onClose) {
        AppText(stringResource(R.string.media_panel), Modifier.fillMaxWidth(), AppType.title)
        SegmentedControl(
            listOf(stringResource(R.string.media_sound), stringResource(R.string.media_video)),
            tab,
            { tab = it },
            stretch = true,
        )
        if (tab == 0) SoundTools(controller.micState == MicState.PLAYING, onSend) else VideoTools(controller::applyCamera)
    }
}

@Composable
private fun SoundTools(playing: Boolean, onSend: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val store = remember { SoundStore(context) }
    var version by remember { mutableIntStateOf(0) }
    val sounds = remember(version) { store.list() }
    val active = remember(version) { store.active() }
    var picked by remember { mutableStateOf<String?>(null) }
    var list by remember { mutableStateOf(listView(context)) }
    if (sounds.isEmpty()) {
        AppText(stringResource(R.string.media_empty_sound), style = AppType.caption, maxLines = 3)
        return
    }
    SegmentedControl(
        listOf(stringResource(R.string.media_grid), stringResource(R.string.media_list)),
        if (list) 1 else 0,
        {
            list = it == 1
            saveListView(context, list)
        },
        stretch = true,
    )
    SoundGrid(store, sounds, picked, list) {
        store.setActive(it)
        picked = it
        version++
    }
    if (picked == null && !playing) return
    val current = active ?: return
    val label = stringResource(if (playing) R.string.sound_stop else R.string.inject_selected)
    GlassButton(label, onSend, Modifier.fillMaxWidth(), primary = true, icon = if (playing) AppIcon.STOP else AppIcon.SEND)
    VolumeStepper(current.gain) {
        store.setGain(current.id, (current.gain + it).coerceIn(SoundOps.MIN_GAIN, SoundOps.MAX_GAIN))
        version++
    }
}

@Composable
private fun VolumeStepper(gain: Int, change: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        GlassButton("-", { change(-GAIN_JUMP) })
        AppText(gain.toString() + "%", style = AppType.label, color = Theme.colors.textSecondary)
        GlassButton("+", { change(GAIN_JUMP) })
    }
}

@Composable
private fun VideoTools(apply: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val store = remember { CameraStore(context) }
    var version by remember { mutableIntStateOf(0) }
    val entries = remember(version) { store.entries() }
    val active = remember(version) { store.entry() }
    var look by remember(version) { mutableStateOf(store.look()) }
    if (entries.isEmpty()) {
        AppText(stringResource(R.string.media_empty_video), style = AppType.caption, maxLines = 3)
        return
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        entries.forEach { entry ->
            GlassButton(entry.name, {
                store.select(entry.id)
                version++
                apply()
            }, primary = entry.id == active?.id, icon = AppIcon.CAMERA)
        }
    }
    val save: (CameraLook) -> Unit = {
        store.setLook(it)
        look = store.look()
        apply()
    }
    active?.takeIf { it.kind == CameraKind.VIDEO }?.let { entry ->
        store.path(entry)?.let { NoteCircle(it, look, save) }
    }
    LookTools(look, save)
}

@Composable
private fun LookTools(look: CameraLook, change: (CameraLook) -> Unit) {
    fun next(list: List<Float>, now: Float): Float = list[(list.indexOf(now) + 1) % list.size]
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassButton(stringResource(R.string.camera_mirror_short), { change(look.copy(mirror = !look.mirror)) }, Modifier.weight(1f), primary = look.mirror)
        GlassButton(stringResource(R.string.camera_rotate_short), { change(look.turned()) }, Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassButton(stringResource(R.string.camera_zoom_short) + " " + look.zoom + "x", { change(look.copy(zoom = next(CameraLook.ZOOMS, look.zoom))) }, Modifier.weight(1f))
        GlassButton(stringResource(R.string.camera_speed_short) + " " + look.speed + "x", { change(look.copy(speed = next(CameraLook.SPEEDS, look.speed))) }, Modifier.weight(1f))
    }
}
