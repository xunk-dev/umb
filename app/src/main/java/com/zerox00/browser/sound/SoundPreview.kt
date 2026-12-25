package com.zerox00.browser.sound

import android.media.audiofx.LoudnessEnhancer
import androidx.compose.runtime.mutableLongStateOf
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

    private var booster: LoudnessEnhancer? = null
    private val ticker = object : Runnable {
        override fun run() {
            val current = player ?: return
            if (current.isPlaying) positionMs = current.currentPosition.toLong()
            ui.postDelayed(this, TICK_MS)
        }
    }

    var playingId by mutableStateOf<String?>(null)
        private set
    var positionMs by mutableLongStateOf(0L)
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
            level(created, gain)
            created.setOnCompletionListener { stop() }
            created.setOnErrorListener { _, _, _ ->
                stop()
                true
            }
            created.setOnSeekCompleteListener { go(it, startMs, endMs) }
            created.setOnPreparedListener { it.seekTo(startMs.toInt()) }
            player = created
            playingId = id
            positionMs = startMs
            created.prepareAsync()
        } catch (e: Exception) {
            booster?.release()
            booster = null
            created.release()
            player = null
            playingId = null
            focus.release()
        }
    }

    private fun go(ready: MediaPlayer, startMs: Long, endMs: Long) {
        if (player !== ready || ready.isPlaying) return
        ready.start()
        ui.post(ticker)
        if (endMs > startMs) ui.postDelayed(stopper, endMs - startMs)
    }

    fun setGain(id: String, gain: Int) {
        val current = player ?: return
        if (playingId == id) level(current, gain)
    }

    fun restart(id: String, path: String, startMs: Long, endMs: Long, gain: Int) {
        if (playingId != id) return
        stop()
        toggle(id, path, startMs, endMs, gain)
    }

    private fun level(target: MediaPlayer, gain: Int) {
        val volume = (gain / 100f).coerceIn(0f, 1f)
        target.setVolume(volume, volume)
        val boost = SoundOps.boostMillibels(gain)
        if (booster == null && boost == 0) return
        try {
            val effect = booster ?: LoudnessEnhancer(target.audioSessionId).also { booster = it }
            effect.setTargetGain(boost)
            effect.enabled = boost > 0
        } catch (e: RuntimeException) {
            booster?.release()
            booster = null
        }
    }

    fun stop() {
        ui.removeCallbacks(stopper)
        ui.removeCallbacks(ticker)
        booster?.release()
        booster = null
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

    private companion object {
        const val TICK_MS = 40L
    }
}
