package com.zerox00.browser.sound

import android.content.Context
import java.io.File
import java.io.IOException

internal class WaveCache(context: Context) {
    private val dir = File(context.cacheDir, "waves").also { it.mkdirs() }

    fun load(id: String, source: File, durationMs: Long): FloatArray? {
        if (!source.exists()) return null
        val cached = File(dir, "${id}_${source.length()}.wave")
        read(cached)?.let { return it }
        val found = WaveDecoder.peaks(source.path, WavePeaks.BINS, durationMs * 1000L) ?: return null
        write(cached, found)
        return found
    }

    fun drop(id: String) {
        dir.listFiles { file -> file.name.startsWith("${id}_") }?.forEach { it.delete() }
    }

    private fun read(file: File): FloatArray? = try {
        if (file.exists()) file.readBytes().takeIf { it.size == WavePeaks.BINS }?.let(WavePeaks::decode) else null
    } catch (e: IOException) {
        null
    }

    private fun write(file: File, peaks: FloatArray) {
        try {
            dir.mkdirs()
            file.writeBytes(WavePeaks.encode(peaks))
        } catch (e: IOException) {
            file.delete()
        }
    }
}
