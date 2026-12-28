package com.zerox00.browser.cameraui

import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.zerox00.browser.R
import com.zerox00.browser.camera.CameraImport
import com.zerox00.browser.camera.CameraLook
import com.zerox00.browser.camera.CameraRemoved
import com.zerox00.browser.camera.CameraState
import com.zerox00.browser.camera.CameraStore
import com.zerox00.browser.sound.PickedName
import com.zerox00.browser.sound.cameraImports

class CameraUi(val state: CameraState) {
    val problem: Int? get() = cameraImports.problem
    val busy: Boolean get() = cameraImports.busy
    val importName: String? get() = cameraImports.name
    var editing by mutableStateOf<String?>(null)
    var about by mutableStateOf(false)
    var removed by mutableStateOf<CameraRemoved?>(null)
        private set
    var deleting by mutableStateOf<String?>(null)
    var leaving by mutableStateOf<String?>(null)
        private set
    private val main = Handler(Looper.getMainLooper())
    var launch: () -> Unit = {}

    val full: Boolean get() = state.entries.size >= CameraStore.MAX_ITEMS

    fun add() {
        if (busy) return
        if (full) cameraImports.report(R.string.camera_library_full) else launch()
    }

    fun take(uri: Uri, name: String?) {
        val target = state
        cameraImports.run(name) { problemText(target.import(uri)) }
    }

    fun dismissProblem() {
        cameraImports.dismiss()
    }

    fun cancelImport() {
        cameraImports.cancel()
    }

    fun shape(tall: Boolean) = state.adjust(state.look.copy(tall = tall))

    fun rename(id: String, name: String) {
        state.rename(id, name)
        editing = null
    }

    fun undo() {
        val last = removed ?: return
        if (state.restore(last)) removed = null else cameraImports.report(R.string.camera_library_full)
    }

    fun keepRemoved() {
        state.forget()
        removed = null
    }

    fun cycleZoom() = state.adjust(state.look.copy(zoom = next(CameraLook.ZOOMS, state.look.zoom)))

    fun cycleSpeed() = state.adjust(state.look.copy(speed = next(CameraLook.SPEEDS, state.look.speed)))

    fun toggleLoop() = state.adjust(state.look.copy(loop = !state.look.loop))

    fun toggleMirror() = state.adjust(state.look.copy(mirror = !state.look.mirror))

    fun rotate() = state.adjust(state.look.turned())

    fun confirmDelete(id: String) {
        cameraImports.dismiss()
        deleting = null
        editing = null
        leaving = id
        main.postDelayed({
            removed = state.remove(id)
            if (leaving == id) leaving = null
        }, LEAVE_MS)
    }

    private fun next(options: List<Float>, current: Float): Float {
        val index = options.indexOf(current)
        return options[(index + 1) % options.size]
    }
}

private const val LEAVE_MS = 260L

@Composable
fun rememberCameraUi(): CameraUi {
    val context = LocalContext.current
    val ui = remember { CameraUi(CameraState(CameraStore(context.applicationContext))) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) ui.take(uri, PickedName.of(context, uri))
    }
    LaunchedEffect(cameraImports.done) { ui.state.reload() }
    SideEffect { ui.launch = { picker.launch(arrayOf("video/*", "image/*")) } }
    return ui
}

private fun problemText(result: CameraImport): Int? = when (result) {
    CameraImport.OK -> null
    CameraImport.NO_SPACE -> R.string.camera_no_space
    CameraImport.FAILED -> R.string.camera_failed
    CameraImport.UNSUPPORTED -> R.string.camera_unsupported
    CameraImport.LIBRARY_FULL -> R.string.camera_library_full
}
