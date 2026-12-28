package com.zerox00.browser.sound

import android.net.Uri
import android.os.Handler
import android.os.Looper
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.zerox00.browser.R

class SoundsUi(val state: SoundsState, val preview: SoundPreview) {
    val problem: Int? get() = soundImports.problem
    val busy: Boolean get() = soundImports.busy
    val importName: String? get() = soundImports.name
    var editing by mutableStateOf<String?>(null)
    var deleting by mutableStateOf<String?>(null)
    var leaving by mutableStateOf<String?>(null)
        private set
    private val main = Handler(Looper.getMainLooper())
    var launch: () -> Unit = {}

    val active: SoundEntry? get() = state.items.firstOrNull { it.id == state.activeId }

    fun add() {
        if (!busy) launch()
    }

    fun take(uri: Uri, name: String?) {
        val target = state
        soundImports.run(name) { problemText(target.import(uri)) }
    }

    fun dismissProblem() {
        soundImports.dismiss()
    }

    fun togglePreview(entry: SoundEntry, startMs: Long = entry.rangeStartMs, endMs: Long = entry.rangeEndMs) {
        preview.toggle(entry.id, state.path(entry.id), startMs, endMs, entry.gain)
    }

    fun cancelImport() {
        soundImports.cancel()
    }

    fun save(id: String, draft: SoundDraft) {
        if (!draft.valid) return
        preview.stop()
        state.rename(id, draft.name)
        state.setGain(id, draft.gain)
        state.setTrim(id, draft.range.first, draft.range.second)
        editing = null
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
        editing = null
        deleting = null
        leaving = id
        main.postDelayed({
            state.delete(id)
            if (leaving == id) leaving = null
        }, LEAVE_MS)
    }
}

private const val LEAVE_MS = 260L

@Composable
fun rememberSoundsUi(): SoundsUi {
    val context = LocalContext.current
    val ui = remember { SoundsUi(SoundsState(SoundStore(context.applicationContext)), SoundPreview(context)) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) ui.take(uri, PickedName.of(context, uri))
    }
    SideEffect { ui.launch = { picker.launch(arrayOf("audio/*", "video/*")) } }
    StopPreviewWhenHidden(ui.preview)
    LaunchedEffect(soundImports.done) { ui.state.reload() }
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
    ImportResult.TOO_LONG -> R.string.sounds_too_long
    ImportResult.FAILED -> R.string.sounds_import_failed
    ImportResult.NO_AUDIO -> R.string.sounds_no_audio
    ImportResult.UNSUPPORTED -> R.string.sounds_unsupported
}
