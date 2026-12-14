package com.umbra.browser.sound

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.umbra.browser.R
import kotlinx.coroutines.launch

class SoundsUi(val state: SoundsState, val preview: SoundPreview) {
    var problem by mutableStateOf<Int?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var importName by mutableStateOf<String?>(null)
        private set
    var editing by mutableStateOf<String?>(null)
    var deleting by mutableStateOf<String?>(null)
    var launch: () -> Unit = {}

    val active: SoundEntry? get() = state.items.firstOrNull { it.id == state.activeId }

    fun add() {
        if (!busy) launch()
    }

    suspend fun take(uri: Uri, name: String?) {
        problem = null
        importName = name
        busy = true
        problem = problemText(state.import(uri))
        busy = false
        importName = null
        state.fillWaves()
    }

    fun dismissProblem() {
        problem = null
    }

    fun togglePreview(entry: SoundEntry, startMs: Long = entry.rangeStartMs, endMs: Long = entry.rangeEndMs) {
        preview.toggle(entry.id, state.path(entry.id), startMs, endMs, entry.gain)
    }

    fun closeSheets() {
        preview.stop()
        editing = null
        deleting = null
    }

    fun cancelDelete() {
        deleting = null
    }

    fun confirmDelete(id: String) {
        preview.stop()
        state.delete(id)
        editing = null
        deleting = null
    }
}

@Composable
fun rememberSoundsUi(): SoundsUi {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ui = remember { SoundsUi(SoundsState(SoundStore(context.applicationContext)), SoundPreview(context)) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch { ui.take(uri, PickedName.of(context, uri)) }
    }
    SideEffect { ui.launch = { picker.launch(arrayOf("audio/*", "video/*")) } }
    StopPreviewWhenHidden(ui.preview)
    LaunchedEffect(ui.state.items.size) {
        ui.state.fillDurations()
        ui.state.fillWaves()
    }
    return ui
}

@Composable
private fun StopPreviewWhenHidden(preview: SoundPreview) {
    val owner = LocalActivity.current as? ComponentActivity
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) preview.stop()
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose {
            owner?.lifecycle?.removeObserver(observer)
            preview.stop()
        }
    }
}

private fun problemText(result: ImportResult): Int? = when (result) {
    ImportResult.OK -> null
    ImportResult.TOO_LARGE -> R.string.sounds_too_large
    ImportResult.FAILED -> R.string.sounds_import_failed
    ImportResult.NO_AUDIO -> R.string.sounds_no_audio
    ImportResult.UNSUPPORTED -> R.string.sounds_unsupported
}
