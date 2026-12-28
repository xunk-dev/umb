package com.zerox00.browser.web

import android.content.Context
import android.webkit.CookieManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.OutputStream
import kotlin.concurrent.thread

internal data class Quality(val label: String, val video: Track, val audio: Track? = null, val flv: Boolean = false, val webm: Boolean = false)

internal object LiveRecord {
    private val seen = HashMap<String, LinkedHashSet<String>>()
    var sink: Downloads? = null
    var running by mutableStateOf(false)
        private set
    var bytes by mutableStateOf(0L)
        private set
    @Volatile private var stopped = false
    @Volatile var partial = false
        private set
    private var home: Context? = null

    fun note(site: String, url: String) {
        val path = url.substringBefore('?')
        if (!path.endsWith(".m3u8") && !path.endsWith(".flv") && !path.endsWith(".mpd")) return
        synchronized(seen) {
            val set = seen.getOrPut(site) { LinkedHashSet() }
            set.remove(url)
            set.add(url)
            if (set.size > 12) set.remove(set.first())
        }
    }

    fun found(site: String): List<String> = synchronized(seen) { seen[site].orEmpty().toList().asReversed() }

    fun stop() {
        stopped = true
    }

    fun text(url: String, agent: String?, cookies: CookieManager): String =
        ByteArrayOutputStream().also { FileFetch.copy(url, agent, it, cookies) }.toString("UTF-8")

    fun media(track: Track, agent: String?, cookies: CookieManager): Media {
        val body = text(track.url, agent, cookies)
        return if (track.rep == null) Hls.media(body, track.url) else Dash.media(body, track.url, track.rep)
    }

    fun record(quality: Quality, out: OutputStream, context: Context, from: Source) {
        synchronized(this) {
            if (running) throw IOException("busy")
            running = true
        }
        stopped = false
        partial = false
        home = context
        bytes = 0
        try {
            val audio = quality.audio
            if (quality.flv) FileFetch.copy(quality.video.url, from.agent, Guard(out), from.cookies)
            else if (audio == null) segments(quality.video, out, from)
            else both(quality, audio, out, context.cacheDir, from)
        } catch (e: IOException) {
            partial = true
            if (bytes == 0L) throw e
        } finally {
            running = false
        }
    }

    private fun both(quality: Quality, audio: Track, out: OutputStream, cache: File, from: Source) {
        val files = List(3) { File.createTempFile("seg", null, cache) }
        try {
            var failed = false
            val sound = thread { runCatching { files[1].outputStream().use { segments(audio, it, from) } }.onFailure { failed = true } }
            try {
                files[0].outputStream().use { segments(quality.video, it, from) }
            } finally {
                sound.join()
            }
            val joined = !failed && runCatching { Mux.join(files[0], files[1], files[2], quality.webm) }.isSuccess
            if (!joined) partial = true
            files[if (joined) 2 else 0].inputStream().use { it.copyTo(out) }
        } finally {
            files.forEach { it.delete() }
        }
    }

    private fun segments(track: Track, out: OutputStream, from: Source) {
        var next = 0L
        var header: String? = null
        var failures = 0
        var wrote = false
        while (!stopped && failures < 6) {
            try {
                val list = media(track, from.agent, from.cookies)
                if (list.locked) break
                if (list.whole) {
                    FileFetch.copy(list.parts.first().url, from.agent, Guard(out), from.cookies)
                    return
                }
                val init = list.header
                if (header == null && init != null) {
                    header = init
                    put(init, out, from)
                } else if (header?.substringBefore('?') != init?.substringBefore('?')) break
                list.parts.forEach { part ->
                    if (part.id < next || stopped) return@forEach
                    put(part.url, out, from)
                    wrote = true
                    next = part.id + 1
                }
                failures = 0
                if (list.ended) break
                pause(list.seconds * 500L)
            } catch (e: IOException) {
                failures++
                pause(1000L)
            }
        }
        if (!stopped && failures >= 6) partial = true
        if (!wrote) throw IOException("empty")
    }

    private fun pause(millis: Long) {
        var left = millis.coerceIn(500L, 6000L)
        while (left > 0 && !stopped) {
            Thread.sleep(250)
            left -= 250
        }
    }

    private fun put(url: String, out: OutputStream, from: Source) {
        val part = ByteArrayOutputStream()
        FileFetch.copy(url, from.agent, part, from.cookies)
        part.writeTo(out)
        synchronized(this) { bytes += part.size() }
        guardSpace()
    }

    private fun guardSpace() {
        if (home?.let { Recordings.hasRoom(it) } == false) {
            stopped = true
            partial = true
        }
    }

    private class Guard(private val out: OutputStream) : OutputStream() {
        override fun write(b: Int) = write(byteArrayOf(b.toByte()), 0, 1)

        override fun write(b: ByteArray, off: Int, len: Int) {
            if (stopped) throw IOException("stopped")
            out.write(b, off, len)
            synchronized(LiveRecord) { bytes += len }
            if (bytes % (8 * 1024 * 1024) < len) guardSpace()
        }
    }
}
