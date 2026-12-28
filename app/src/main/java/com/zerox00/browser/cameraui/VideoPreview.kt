package com.zerox00.browser.cameraui

import android.content.Context
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.zerox00.browser.camera.CameraLook

@Composable
fun VideoPreview(path: String, look: CameraLook, loud: Boolean, modifier: Modifier = Modifier) {
    val player = remember(path) { PreviewPlayer(path) }
    val owner = LocalActivity.current as? ComponentActivity
    DisposableEffect(owner, player) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) player.shown(false)
            if (event == Lifecycle.Event.ON_START) player.shown(true)
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose {
            owner?.lifecycle?.removeObserver(observer)
            player.release()
        }
    }
    AndroidView(
        factory = { context: Context -> TextureView(context).also { player.attach(it) } },
        modifier = modifier,
        update = {
            player.update(look)
            player.sound(loud)
        },
    )
}

private class PreviewPlayer(private val path: String) : TextureView.SurfaceTextureListener {
    private var view: TextureView? = null
    private var player: MediaPlayer? = null
    private var surface: Surface? = null
    private var ready = false
    private var visible = true
    private var look = CameraLook()
    private var volume = 0f

    fun attach(target: TextureView) {
        view = target
        target.isOpaque = false
        target.surfaceTextureListener = this
    }

    fun update(next: CameraLook) {
        val playback = next.loop != look.loop || next.speed != look.speed
        look = next
        fit()
        if (playback) play()
    }

    fun sound(on: Boolean) {
        volume = if (on) 1f else 0f
        player?.setVolume(volume, volume)
    }

    fun shown(value: Boolean) {
        visible = value
        if (value) play() else pause()
    }

    fun release() {
        ready = false
        player?.release()
        player = null
        surface?.release()
        surface = null
    }

    private fun open(texture: SurfaceTexture) {
        release()
        val target = Surface(texture)
        val created = MediaPlayer()
        surface = target
        player = created
        try {
            created.setDataSource(path)
            created.setSurface(target)
            created.setVolume(volume, volume)
            created.setOnVideoSizeChangedListener { _, _, _ -> fit() }
            created.setOnErrorListener { _, _, _ ->
                release()
                true
            }
            created.setOnPreparedListener {
                ready = true
                fit()
                play()
            }
            created.prepareAsync()
        } catch (e: Exception) {
            release()
        }
    }

    private fun play() {
        val current = player ?: return
        if (!ready || !visible) return
        try {
            current.isLooping = look.loop
            current.playbackParams = current.playbackParams.setSpeed(look.speed)
            current.start()
        } catch (e: IllegalStateException) {
            release()
        } catch (e: IllegalArgumentException) {
            current.start()
        }
    }

    private fun pause() {
        if (ready) player?.takeIf { it.isPlaying }?.pause()
    }

    private fun fit() {
        val target = view ?: return
        val current = player ?: return
        val width = target.width.toFloat()
        val height = target.height.toFloat()
        val videoWidth = current.videoWidth.toFloat()
        val videoHeight = current.videoHeight.toFloat()
        if (width <= 0f || height <= 0f || videoWidth <= 0f || videoHeight <= 0f) return
        val sideways = look.turn % (2 * CameraLook.QUARTER) != 0
        val shownWidth = if (sideways) videoHeight else videoWidth
        val shownHeight = if (sideways) videoWidth else videoHeight
        val scale = maxOf(width / shownWidth, height / shownHeight) * look.zoom
        val x = width / 2f
        val y = height / 2f
        val matrix = Matrix()
        matrix.postScale(videoWidth / width, videoHeight / height, x, y)
        matrix.postRotate(look.turn.toFloat(), x, y)
        matrix.postScale(if (look.mirror) -scale else scale, scale, x, y)
        matrix.postTranslate(look.panX * width, look.panY * height)
        target.setTransform(matrix)
    }

    override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) = open(texture)

    override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) = fit()

    override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
        release()
        return true
    }

    override fun onSurfaceTextureUpdated(texture: SurfaceTexture) = Unit
}
