package com.umbra.browser.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class SoundPreview(context: Context) {
    private val focus = PreviewFocus(context) { stop() }
    private var player: MediaPlayer? = null
    private val ui = Handler(Looper.getMainLooper())
    private val stopper = Runnable { stop() }

    var playingId by mutableStateOf<String?>(null)
        private set

    fun toggle(id: String, path: String, startMs: Long, endMs: Long, gain: Int) {
        if (playingId == id) return stop()
        stop()
        if (!focus.take()) return
        val created = MediaPlayer()
        try {
            created.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            created.setDataSource(path)
            val level = (gain / 100f).coerceIn(0f, 1f)
            created.setVolume(level, level)
            created.setOnCompletionListener { stop() }
            created.setOnErrorListener { _, _, _ ->
                stop()
                true
            }
            created.setOnSeekCompleteListener { go(it, startMs, endMs) }
            created.setOnPreparedListener { it.seekTo(startMs.toInt()) }
            player = created
            playingId = id
            created.prepareAsync()
        } catch (e: Exception) {
            created.release()
            player = null
            playingId = null
            focus.release()
        }
    }

    private fun go(ready: MediaPlayer, startMs: Long, endMs: Long) {
        if (player !== ready || ready.isPlaying) return
        ready.start()
        if (endMs > startMs) ui.postDelayed(stopper, endMs - startMs)
    }

    fun stop() {
        ui.removeCallbacks(stopper)
        focus.release()
        val current = player
        player = null
        playingId = null
        if (current == null) return
        try {
            current.setOnCompletionListener(null)
            current.release()
        } catch (e: IllegalStateException) {
            return
        }
    }
}
