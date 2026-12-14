package com.umbra.browser.cameraui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.umbra.browser.R
import com.umbra.browser.camera.CameraImport
import com.umbra.browser.camera.CameraLook
import com.umbra.browser.camera.CameraState
import com.umbra.browser.camera.CameraStore
import com.umbra.browser.sound.PickedName
import kotlinx.coroutines.launch

class CameraUi(val state: CameraState) {
    var problem by mutableStateOf<Int?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var importName by mutableStateOf<String?>(null)
        private set
    var tall by mutableStateOf(false)
    var deleting by mutableStateOf<String?>(null)
    var launch: () -> Unit = {}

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
    }

    fun dismissProblem() {
        problem = null
    }

    fun cycleZoom() = state.adjust(state.look.copy(zoom = next(CameraLook.ZOOMS, state.look.zoom)))

    fun cycleSpeed() = state.adjust(state.look.copy(speed = next(CameraLook.SPEEDS, state.look.speed)))

    fun toggleLoop() = state.adjust(state.look.copy(loop = !state.look.loop))

    fun toggleMirror() = state.adjust(state.look.copy(mirror = !state.look.mirror))

    fun rotate() = state.adjust(state.look.turned())

    fun confirmDelete(id: String) {
        state.remove(id)
        deleting = null
    }

    private fun next(options: List<Float>, current: Float): Float {
        val index = options.indexOf(current)
        return options[(index + 1) % options.size]
    }
}

@Composable
fun rememberCameraUi(): CameraUi {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ui = remember { CameraUi(CameraState(CameraStore(context.applicationContext))) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch { ui.take(uri, PickedName.of(context, uri)) }
    }
    SideEffect { ui.launch = { picker.launch(arrayOf("video/*", "image/*")) } }
    return ui
}

private fun problemText(result: CameraImport): Int? = when (result) {
    CameraImport.OK -> null
    CameraImport.TOO_LARGE -> R.string.camera_too_large
    CameraImport.FAILED -> R.string.camera_failed
    CameraImport.UNSUPPORTED -> R.string.camera_unsupported
    CameraImport.LIBRARY_FULL -> R.string.camera_library_full
}
